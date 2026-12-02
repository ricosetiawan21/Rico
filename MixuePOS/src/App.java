import cli.AppCLI;
import gui.MixuePOSApp;

/**
 * Entry point Sistem Kasir Mixue (MixuePOS).
 * Jalankan tanpa argumen untuk membuka GUI JavaFX, atau sertakan --cli untuk mode terminal.
 */
public class App {
    public static void main(String[] args) {
        if (args != null && args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            AppCLI.main(args);
        } else {
            MixuePOSApp.main(args);
        }
    }
}
