package app.ui;

import app.model.User;
import app.service.AuthService;

import javax.swing.*;
import java.awt.*;

public class LoginDialog extends JDialog {
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginBtn = new JButton("Login");
    private final JButton signupBtn = new JButton("Sign Up");
    private final JButton cancelBtn = new JButton("Cancel");

    private final AuthService auth = new AuthService();
    private User loggedInUser;

    public LoginDialog(Frame owner) {
        super(owner, "Login", true);
        buildUI();
        setSize(380, 220);
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(loginBtn);
    }

    private void buildUI() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        addRow(form, gc, r++, "Username", usernameField);
        addRow(form, gc, r++, "Password", passwordField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(signupBtn);
        buttons.add(cancelBtn);
        buttons.add(loginBtn);

        loginBtn.addActionListener(e -> onLogin());
        signupBtn.addActionListener(e -> onSignup());
        cancelBtn.addActionListener(e -> onCancel());

        getContentPane().setLayout(new BorderLayout());
        JLabel title = new JLabel("Lost & Found — Please sign in", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        getContentPane().add(title, BorderLayout.NORTH);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gc, int row, String label, JComponent field) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; panel.add(new JLabel(label+":"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1; panel.add(field, gc);
    }

    private void onLogin() {
        String u = usernameField.getText().trim();
        String p = new String(passwordField.getPassword());
        try {
            loggedInUser = auth.login(u, p);
            setVisible(false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Login failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onSignup() {
        SignUpDialog dlg = new SignUpDialog((Frame) getOwner());
        dlg.setVisible(true);
        if (dlg.isAccepted()) {
            // Pre-fill with the new account
            usernameField.setText(dlg.getUsername());
            passwordField.setText("");
            JOptionPane.showMessageDialog(this, "Account created. Please log in.");
        }
    }

    private void onCancel() {
        loggedInUser = null;
        setVisible(false);
    }

    public User getLoggedInUser() { return loggedInUser; }
}
