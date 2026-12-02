package gui;

import dao.ProdukDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import model.IceCream;
import model.Minuman;
import model.Produk;
import model.Sundae;

/**
 * Tab Manajemen Produk: CRUD produk langsung ke PostgreSQL melalui ProdukDAO.
 */
public final class ProdukTabPane extends SplitPane {
    private final ProdukDAO produkDAO = new ProdukDAO();
    private final ObservableList<Produk> data = FXCollections.observableArrayList();
    private final FilteredList<Produk> filtered = new FilteredList<>(data, p -> true);

    private final Consumer<String> statusUpdater;
    private final Runnable onProdukChanged;

    private TableView<Produk> table;
    private TextField searchField;
    private TextField kodeField;
    private ComboBox<String> kategoriCombo;
    private TextField namaField;
    private TextField hargaField;
    private Label lblDetail;
    private TextField detailField;

    public ProdukTabPane(Consumer<String> statusUpdater, Runnable onProdukChanged) {
        this.statusUpdater = statusUpdater;
        this.onProdukChanged = onProdukChanged;

        setPadding(new Insets(12));
        setDividerPositions(0.62);

        getItems().addAll(buildTablePane(), buildFormPane());
        refresh();
    }

    public void refresh() {
        try {
            data.setAll(produkDAO.getAll());
            applyFilter();
        } catch (SQLException ex) {
            statusUpdater.accept("Gagal memuat data produk: " + ex.getMessage());
            FormatUtil.showError(getScene() != null ? getScene().getWindow() : null,
                    "Error Database", "Gagal memuat data produk:\n" + ex.getMessage());
        }
    }

    private VBox buildTablePane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Daftar Produk (PostgreSQL)");
        title.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> {
            refresh();
            statusUpdater.accept("Data produk dimuat ulang dari PostgreSQL.");
        });
        header.getChildren().addAll(title, spacer, refreshBtn);

        searchField = new TextField();
        searchField.setPromptText("Filter berdasarkan kode, nama, kategori, atau detail...");
        searchField.textProperty().addListener((obs, o, n) -> applyFilter());

        table = new TableView<>(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Belum ada data produk."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Produk, String> colKode = new TableColumn<>("Kode");
        colKode.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getKode()));
        colKode.setMaxWidth(90);

        TableColumn<Produk, String> colKat = new TableColumn<>("Kategori");
        colKat.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getKategori()));
        colKat.setMaxWidth(115);

        TableColumn<Produk, String> colNama = new TableColumn<>("Nama Produk");
        colNama.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNama()));

        TableColumn<Produk, String> colHarga = new TableColumn<>("Harga");
        colHarga.setCellValueFactory(c -> new ReadOnlyStringWrapper(FormatUtil.rupiah(c.getValue().getHarga())));
        colHarga.setMaxWidth(120);

        TableColumn<Produk, String> colDetail = new TableColumn<>("Detail");
        colDetail.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDetail()));

        table.getColumns().addAll(List.of(colKode, colKat, colNama, colHarga, colDetail));
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                fillForm(newV);
            }
        });

        box.getChildren().addAll(header, searchField, table);
        return box;
    }

    private VBox buildFormPane() {
        VBox box = new VBox(12);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        Label title = new Label("Form Kelola Produk");
        title.getStyleClass().add("section-title");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);

        kodeField = new TextField();
        kodeField.setPromptText("Contoh: IC04");

        kategoriCombo = new ComboBox<>(FXCollections.observableArrayList("ICECREAM", "SUNDAE", "MINUMAN"));
        kategoriCombo.setValue("ICECREAM");
        kategoriCombo.setMaxWidth(Double.MAX_VALUE);
        kategoriCombo.valueProperty().addListener((obs, o, n) -> updateDetailLabel());

        namaField = new TextField();
        namaField.setPromptText("Contoh: Matcha Ice Cream");

        hargaField = new TextField();
        hargaField.setPromptText("Contoh: 10000");

        lblDetail = new Label("Atribut");
        detailField = new TextField();
        detailField.setPromptText("Contoh: Mix / Boba / Large");

        form.add(new Label("Kode Produk"), 0, 0);
        form.add(kodeField, 1, 0);
        form.add(new Label("Kategori"), 0, 1);
        form.add(kategoriCombo, 1, 1);
        form.add(new Label("Nama Produk"), 0, 2);
        form.add(namaField, 1, 2);
        form.add(new Label("Harga (Rp)"), 0, 3);
        form.add(hargaField, 1, 3);
        form.add(lblDetail, 0, 4);
        form.add(detailField, 1, 4);

        GridPane.setHgrow(kodeField, Priority.ALWAYS);
        GridPane.setHgrow(kategoriCombo, Priority.ALWAYS);
        GridPane.setHgrow(namaField, Priority.ALWAYS);
        GridPane.setHgrow(hargaField, Priority.ALWAYS);
        GridPane.setHgrow(detailField, Priority.ALWAYS);

        Button tambahBtn = new Button("Tambah Baru");
        tambahBtn.getStyleClass().add("btn-primary");
        tambahBtn.setMaxWidth(Double.MAX_VALUE);
        tambahBtn.setOnAction(e -> handleTambah());

        Button updateBtn = new Button("Update Terpilih");
        updateBtn.getStyleClass().add("btn-success");
        updateBtn.setMaxWidth(Double.MAX_VALUE);
        updateBtn.setOnAction(e -> handleUpdate());

        Button hapusBtn = new Button("Hapus Terpilih");
        hapusBtn.getStyleClass().add("btn-danger");
        hapusBtn.setMaxWidth(Double.MAX_VALUE);
        hapusBtn.setOnAction(e -> handleHapus());

        Button clearBtn = new Button("Bersihkan Form");
        clearBtn.getStyleClass().add("btn-secondary");
        clearBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setOnAction(e -> clearForm());

        HBox row1 = new HBox(8, tambahBtn, updateBtn);
        HBox.setHgrow(tambahBtn, Priority.ALWAYS);
        HBox.setHgrow(updateBtn, Priority.ALWAYS);

        HBox row2 = new HBox(8, hapusBtn, clearBtn);
        HBox.setHgrow(hapusBtn, Priority.ALWAYS);
        HBox.setHgrow(clearBtn, Priority.ALWAYS);

        updateDetailLabel();
        box.getChildren().addAll(title, form, row1, row2);
        return box;
    }

    private void updateDetailLabel() {
        String kat = kategoriCombo.getValue();
        if ("SUNDAE".equals(kat)) {
            lblDetail.setText("Topping");
            detailField.setPromptText("Contoh: Boba / Strawberry");
        } else if ("MINUMAN".equals(kat)) {
            lblDetail.setText("Ukuran");
            detailField.setPromptText("Contoh: Regular / Large");
        } else {
            lblDetail.setText("Atribut");
            detailField.setPromptText("Contoh: Original / Mix / Toffee");
        }
    }

    private void applyFilter() {
        String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        filtered.setPredicate(p -> kw.isEmpty()
                || p.getKode().toLowerCase().contains(kw)
                || p.getNama().toLowerCase().contains(kw)
                || p.getKategori().toLowerCase().contains(kw)
                || p.getDetail().toLowerCase().contains(kw));
    }

    private Produk bacaForm() {
        String kode = kodeField.getText() == null ? "" : kodeField.getText().trim().toUpperCase();
        String nama = namaField.getText() == null ? "" : namaField.getText().trim();
        String hargaRaw = hargaField.getText() == null ? "" : hargaField.getText().trim();
        String detail = detailField.getText() == null ? "" : detailField.getText().trim();
        String kategori = kategoriCombo.getValue();

        if (kode.isEmpty() || nama.isEmpty() || hargaRaw.isEmpty() || detail.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi Input",
                    "Semua field (Kode, Kategori, Nama, Harga, Detail) wajib diisi.");
            return null;
        }

        double harga;
        try {
            harga = Double.parseDouble(hargaRaw);
        } catch (NumberFormatException ex) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi Harga",
                    "Harga harus berupa angka valid.");
            return null;
        }
        if (harga < 0) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi Harga",
                    "Harga tidak boleh negatif.");
            return null;
        }

        return switch (kategori) {
            case "SUNDAE" -> new Sundae(kode, nama, harga, detail);
            case "MINUMAN" -> new Minuman(kode, nama, harga, detail);
            default -> new IceCream(kode, nama, harga, detail);
        };
    }

    private void handleTambah() {
        Produk p = bacaForm();
        if (p == null) return;
        try {
            if (produkDAO.findByKode(p.getKode()) != null) {
                FormatUtil.showWarning(getScene().getWindow(), "Kode Duplikat",
                        "Produk dengan kode " + p.getKode() + " sudah ada di database.");
                return;
            }
            produkDAO.insert(p);
            refresh();
            clearForm();
            statusUpdater.accept("Produk " + p.getKode() + " (" + p.getNama() + ") berhasil ditambahkan.");
            if (onProdukChanged != null) onProdukChanged.run();
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database",
                    "Gagal menambahkan produk:\n" + ex.getMessage());
        }
    }

    private void handleUpdate() {
        Produk selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Produk",
                    "Pilih baris produk pada tabel yang ingin di-update.");
            return;
        }
        Produk input = bacaForm();
        if (input == null) return;

        if (!FormatUtil.confirm(getScene().getWindow(), "Konfirmasi Update",
                "Update data produk " + selected.getKode() + "?")) {
            return;
        }

        try {
            if (produkDAO.update(selected.getKode(), input)) {
                refresh();
                clearForm();
                statusUpdater.accept("Produk " + input.getKode() + " berhasil diperbarui.");
                if (onProdukChanged != null) onProdukChanged.run();
            }
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                FormatUtil.showWarning(getScene().getWindow(), "Kode Duplikat",
                        "Kode produk " + input.getKode() + " sudah dipakai produk lain.");
            } else {
                FormatUtil.showError(getScene().getWindow(), "Error Database",
                        "Gagal memperbarui produk:\n" + ex.getMessage());
            }
        }
    }

    private void handleHapus() {
        Produk selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Produk",
                    "Pilih baris produk pada tabel yang ingin dihapus.");
            return;
        }
        if (!FormatUtil.confirm(getScene().getWindow(), "Konfirmasi Hapus",
                "Yakin ingin menghapus produk " + selected.getKode() + " - " + selected.getNama() + "?")) {
            return;
        }
        try {
            if (produkDAO.delete(selected.getKode())) {
                refresh();
                clearForm();
                statusUpdater.accept("Produk " + selected.getKode() + " berhasil dihapus.");
                if (onProdukChanged != null) onProdukChanged.run();
            }
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                FormatUtil.showWarning(getScene().getWindow(), "Tidak Dapat Dihapus",
                        "Produk " + selected.getKode() + " sudah pernah tercatat pada transaksi dan tidak dapat dihapus.");
            } else {
                FormatUtil.showError(getScene().getWindow(), "Error Database",
                        "Gagal menghapus produk:\n" + ex.getMessage());
            }
        }
    }

    private void fillForm(Produk p) {
        kodeField.setText(p.getKode());
        kategoriCombo.setValue(p.getKategori());
        namaField.setText(p.getNama());
        hargaField.setText(String.valueOf(Math.round(p.getHarga())));
        detailField.setText(p.getDetail());
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        kodeField.clear();
        kategoriCombo.setValue("ICECREAM");
        namaField.clear();
        hargaField.clear();
        detailField.clear();
    }
}
