package gui;

import dao.PesananDAO;
import dao.ProdukDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import model.InputTidakValidException;
import model.ItemPesanan;
import model.Kasir;
import model.Outlet;
import model.Pembayaran;
import model.Pesanan;
import model.Produk;
import model.QRIS;
import model.Tunai;

/**
 * Tab Kasir / POS: memilih produk, mengelola keranjang, memproses pembayaran, dan menyimpan ke PostgreSQL.
 */
public final class KasirTabPane extends SplitPane {
    private static final double BIAYA_EXTRA_PACKAGING = 2000;

    private final ProdukDAO produkDAO = new ProdukDAO();
    private final PesananDAO pesananDAO = new PesananDAO();

    private final ObservableList<Produk> masterProduk = FXCollections.observableArrayList();
    private final FilteredList<Produk> filteredProduk = new FilteredList<>(masterProduk, p -> true);
    private final ObservableList<ItemPesanan> keranjang = FXCollections.observableArrayList();

    private Kasir kasirAktif;
    private Outlet outletAktif;
    private final Consumer<String> statusUpdater;
    private final Runnable onTransaksiDisimpan;

    private TextField searchField;
    private ToggleGroup kategoriGroup;
    private TableView<Produk> produkTable;
    private Spinner<Integer> qtySpinner;
    private Spinner<Integer> extraSpinner;

    private RadioButton dineInRadio;
    private RadioButton takeAwayRadio;
    private TableView<ItemPesanan> cartTable;
    private Label lblJumlahItem;
    private Label lblTotalBayar;

    private RadioButton tunaiRadio;
    private RadioButton qrisRadio;
    private VBox tunaiPane;
    private VBox qrisPane;
    private TextField uangDiterimaField;
    private Label lblKembalianPreview;
    private TextField qrisRefField;

    public KasirTabPane(Kasir kasirAktif, Outlet outletAktif,
                        Consumer<String> statusUpdater, Runnable onTransaksiDisimpan) {
        this.kasirAktif = kasirAktif;
        this.outletAktif = outletAktif;
        this.statusUpdater = statusUpdater;
        this.onTransaksiDisimpan = onTransaksiDisimpan;

        setPadding(new Insets(12));
        setDividerPositions(0.55);

        getItems().addAll(buildProdukPane(), buildKeranjangPane());
        refreshProduk();
        updateRingkasanKeranjang();
    }

    public void setKasirAktif(Kasir kasir) {
        this.kasirAktif = kasir;
    }

    public void setOutletAktif(Outlet outlet) {
        this.outletAktif = outlet;
    }

    public void refreshProduk() {
        try {
            List<Produk> list = produkDAO.getAll();
            masterProduk.setAll(list);
            applyFilter();
        } catch (SQLException ex) {
            statusUpdater.accept("Gagal memuat menu produk: " + ex.getMessage());
            FormatUtil.showError(getScene() != null ? getScene().getWindow() : null,
                    "Error Database", "Gagal memuat menu produk:\n" + ex.getMessage());
        }
    }

    private VBox buildProdukPane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Menu Produk Mixue");
        title.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refreshBtn = new Button("Refresh Menu");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> {
            refreshProduk();
            statusUpdater.accept("Daftar produk dimuat ulang dari PostgreSQL.");
        });
        Button demoBtn = new Button("Demo Struk #129");
        demoBtn.getStyleClass().add("btn-secondary");
        demoBtn.setOnAction(e -> jalankanDemoStruk129());
        header.getChildren().addAll(title, spacer, demoBtn, refreshBtn);

        searchField = new TextField();
        searchField.setPromptText("Cari kode atau nama produk...");
        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilter());

        kategoriGroup = new ToggleGroup();
        HBox filterBar = new HBox(8);
        for (String kat : new String[]{"SEMUA", "ICECREAM", "SUNDAE", "MINUMAN"}) {
            ToggleButton tb = new ToggleButton(kat.equals("SEMUA") ? "Semua" : kat);
            tb.setUserData(kat);
            tb.setToggleGroup(kategoriGroup);
            tb.getStyleClass().add("btn-filter");
            if (kat.equals("SEMUA")) tb.setSelected(true);
            filterBar.getChildren().add(tb);
        }
        kategoriGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null && oldT != null) {
                oldT.setSelected(true);
            } else {
                applyFilter();
            }
        });

        produkTable = new TableView<>(filteredProduk);
        produkTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        produkTable.setPlaceholder(new Label("Tidak ada produk yang cocok."));
        VBox.setVgrow(produkTable, Priority.ALWAYS);

        TableColumn<Produk, String> colKode = new TableColumn<>("Kode");
        colKode.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getKode()));
        colKode.setMaxWidth(85);
        colKode.setMinWidth(65);

        TableColumn<Produk, String> colNama = new TableColumn<>("Nama Produk");
        colNama.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNama()));

        TableColumn<Produk, String> colKategori = new TableColumn<>("Kategori");
        colKategori.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getKategori()));
        colKategori.setMaxWidth(110);

        TableColumn<Produk, String> colHarga = new TableColumn<>("Harga");
        colHarga.setCellValueFactory(c -> new ReadOnlyStringWrapper(FormatUtil.rupiah(c.getValue().getHarga())));
        colHarga.setMaxWidth(115);

        TableColumn<Produk, String> colDetail = new TableColumn<>("Detail");
        colDetail.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDetail()));

        produkTable.getColumns().addAll(List.of(colKode, colNama, colKategori, colHarga, colDetail));
        produkTable.setRowFactory(tv -> {
            TableRow<Produk> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    tambahKeKeranjang(row.getItem(), 1, 0);
                }
            });
            return row;
        });

        HBox addBar = new HBox(10);
        addBar.setAlignment(Pos.CENTER_LEFT);
        addBar.setPadding(new Insets(6, 0, 0, 0));

        qtySpinner = new Spinner<>(1, 999, 1);
        qtySpinner.setEditable(true);
        qtySpinner.setPrefWidth(78);

        extraSpinner = new Spinner<>(0, 99, 0);
        extraSpinner.setEditable(true);
        extraSpinner.setPrefWidth(75);

        Button tambahBtn = new Button("+ Tambah ke Keranjang");
        tambahBtn.getStyleClass().add("btn-primary");
        tambahBtn.setOnAction(e -> {
            Produk selected = produkTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                FormatUtil.showWarning(getScene().getWindow(), "Pilih Produk",
                        "Silakan pilih produk dari tabel terlebih dahulu (atau klik 2x pada baris produk).");
                return;
            }
            int qty = qtySpinner.getValue() != null ? qtySpinner.getValue() : 1;
            int extra = extraSpinner.getValue() != null ? extraSpinner.getValue() : 0;
            tambahKeKeranjang(selected, qty, extra);
            qtySpinner.getValueFactory().setValue(1);
            extraSpinner.getValueFactory().setValue(0);
        });

        Region addSpacer = new Region();
        HBox.setHgrow(addSpacer, Priority.ALWAYS);
        addBar.getChildren().addAll(
                new Label("Qty:"), qtySpinner,
                new Label("Extra Pack (Rp2rb):"), extraSpinner,
                addSpacer, tambahBtn
        );

        box.getChildren().addAll(header, searchField, filterBar, produkTable, addBar);
        return box;
    }

    private VBox buildKeranjangPane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Keranjang Pesanan");
        title.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ToggleGroup layananGroup = new ToggleGroup();
        dineInRadio = new RadioButton("DINE IN");
        dineInRadio.setToggleGroup(layananGroup);
        dineInRadio.setSelected(true);
        takeAwayRadio = new RadioButton("TAKE AWAY");
        takeAwayRadio.setToggleGroup(layananGroup);

        header.getChildren().addAll(title, spacer, dineInRadio, takeAwayRadio);

        cartTable = new TableView<>(keranjang);
        cartTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        cartTable.setPlaceholder(new Label("Keranjang masih kosong. Pilih produk di sebelah kiri."));
        VBox.setVgrow(cartTable, Priority.ALWAYS);

        TableColumn<ItemPesanan, String> colProduk = new TableColumn<>("Produk");
        colProduk.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNamaProduk()));

        TableColumn<ItemPesanan, String> colQty = new TableColumn<>("Qty");
        colQty.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getKuantitas())));
        colQty.setMaxWidth(60);

        TableColumn<ItemPesanan, String> colSpec = new TableColumn<>("Spesifikasi");
        colSpec.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getSpesifikasi().isEmpty() ? "-" : c.getValue().getSpesifikasi()));

        TableColumn<ItemPesanan, String> colSub = new TableColumn<>("Subtotal");
        colSub.setCellValueFactory(c -> new ReadOnlyStringWrapper(FormatUtil.rupiah(c.getValue().getSubtotal())));
        colSub.setMaxWidth(115);

        cartTable.getColumns().addAll(List.of(colProduk, colQty, colSpec, colSub));

        HBox cartActionBar = new HBox(8);
        cartActionBar.setAlignment(Pos.CENTER_LEFT);
        Button plusBtn = new Button("+ Qty");
        plusBtn.getStyleClass().add("btn-secondary");
        plusBtn.setOnAction(e -> ubahQtyKeranjang(1));

        Button minusBtn = new Button("- Qty");
        minusBtn.getStyleClass().add("btn-secondary");
        minusBtn.setOnAction(e -> ubahQtyKeranjang(-1));

        Button hapusItemBtn = new Button("Hapus Item");
        hapusItemBtn.getStyleClass().add("btn-danger");
        hapusItemBtn.setOnAction(e -> {
            ItemPesanan sel = cartTable.getSelectionModel().getSelectedItem();
            if (sel != null) {
                keranjang.remove(sel);
                updateRingkasanKeranjang();
            }
        });

        Region cartSpacer = new Region();
        HBox.setHgrow(cartSpacer, Priority.ALWAYS);

        Button clearBtn = new Button("Kosongkan");
        clearBtn.getStyleClass().add("btn-secondary");
        clearBtn.setOnAction(e -> {
            keranjang.clear();
            updateRingkasanKeranjang();
        });

        cartActionBar.getChildren().addAll(plusBtn, minusBtn, hapusItemBtn, cartSpacer, clearBtn);

        Separator sep1 = new Separator();

        HBox totalRow = new HBox(10);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        lblJumlahItem = new Label("Total Item: 0");
        lblJumlahItem.setStyle("-fx-font-weight: bold;");
        Region totalSpacer = new Region();
        HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        lblTotalBayar = new Label("Total: Rp0");
        lblTotalBayar.getStyleClass().add("total-label");
        totalRow.getChildren().addAll(lblJumlahItem, totalSpacer, lblTotalBayar);

        // Pembayaran
        ToggleGroup payGroup = new ToggleGroup();
        tunaiRadio = new RadioButton("Tunai");
        tunaiRadio.setToggleGroup(payGroup);
        tunaiRadio.setSelected(true);
        qrisRadio = new RadioButton("QRIS");
        qrisRadio.setToggleGroup(payGroup);

        HBox payMetodeRow = new HBox(12, new Label("Metode Bayar:"), tunaiRadio, qrisRadio);
        payMetodeRow.setAlignment(Pos.CENTER_LEFT);

        uangDiterimaField = new TextField();
        uangDiterimaField.setPromptText("Masukkan nominal uang diterima (contoh: 50000)");
        uangDiterimaField.textProperty().addListener((obs, o, n) -> updateKembalianPreview());
        lblKembalianPreview = new Label("Kembalian: Rp0");
        lblKembalianPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #374151;");

        HBox quickCash = new HBox(6);
        Button btnPas = new Button("Uang Pas");
        btnPas.getStyleClass().add("btn-secondary");
        btnPas.setOnAction(e -> uangDiterimaField.setText(String.valueOf(Math.round(hitungTotalKeranjang()))));

        Button btn20 = new Button("20rb");
        btn20.getStyleClass().add("btn-secondary");
        btn20.setOnAction(e -> uangDiterimaField.setText("20000"));

        Button btn50 = new Button("50rb");
        btn50.getStyleClass().add("btn-secondary");
        btn50.setOnAction(e -> uangDiterimaField.setText("50000"));

        Button btn100 = new Button("100rb");
        btn100.getStyleClass().add("btn-secondary");
        btn100.setOnAction(e -> uangDiterimaField.setText("100000"));
        quickCash.getChildren().addAll(btnPas, btn20, btn50, btn100);

        tunaiPane = new VBox(6, new HBox(8, new Label("Uang Diterima:"), uangDiterimaField), quickCash, lblKembalianPreview);
        HBox.setHgrow(uangDiterimaField, Priority.ALWAYS);

        qrisRefField = new TextField();
        qrisRefField.setPromptText("ID Transaksi QRIS (contoh: QRIS-20261202-001)");
        Button genQrisBtn = new Button("Generate ID");
        genQrisBtn.getStyleClass().add("btn-secondary");
        genQrisBtn.setOnAction(e -> qrisRefField.setText(
                "QRIS-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))));
        HBox qrisRow = new HBox(8, new Label("ID QRIS:"), qrisRefField, genQrisBtn);
        qrisRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(qrisRefField, Priority.ALWAYS);
        qrisPane = new VBox(6, qrisRow);
        qrisPane.setVisible(false);
        qrisPane.setManaged(false);

        payGroup.selectedToggleProperty().addListener((obs, o, n) -> {
            boolean isTunai = tunaiRadio.isSelected();
            tunaiPane.setVisible(isTunai);
            tunaiPane.setManaged(isTunai);
            qrisPane.setVisible(!isTunai);
            qrisPane.setManaged(!isTunai);
        });

        Button bayarBtn = new Button("Proses Bayar & Simpan Transaksi");
        bayarBtn.getStyleClass().add("btn-success");
        bayarBtn.setMaxWidth(Double.MAX_VALUE);
        bayarBtn.setOnAction(e -> prosesCheckout());

        box.getChildren().addAll(
                header, cartTable, cartActionBar, sep1, totalRow,
                payMetodeRow, tunaiPane, qrisPane, bayarBtn
        );
        return box;
    }

    private void applyFilter() {
        String keyword = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        ToggleButton selected = (ToggleButton) kategoriGroup.getSelectedToggle();
        String kategori = selected != null ? String.valueOf(selected.getUserData()) : "SEMUA";

        filteredProduk.setPredicate(p -> {
            boolean matchKat = "SEMUA".equals(kategori) || p.getKategori().equalsIgnoreCase(kategori);
            boolean matchText = keyword.isEmpty()
                    || p.getKode().toLowerCase().contains(keyword)
                    || p.getNama().toLowerCase().contains(keyword)
                    || p.getDetail().toLowerCase().contains(keyword);
            return matchKat && matchText;
        });
    }

    private void tambahKeKeranjang(Produk p, int qty, int extraPack) {
        if (qty <= 0) return;

        // Jika tanpa extra packaging, gabungkan dengan item yang sama di keranjang
        if (extraPack <= 0) {
            for (int i = 0; i < keranjang.size(); i++) {
                ItemPesanan item = keranjang.get(i);
                if (item.getKodeProduk().equalsIgnoreCase(p.getKode()) && item.getSpesifikasi().isEmpty()) {
                    item.setKuantitas(item.getKuantitas() + qty);
                    cartTable.refresh();
                    updateRingkasanKeranjang();
                    statusUpdater.accept("Menambahkan " + qty + "x " + p.getNama() + " ke keranjang.");
                    return;
                }
            }
            keranjang.add(new ItemPesanan(p, qty));
        } else {
            keranjang.add(new ItemPesanan(
                    p, qty, "Extra Packaging*" + extraPack, extraPack * BIAYA_EXTRA_PACKAGING));
        }
        updateRingkasanKeranjang();
        statusUpdater.accept("Menambahkan " + qty + "x " + p.getNama() + " ke keranjang.");
    }

    private void ubahQtyKeranjang(int delta) {
        ItemPesanan sel = cartTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        int baru = sel.getKuantitas() + delta;
        if (baru <= 0) {
            keranjang.remove(sel);
        } else {
            sel.setKuantitas(baru);
            cartTable.refresh();
        }
        updateRingkasanKeranjang();
    }

    private double hitungTotalKeranjang() {
        double total = 0;
        for (ItemPesanan item : keranjang) {
            total += item.getSubtotal();
        }
        return total;
    }

    private void updateRingkasanKeranjang() {
        int jumlah = 0;
        for (ItemPesanan item : keranjang) {
            jumlah += item.getKuantitas();
        }
        double total = hitungTotalKeranjang();
        lblJumlahItem.setText("Total Item: " + jumlah);
        lblTotalBayar.setText("Total: " + FormatUtil.rupiah(total));
        updateKembalianPreview();
    }

    private void updateKembalianPreview() {
        double total = hitungTotalKeranjang();
        String raw = uangDiterimaField.getText() == null ? "" : uangDiterimaField.getText().trim();
        if (raw.isEmpty()) {
            lblKembalianPreview.setText("Kembalian: Rp0");
            lblKembalianPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #374151;");
            return;
        }
        try {
            double uang = Double.parseDouble(raw);
            double kembalian = uang - total;
            if (kembalian < 0) {
                lblKembalianPreview.setText("Kurang: " + FormatUtil.rupiah(Math.abs(kembalian)));
                lblKembalianPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #DC2626;");
            } else {
                lblKembalianPreview.setText("Kembalian: " + FormatUtil.rupiah(kembalian));
                lblKembalianPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #16A34A;");
            }
        } catch (NumberFormatException e) {
            lblKembalianPreview.setText("Nominal tidak valid");
            lblKembalianPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #DC2626;");
        }
    }

    private void prosesCheckout() {
        if (keranjang.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Keranjang Kosong",
                    "Tambahkan minimal satu produk sebelum memproses pembayaran.");
            return;
        }
        if (kasirAktif == null || outletAktif == null) {
            FormatUtil.showError(getScene().getWindow(), "Data Tidak Lengkap",
                    "Kasir atau Outlet aktif belum dipilih.");
            return;
        }

        Pembayaran pembayaran;
        if (tunaiRadio.isSelected()) {
            String raw = uangDiterimaField.getText() == null ? "" : uangDiterimaField.getText().trim();
            if (raw.isEmpty()) {
                FormatUtil.showWarning(getScene().getWindow(), "Input Pembayaran",
                        "Masukkan nominal uang tunai yang diterima.");
                return;
            }
            double uang;
            try {
                uang = Double.parseDouble(raw);
            } catch (NumberFormatException ex) {
                FormatUtil.showWarning(getScene().getWindow(), "Input Tidak Valid",
                        "Uang diterima harus berupa angka.");
                return;
            }
            pembayaran = new Tunai(uang);
        } else {
            String idQris = qrisRefField.getText() == null ? "" : qrisRefField.getText().trim();
            if (idQris.isEmpty()) {
                idQris = "QRIS-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
                qrisRefField.setText(idQris);
            }
            pembayaran = new QRIS(idQris);
        }

        try {
            int nomorAntrian = pesananDAO.getNextNomorAntrian();
            LocalDateTime sekarang = LocalDateTime.now();
            String nomorNota = sekarang.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                    + String.format("%03d", nomorAntrian % 1000);
            String tipeLayanan = takeAwayRadio.isSelected() ? "TAKE AWAY" : "DINE IN";

            Pesanan pesanan = new Pesanan(nomorNota, nomorAntrian, tipeLayanan, sekarang, kasirAktif, outletAktif);
            for (ItemPesanan item : keranjang) {
                pesanan.tambahItem(item);
            }

            pesanan.bayar(pembayaran);
            pesananDAO.simpanTransaksi(pesanan);

            String struk = pesanan.getStrukTeks();
            keranjang.clear();
            uangDiterimaField.clear();
            qrisRefField.clear();
            updateRingkasanKeranjang();

            statusUpdater.accept("Transaksi " + nomorNota + " berhasil disimpan ke PostgreSQL!");
            if (onTransaksiDisimpan != null) {
                onTransaksiDisimpan.run();
            }
            FormatUtil.showStrukDialog(getScene().getWindow(), "Transaksi Berhasil - " + nomorNota, struk);
        } catch (InputTidakValidException ex) {
            FormatUtil.showWarning(getScene().getWindow(), "Pembayaran Ditolak", ex.getMessage());
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database",
                    "Gagal menyimpan transaksi ke PostgreSQL:\n" + ex.getMessage());
        }
    }

    private void jalankanDemoStruk129() {
        try {
            Produk iceToffee = produkDAO.findByKode("IC02");
            Produk mixueIce = produkDAO.findByKode("IC01");
            Produk bobaSundae = produkDAO.findByKode("SD01");
            Produk bobaToffee = produkDAO.findByKode("SD02");
            if (iceToffee == null || mixueIce == null || bobaSundae == null || bobaToffee == null) {
                FormatUtil.showWarning(getScene().getWindow(), "Produk Demo Tidak Lengkap",
                        "Pastikan produk IC01, IC02, SD01, dan SD02 tersedia di database.");
                return;
            }

            Kasir kasirDemo = kasirAktif != null ? kasirAktif : new Kasir("80220180501", "Kasir Wonosari");
            Pesanan nota = new Pesanan("250421114810029", 129, "DINE IN",
                    LocalDateTime.of(2025, 4, 21, 11, 42, 47), kasirDemo, outletAktif);
            nota.tambahItem(new ItemPesanan(iceToffee, 20));
            nota.tambahItem(new ItemPesanan(mixueIce, 14));
            nota.tambahItem(new ItemPesanan(bobaSundae, 1));
            nota.tambahItem(new ItemPesanan(bobaToffee, 1));
            nota.tambahItem(new ItemPesanan(iceToffee, 1, "Extra Packaging*1", BIAYA_EXTRA_PACKAGING));
            nota.bayar(new Tunai(314000));

            FormatUtil.showStrukDialog(getScene().getWindow(), "Demo Struk #129", nota.getStrukTeks());

            if (!pesananDAO.existsByNomorNota(nota.getNomorNota())) {
                if (FormatUtil.confirm(getScene().getWindow(), "Simpan Demo Struk #129",
                        "Simpan Demo Struk #129 ke database PostgreSQL?")) {
                    pesananDAO.simpanTransaksi(nota);
                    statusUpdater.accept("Demo Struk #129 berhasil disimpan ke PostgreSQL.");
                    if (onTransaksiDisimpan != null) {
                        onTransaksiDisimpan.run();
                    }
                }
            } else {
                statusUpdater.accept("Demo Struk #129 sudah tersimpan di PostgreSQL.");
            }
        } catch (InputTidakValidException | SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Gagal Demo Struk", ex.getMessage());
        }
    }
}
