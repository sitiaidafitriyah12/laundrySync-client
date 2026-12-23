import controller.ProsesPembayaranController;
import view.MainFrame;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            MainFrame frame = new MainFrame();
            String apiUrl = "http://localhost/tubespbo/application-tier/public";
            new ProsesPembayaranController(frame, apiUrl, "127.0.0.1", 8080);
            frame.setVisible(true);
        });
    }
}