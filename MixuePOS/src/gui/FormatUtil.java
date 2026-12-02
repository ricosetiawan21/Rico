package gui;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Window;

/**
 * Helper formatting mata uang Rupiah dan dialog Alert JavaFX.
 */
public final class FormatUtil {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private FormatUtil() {
    }

    public static String rupiah(double nominal) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_ID);
        nf.setMaximumFractionDigits(0);
        return "Rp" + nf.format(Math.round(nominal));
    }

    public static void showInfo(Window owner, String title, String message) {
        Alert alert = buildAlert(Alert.AlertType.INFORMATION, owner, title, message);
        alert.showAndWait();
    }

    public static void showWarning(Window owner, String title, String message) {
        Alert alert = buildAlert(Alert.AlertType.WARNING, owner, title, message);
        alert.showAndWait();
    }

    public static void showError(Window owner, String title, String message) {
        Alert alert = buildAlert(Alert.AlertType.ERROR, owner, title, message);
        alert.showAndWait();
    }

    public static boolean confirm(Window owner, String title, String message) {
        Alert alert = buildAlert(Alert.AlertType.CONFIRMATION, owner, title, message, ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.YES;
    }

    public static void showStrukDialog(Window owner, String title, String strukTeks) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText("Struk Transaksi Mixue");

        TextArea area = new TextArea(strukTeks);
        area.setEditable(false);
        area.setWrapText(false);
        area.setFont(Font.font("Consolas", 12));
        area.setPrefColumnCount(48);
        area.setPrefRowCount(22);

        VBox box = new VBox(area);
        VBox.setVgrow(area, Priority.ALWAYS);
        alert.getDialogPane().setContent(box);
        alert.setResizable(true);
        alert.showAndWait();
    }

    private static Alert buildAlert(Alert.AlertType type, Window owner, String title, String message, ButtonType... buttons) {
        Alert alert = buttons.length > 0 ? new Alert(type, message, buttons) : new Alert(type, message);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert;
    }
}
