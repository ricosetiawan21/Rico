package gui;

import dao.PesananDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import model.ItemPesanan;
import model.Pesanan;

/**
 * Tab Riwayat Transaksi: menampilkan daftar pesanan, detail item, statistik omzet, dan preview struk dari PostgreSQL.
 */
public final class RiwayatTabPane extends VBox {
    private final PesananDAO pesananDAO = new PesananDAO();
    private final ObservableList<Pesanan> listPesanan = FXCollections.observableArrayList();
    private final ObservableList<ItemPesanan> listItem = FXCollections.observableArrayList();

    private final Consumer<String> statusUpdater;

    private Label lblTotalTransaksi;
    private Label lblTotalItem;
    private Label lblTotalOmzet;
    private TableView<Pesanan> pesananTable;
    private TableView<ItemPesanan> itemTable;
    private TextArea strukArea;

    public RiwayatTabPane(Consumer<String> statusUpdater) {
        this.statusUpdater = statusUpdater;

        setSpacing(12);
        setPadding(new Insets(12));

        getChildren().addAll(buildStatBar(), buildContentSplit());
        refresh();
    }

    public void refresh() {
        try {
            listPesanan.setAll(pesananDAO.getAllRiwayat());
            double[] stat = pesananDAO.getRingkasanStatistik();
            lblTotalTransaksi.setText(String.valueOf((long) stat[0]));
            lblTotalItem.setText(String.valueOf((long) stat[1]));
            lblTotalOmzet.setText(FormatUtil.rupiah(stat[2]));

            if (listPesanan.isEmpty()) {
                listItem.clear();
                strukArea.clear();
            } else if (pesananTable.getSelectionModel().getSelectedItem() == null) {
                pesananTable.getSelectionModel().selectFirst();
            }
        } catch (SQLException ex) {
            statusUpdater.accept("Gagal memuat riwayat transaksi: " + ex.getMessage());
            FormatUtil.showError(getScene() != null ? getScene().getWindow() : null,
                    "Error Database", "Gagal memuat riwayat transaksi:\n" + ex.getMessage());
        }
    }

    private HBox buildStatBar() {
        HBox bar = new HBox(12);
        lblTotalTransaksi = new Label("0");
        lblTotalItem = new Label("0");
        lblTotalOmzet = new Label("Rp0");

        VBox c1 = createStatCard("TOTAL TRANSAKSI", lblTotalTransaksi);
        VBox c2 = createStatCard("TOTAL ITEM TERJUAL", lblTotalItem);
        VBox c3 = createStatCard("TOTAL OMZET", lblTotalOmzet);

        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);
        HBox.setHgrow(c3, Priority.ALWAYS);
        bar.getChildren().addAll(c1, c2, c3);
        return bar;
    }

    private VBox createStatCard(String labelText, Label valueLabel) {
        VBox card = new VBox(4);
        card.getStyleClass().add("stat-card");
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("stat-label");
        valueLabel.getStyleClass().add("stat-value");
        card.getChildren().addAll(lbl, valueLabel);
        return card;
    }

    private SplitPane buildContentSplit() {
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.58);
        VBox.setVgrow(split, Priority.ALWAYS);

        // Kiri: Tabel Riwayat Transaksi
        VBox left = new VBox(10);
        left.getStyleClass().add("card-pane");
        left.setPadding(new Insets(14));

        HBox leftHeader = new HBox(8);
        leftHeader.setAlignment(Pos.CENTER_LEFT);
        Label leftTitle = new Label("Riwayat Transaksi (PostgreSQL)");
        leftTitle.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> {
            refresh();
            statusUpdater.accept("Riwayat transaksi diperbarui dari PostgreSQL.");
        });

        Button hapusBtn = new Button("Hapus Transaksi");
        hapusBtn.getStyleClass().add("btn-danger");
        hapusBtn.setOnAction(e -> handleHapusTransaksi());

        leftHeader.getChildren().addAll(leftTitle, spacer, refreshBtn, hapusBtn);

        pesananTable = new TableView<>(listPesanan);
        pesananTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        pesananTable.setPlaceholder(new Label("Belum ada transaksi tersimpan."));
        VBox.setVgrow(pesananTable, Priority.ALWAYS);

        TableColumn<Pesanan, String> colNota = new TableColumn<>("Nomor Nota");
        colNota.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNomorNota()));

        TableColumn<Pesanan, String> colAntrian = new TableColumn<>("No.");
        colAntrian.setCellValueFactory(c -> new ReadOnlyStringWrapper("#" + c.getValue().getNomorAntrian()));
        colAntrian.setMaxWidth(55);

        TableColumn<Pesanan, String> colLayanan = new TableColumn<>("Layanan");
        colLayanan.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTipeLayanan()));
        colLayanan.setMaxWidth(95);

        TableColumn<Pesanan, String> colWaktu = new TableColumn<>("Waktu");
        colWaktu.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getWaktuPesan().format(Pesanan.FORMAT_WAKTU)));

        TableColumn<Pesanan, String> colKasir = new TableColumn<>("Kasir");
        colKasir.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getKasir() != null ? c.getValue().getKasir().getNama() : "-"));

        TableColumn<Pesanan, String> colQty = new TableColumn<>("Qty");
        colQty.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getJumlahProduk())));
        colQty.setMaxWidth(55);

        TableColumn<Pesanan, String> colTotal = new TableColumn<>("Total");
        colTotal.setCellValueFactory(c -> new ReadOnlyStringWrapper(FormatUtil.rupiah(c.getValue().hitungTotal())));

        TableColumn<Pesanan, String> colBayar = new TableColumn<>("Metode");
        colBayar.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getPembayaran() != null ? c.getValue().getPembayaran().getMetode() : "-"));
        colBayar.setMaxWidth(80);

        pesananTable.getColumns().addAll(List.of(colNota, colAntrian, colLayanan, colWaktu, colKasir, colQty, colTotal, colBayar));
        pesananTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                tampilkanDetail(newV);
            } else {
                listItem.clear();
                strukArea.clear();
            }
        });

        left.getChildren().addAll(leftHeader, pesananTable);

        // Kanan: Detail Item + Struk Nota
        VBox right = new VBox(10);
        right.getStyleClass().add("card-pane");
        right.setPadding(new Insets(14));

        Label itemTitle = new Label("Detail Item Pesanan");
        itemTitle.getStyleClass().add("section-title");

        itemTable = new TableView<>(listItem);
        itemTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        itemTable.setPlaceholder(new Label("Pilih transaksi untuk melihat item."));
        itemTable.setPrefHeight(180);

        TableColumn<ItemPesanan, String> colItemNama = new TableColumn<>("Produk");
        colItemNama.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNamaProduk()));

        TableColumn<ItemPesanan, String> colItemQty = new TableColumn<>("Qty");
        colItemQty.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getKuantitas())));
        colItemQty.setMaxWidth(55);

        TableColumn<ItemPesanan, String> colItemSpec = new TableColumn<>("Spesifikasi");
        colItemSpec.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getSpesifikasi().isEmpty() ? "-" : c.getValue().getSpesifikasi()));

        TableColumn<ItemPesanan, String> colItemSub = new TableColumn<>("Subtotal");
        colItemSub.setCellValueFactory(c -> new ReadOnlyStringWrapper(FormatUtil.rupiah(c.getValue().getSubtotal())));

        itemTable.getColumns().addAll(List.of(colItemNama, colItemQty, colItemSpec, colItemSub));

        Label strukTitle = new Label("Preview Struk Nota");
        strukTitle.getStyleClass().add("section-title");

        strukArea = new TextArea();
        strukArea.setEditable(false);
        strukArea.setFont(Font.font("Consolas", 12));
        VBox.setVgrow(strukArea, Priority.ALWAYS);

        right.getChildren().addAll(itemTitle, itemTable, strukTitle, strukArea);

        split.getItems().addAll(left, right);
        return split;
    }

    private void tampilkanDetail(Pesanan p) {
        strukArea.setText(p.getStrukTeks());
        try {
            listItem.setAll(pesananDAO.getItemsByNomorNota(p.getNomorNota()));
        } catch (SQLException ex) {
            statusUpdater.accept("Gagal memuat detail item: " + ex.getMessage());
        }
    }

    private void handleHapusTransaksi() {
        Pesanan selected = pesananTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Transaksi",
                    "Pilih transaksi pada tabel yang ingin dihapus.");
            return;
        }
        if (!FormatUtil.confirm(getScene().getWindow(), "Konfirmasi Hapus",
                "Hapus transaksi nota " + selected.getNomorNota() + " beserta seluruh detail itemnya?")) {
            return;
        }
        try {
            if (pesananDAO.deleteByNomorNota(selected.getNomorNota())) {
                refresh();
                statusUpdater.accept("Transaksi " + selected.getNomorNota() + " dihapus dari PostgreSQL.");
            }
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database",
                    "Gagal menghapus transaksi:\n" + ex.getMessage());
        }
    }
}
