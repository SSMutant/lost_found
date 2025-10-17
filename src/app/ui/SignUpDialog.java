package app.ui;

import app.service.AuthService;
import app.model.User;

import javax.swing.*;
import java.awt.*;

public class SignUpDialog extends JDialog {
    private final JTextField usernameField = new JTextField();
    private final JTextField fullNameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();

    private final JButton createBtn = new JButton("Create Account");
    private final JButton cancelBtn = new JButton("Cancel");

    private boolean accepted = false;

    private final AuthService auth = new AuthService();

    public SignUpDialog(Frame owner) {
        super(owner, "Sign Up", true);
        buildUI();
        setSize(420, 320);
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(createBtn);
    }

    private void buildUI() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, gc, r++, "Username*", usernameField);
        addRow(form, gc, r++, "Full name", fullNameField);
        addRow(form, gc, r++, "Email", emailField);
        addRow(form, gc, r++, "Password*", passwordField);
        addRow(form, gc, r++, "Confirm*", confirmField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelBtn);
        buttons.add(createBtn);

        createBtn.addActionListener(e -> onCreate());
        cancelBtn.addActionListener(e -> onCancel());

        getContentPane().setLayout(new BorderLayout());
        JLabel title = new JLabel("Create your account", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        getContentPane().add(title, BorderLayout.NORTH);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gc, int row, String label, JComponent field) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; panel.add(new JLabel(label+":"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1; panel.add(field, gc);
    }

    private void onCreate() {
        String u = usernameField.getText().trim();
        String fn = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String p1 = new String(passwordField.getPassword());
        String p2 = new String(confirmField.getPassword());
        if (!p1.equals(p2)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            auth.signup(u, p1, fn, email);
            accepted = true;
            setVisible(false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Sign up failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onCancel() {
        accepted = false;
        setVisible(false);
    }

    public boolean isAccepted() { return accepted; }
    public String getUsername() { return usernameField.getText().trim(); }
}
