package gui;

import dao.DatabaseInitializer;
import dao.KasirDAO;
import dao.OutletDAO;
import dao.PostgreSQLConnection;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.Kasir;
import model.Outlet;

/**
 * Aplikasi GUI JavaFX Utama untuk Sistem Kasir Mixue (MixuePOS + PostgreSQL + DAO).
 */
public class MixuePOSApp extends Application {
    private final KasirDAO kasirDAO = new KasirDAO();
    private final OutletDAO outletDAO = new OutletDAO();

    private Kasir kasirAktif;
    private Outlet outletAktif;

    private Stage primaryStage;
    private Label lblOutletHeader;
    private Label lblKasirBadge;
    private Label lblStatusBar;

    private KasirTabPane kasirTabPane;
    private ProdukTabPane produkTabPane;
    private RiwayatTabPane riwayatTabPane;
    private PengaturanTabPane pengaturanTabPane;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        try {
            DatabaseInitializer.ensureInitialized();
            outletAktif = outletDAO.getDefaultOutlet();
            List<Kasir> daftarKasir = kasirDAO.getAll();
            if (daftarKasir.isEmpty()) {
                FormatUtil.showError(null, "Data Kosong",
                        "Tidak ada data kasir di tabel mixue.kasir.");
                Platform.exit();
                return;
            }
            kasirAktif = pilihKasirDialog(daftarKasir);
            if (kasirAktif == null) {
                Platform.exit();
                return;
            }
        } catch (SQLException ex) {
            FormatUtil.showError(null, "Koneksi PostgreSQL Gagal",
                    "Tidak dapat terhubung ke PostgreSQL:\n"
                            + PostgreSQLConnection.getDatabaseInfo() + "\n\nDetail: " + ex.getMessage());
            Platform.exit();
            return;
        }

        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildTabs());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1220, 760);
        URL cssUrl = MixuePOSApp.class.getResource("/gui/mixue.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle("MixuePOS - Sistem Kasir Mixue (PostgreSQL)");
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();

        setStatus("Terhubung ke PostgreSQL (" + PostgreSQLConnection.getDatabaseInfo() + ") | Selamat bertugas, "
                + kasirAktif.getNama() + "!");
    }

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.getStyleClass().add("mixue-header");
        header.setAlignment(Pos.CENTER_LEFT);

        VBox brandBox = new VBox(2);
        Label title = new Label("MIXUE ICE CREAM & TEA - POS");
        title.getStyleClass().add("mixue-title");
        lblOutletHeader = new Label(formatOutletLabel(outletAktif));
        lblOutletHeader.getStyleClass().add("mixue-subtitle");
        brandBox.getChildren().addAll(title, lblOutletHeader);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label dbBadge = new Label("PostgreSQL: oop.mixue");
        dbBadge.getStyleClass().add("badge-db");

        lblKasirBadge = new Label("Kasir: " + kasirAktif.getNama() + " (" + kasirAktif.getIdKasir() + ")");
        lblKasirBadge.getStyleClass().add("badge-kasir");

        Button gantiKasirBtn = new Button("Ganti Kasir");
        gantiKasirBtn.getStyleClass().add("btn-secondary");
        gantiKasirBtn.setOnAction(e -> handleGantiKasir());

        header.getChildren().addAll(brandBox, spacer, dbBadge, lblKasirBadge, gantiKasirBtn);
        return header;
    }

    private TabPane buildTabs() {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        riwayatTabPane = new RiwayatTabPane(this::setStatus);
        kasirTabPane = new KasirTabPane(kasirAktif, outletAktif, this::setStatus, () -> {
            if (riwayatTabPane != null) {
                riwayatTabPane.refresh();
            }
        });
        produkTabPane = new ProdukTabPane(this::setStatus, () -> kasirTabPane.refreshProduk());
        pengaturanTabPane = new PengaturanTabPane(
                this::setStatus,
                outletBaru -> {
                    this.outletAktif = outletBaru;
                    lblOutletHeader.setText(formatOutletLabel(outletBaru));
                    kasirTabPane.setOutletAktif(outletBaru);
                },
                () -> {
                    try {
                        List<Kasir> updatedList = kasirDAO.getAll();
                        for (Kasir k : updatedList) {
                            if (k.getIdKasir().equals(kasirAktif.getIdKasir())) {
                                kasirAktif = k;
                                lblKasirBadge.setText("Kasir: " + k.getNama() + " (" + k.getIdKasir() + ")");
                                kasirTabPane.setKasirAktif(k);
                                break;
                            }
                        }
                    } catch (SQLException ignored) {
                    }
                }
        );

        Tab tabKasir = new Tab("Kasir / Pesanan", kasirTabPane);
        Tab tabProduk = new Tab("Manajemen Produk", produkTabPane);
        Tab tabRiwayat = new Tab("Riwayat Transaksi", riwayatTabPane);
        Tab tabPengaturan = new Tab("Kasir & Outlet", pengaturanTabPane);

        tabPane.getTabs().addAll(tabKasir, tabProduk, tabRiwayat, tabPengaturan);
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == tabRiwayat) {
                riwayatTabPane.refresh();
            } else if (n == tabKasir) {
                kasirTabPane.refreshProduk();
            }
        });
        return tabPane;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("status-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        lblStatusBar = new Label("Memuat sistem...");
        bar.getChildren().add(lblStatusBar);
        return bar;
    }

    private void setStatus(String pesan) {
        if (lblStatusBar != null) {
            lblStatusBar.setText(pesan);
        }
    }

    private String formatOutletLabel(Outlet outlet) {
        if (outlet == null) return "Outlet Mixue";
        return outlet.getNamaOutlet() + "  |  " + outlet.getAlamat();
    }

    private void handleGantiKasir() {
        try {
            List<Kasir> daftarKasir = kasirDAO.getAll();
            Kasir baru = pilihKasirDialog(daftarKasir);
            if (baru != null) {
                this.kasirAktif = baru;
                lblKasirBadge.setText("Kasir: " + baru.getNama() + " (" + baru.getIdKasir() + ")");
                kasirTabPane.setKasirAktif(baru);
                setStatus("Kasir aktif diganti ke: " + baru.getNama() + " (" + baru.getIdKasir() + ")");
            }
        } catch (SQLException ex) {
            FormatUtil.showError(primaryStage, "Error Database", "Gagal memuat daftar kasir:\n" + ex.getMessage());
        }
    }

    private Kasir pilihKasirDialog(List<Kasir> daftarKasir) {
        Dialog<Kasir> dialog = new Dialog<>();
        if (primaryStage != null && primaryStage.isShowing()) {
            dialog.initOwner(primaryStage);
        }
        dialog.setTitle("Login Kasir MixuePOS");
        dialog.setHeaderText("Pilih Kasir yang Bertugas\nOutlet: " + (outletAktif != null ? outletAktif.getNamaOutlet() : "-"));

        ButtonType loginBtnType = new ButtonType("Masuk", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(loginBtnType, ButtonType.CANCEL);

        ComboBox<Kasir> combo = new ComboBox<>(FXCollections.observableArrayList(daftarKasir));
        combo.setMaxWidth(Double.MAX_VALUE);
        if (kasirAktif != null && daftarKasir.contains(kasirAktif)) {
            combo.setValue(kasirAktif);
        } else if (!daftarKasir.isEmpty()) {
            combo.getSelectionModel().selectFirst();
        }

        VBox content = new VBox(10,
                new Label("Silakan pilih akun kasir dari database PostgreSQL:"),
                combo);
        content.setPadding(new Insets(12));
        content.setPrefWidth(360);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(btn -> btn == loginBtnType ? combo.getValue() : null);
        Optional<Kasir> res = dialog.showAndWait();
        return res.orElse(null);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
