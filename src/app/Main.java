package app;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UIManager.LookAndFeelInfo;
import app.ui.MainFrame;
import app.ui.AdminFrame;
import app.ui.LoginDialog;
import app.model.User;
import app.service.AuthService;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            setNimbusIfAvailable();
            
            // Ensure default admin user exists
            AuthService authService = new AuthService();
            authService.ensureAdminExists();
            
            LoginDialog dlg = new LoginDialog(null);
            dlg.setVisible(true);
            User u = dlg.getLoggedInUser();
            if (u == null) {
                // canceled
                return;
            }
            
            // Launch appropriate interface based on user role
            if (u.isAdmin()) {
                new AdminFrame(u).setVisible(true);
            } else {
                new MainFrame(u).setVisible(true);
            }
        });
    }

    private static void setNimbusIfAvailable() {
        try {
            for (LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (Exception ignore) {}
    }
}
