package gui;

import dao.KasirDAO;
import dao.OutletDAO;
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
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import model.Kasir;
import model.Outlet;

/**
 * Tab Kelola Kasir & Outlet: CRUD tabel mixue.kasir dan mixue.outlet di PostgreSQL.
 */
public final class PengaturanTabPane extends SplitPane {
    private final KasirDAO kasirDAO = new KasirDAO();
    private final OutletDAO outletDAO = new OutletDAO();

    private final ObservableList<Kasir> listKasir = FXCollections.observableArrayList();
    private final ObservableList<Outlet> listOutlet = FXCollections.observableArrayList();

    private final Consumer<String> statusUpdater;
    private final Consumer<Outlet> onOutletAktifChanged;
    private final Runnable onKasirChanged;

    private TableView<Kasir> kasirTable;
    private TextField idKasirField;
    private TextField namaKasirField;

    private TableView<Outlet> outletTable;
    private TextField namaOutletField;
    private TextArea alamatOutletField;

    public PengaturanTabPane(Consumer<String> statusUpdater,
                             Consumer<Outlet> onOutletAktifChanged,
                             Runnable onKasirChanged) {
        this.statusUpdater = statusUpdater;
        this.onOutletAktifChanged = onOutletAktifChanged;
        this.onKasirChanged = onKasirChanged;

        setPadding(new Insets(12));
        setDividerPositions(0.5);

        getItems().addAll(buildKasirPane(), buildOutletPane());
        refresh();
    }

    public void refresh() {
        try {
            listKasir.setAll(kasirDAO.getAll());
            listOutlet.setAll(outletDAO.getAll());
        } catch (SQLException ex) {
            statusUpdater.accept("Gagal memuat kasir/outlet: " + ex.getMessage());
        }
    }

    private VBox buildKasirPane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Kelola Data Kasir");
        title.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> refresh());
        header.getChildren().addAll(title, spacer, refreshBtn);

        kasirTable = new TableView<>(listKasir);
        kasirTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(kasirTable, Priority.ALWAYS);

        TableColumn<Kasir, String> colId = new TableColumn<>("ID Kasir");
        colId.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getIdKasir()));

        TableColumn<Kasir, String> colNama = new TableColumn<>("Nama Kasir");
        colNama.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNama()));

        kasirTable.getColumns().addAll(List.of(colId, colNama));
        kasirTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                idKasirField.setText(n.getIdKasir());
                namaKasirField.setText(n.getNama());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        idKasirField = new TextField();
        idKasirField.setPromptText("Contoh: 80220180503");
        namaKasirField = new TextField();
        namaKasirField.setPromptText("Contoh: Rina");

        form.add(new Label("ID Kasir"), 0, 0);
        form.add(idKasirField, 1, 0);
        form.add(new Label("Nama Kasir"), 0, 1);
        form.add(namaKasirField, 1, 1);
        GridPane.setHgrow(idKasirField, Priority.ALWAYS);
        GridPane.setHgrow(namaKasirField, Priority.ALWAYS);

        Button addBtn = new Button("Tambah");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> tambahKasir());

        Button updBtn = new Button("Update");
        updBtn.getStyleClass().add("btn-success");
        updBtn.setOnAction(e -> updateKasir());

        Button delBtn = new Button("Hapus");
        delBtn.getStyleClass().add("btn-danger");
        delBtn.setOnAction(e -> hapusKasir());

        Button clrBtn = new Button("Bersihkan");
        clrBtn.getStyleClass().add("btn-secondary");
        clrBtn.setOnAction(e -> {
            kasirTable.getSelectionModel().clearSelection();
            idKasirField.clear();
            namaKasirField.clear();
        });

        HBox btnBar = new HBox(8, addBtn, updBtn, delBtn, clrBtn);
        box.getChildren().addAll(header, kasirTable, form, btnBar);
        return box;
    }

    private VBox buildOutletPane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("card-pane");
        box.setPadding(new Insets(14));

        Label title = new Label("Kelola Data Outlet");
        title.getStyleClass().add("section-title");

        outletTable = new TableView<>(listOutlet);
        outletTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(outletTable, Priority.ALWAYS);

        TableColumn<Outlet, String> colNama = new TableColumn<>("Nama Outlet");
        colNama.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNamaOutlet()));

        TableColumn<Outlet, String> colAlamat = new TableColumn<>("Alamat");
        colAlamat.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getAlamat()));

        outletTable.getColumns().addAll(List.of(colNama, colAlamat));
        outletTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                namaOutletField.setText(n.getNamaOutlet());
                alamatOutletField.setText(n.getAlamat());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        namaOutletField = new TextField();
        namaOutletField.setPromptText("Nama cabang Mixue");
        alamatOutletField = new TextArea();
        alamatOutletField.setPromptText("Alamat lengkap outlet");
        alamatOutletField.setPrefRowCount(2);
        alamatOutletField.setWrapText(true);

        form.add(new Label("Nama Outlet"), 0, 0);
        form.add(namaOutletField, 1, 0);
        form.add(new Label("Alamat"), 0, 1);
        form.add(alamatOutletField, 1, 1);
        GridPane.setHgrow(namaOutletField, Priority.ALWAYS);
        GridPane.setHgrow(alamatOutletField, Priority.ALWAYS);

        Button addBtn = new Button("Tambah");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> tambahOutlet());

        Button updBtn = new Button("Update");
        updBtn.getStyleClass().add("btn-success");
        updBtn.setOnAction(e -> updateOutlet());

        Button aktifBtn = new Button("Jadikan Outlet Aktif");
        aktifBtn.getStyleClass().add("btn-secondary");
        aktifBtn.setOnAction(e -> {
            Outlet sel = outletTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                FormatUtil.showWarning(getScene().getWindow(), "Pilih Outlet", "Pilih outlet terlebih dahulu.");
                return;
            }
            onOutletAktifChanged.accept(sel);
            statusUpdater.accept("Outlet aktif diganti ke: " + sel.getNamaOutlet());
        });

        Button delBtn = new Button("Hapus");
        delBtn.getStyleClass().add("btn-danger");
        delBtn.setOnAction(e -> hapusOutlet());

        HBox btnBar = new HBox(8, addBtn, updBtn, aktifBtn, delBtn);
        box.getChildren().addAll(title, outletTable, form, btnBar);
        return box;
    }

    private void tambahKasir() {
        String id = idKasirField.getText() == null ? "" : idKasirField.getText().trim();
        String nama = namaKasirField.getText() == null ? "" : namaKasirField.getText().trim();
        if (id.isEmpty() || nama.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi", "ID dan Nama Kasir wajib diisi.");
            return;
        }
        try {
            kasirDAO.insert(new Kasir(id, nama));
            refresh();
            idKasirField.clear();
            namaKasirField.clear();
            statusUpdater.accept("Kasir " + nama + " berhasil ditambahkan.");
            if (onKasirChanged != null) onKasirChanged.run();
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                FormatUtil.showWarning(getScene().getWindow(), "ID Duplikat", "ID Kasir " + id + " sudah terdaftar.");
            } else {
                FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
            }
        }
    }

    private void updateKasir() {
        Kasir sel = kasirTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Kasir", "Pilih baris kasir yang akan di-update.");
            return;
        }
        String id = idKasirField.getText() == null ? "" : idKasirField.getText().trim();
        String nama = namaKasirField.getText() == null ? "" : namaKasirField.getText().trim();
        if (id.isEmpty() || nama.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi", "ID dan Nama Kasir wajib diisi.");
            return;
        }
        try {
            kasirDAO.update(sel.getIdKasir(), new Kasir(id, nama));
            refresh();
            statusUpdater.accept("Data kasir berhasil diperbarui.");
            if (onKasirChanged != null) onKasirChanged.run();
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
        }
    }

    private void hapusKasir() {
        Kasir sel = kasirTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Kasir", "Pilih kasir yang ingin dihapus.");
            return;
        }
        if (!FormatUtil.confirm(getScene().getWindow(), "Konfirmasi Hapus",
                "Hapus kasir " + sel.getNama() + " (" + sel.getIdKasir() + ")?")) {
            return;
        }
        try {
            kasirDAO.delete(sel.getIdKasir());
            refresh();
            idKasirField.clear();
            namaKasirField.clear();
            statusUpdater.accept("Kasir " + sel.getNama() + " dihapus.");
            if (onKasirChanged != null) onKasirChanged.run();
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                FormatUtil.showWarning(getScene().getWindow(), "Tidak Dapat Dihapus",
                        "Kasir sudah memiliki riwayat transaksi sehingga tidak bisa dihapus.");
            } else {
                FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
            }
        }
    }

    private void tambahOutlet() {
        String nama = namaOutletField.getText() == null ? "" : namaOutletField.getText().trim();
        String alamat = alamatOutletField.getText() == null ? "" : alamatOutletField.getText().trim();
        if (nama.isEmpty() || alamat.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi", "Nama dan Alamat Outlet wajib diisi.");
            return;
        }
        try {
            outletDAO.insert(new Outlet(nama, alamat));
            refresh();
            namaOutletField.clear();
            alamatOutletField.clear();
            statusUpdater.accept("Outlet " + nama + " berhasil ditambahkan.");
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
        }
    }

    private void updateOutlet() {
        Outlet sel = outletTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Outlet", "Pilih outlet yang ingin di-update.");
            return;
        }
        String nama = namaOutletField.getText() == null ? "" : namaOutletField.getText().trim();
        String alamat = alamatOutletField.getText() == null ? "" : alamatOutletField.getText().trim();
        if (nama.isEmpty() || alamat.isEmpty()) {
            FormatUtil.showWarning(getScene().getWindow(), "Validasi", "Nama dan Alamat Outlet wajib diisi.");
            return;
        }
        try {
            Outlet updated = new Outlet(sel.getId(), nama, alamat);
            outletDAO.update(updated);
            refresh();
            onOutletAktifChanged.accept(updated);
            statusUpdater.accept("Data outlet berhasil diperbarui.");
        } catch (SQLException ex) {
            FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
        }
    }

    private void hapusOutlet() {
        Outlet sel = outletTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            FormatUtil.showWarning(getScene().getWindow(), "Pilih Outlet", "Pilih outlet yang ingin dihapus.");
            return;
        }
        if (listOutlet.size() <= 1) {
            FormatUtil.showWarning(getScene().getWindow(), "Tidak Dapat Dihapus",
                    "Minimal harus tersisa 1 outlet di sistem.");
            return;
        }
        if (!FormatUtil.confirm(getScene().getWindow(), "Konfirmasi Hapus",
                "Hapus outlet " + sel.getNamaOutlet() + "?")) {
            return;
        }
        try {
            outletDAO.delete(sel.getId());
            refresh();
            statusUpdater.accept("Outlet " + sel.getNamaOutlet() + " dihapus.");
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                FormatUtil.showWarning(getScene().getWindow(), "Tidak Dapat Dihapus",
                        "Outlet ini sudah dipakai pada transaksi sebelumnya.");
            } else {
                FormatUtil.showError(getScene().getWindow(), "Error Database", ex.getMessage());
            }
        }
    }
}
