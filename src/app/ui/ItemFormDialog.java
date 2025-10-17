package app.ui;

import app.model.Item;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ItemFormDialog extends JDialog {
    private final JTextField nameField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JTextField categoryField = new JTextField();
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"LOST", "FOUND"});
    private final JTextField locationField = new JTextField();
    private final JTextField dateField = new JTextField();
    private final JTextField reporterField = new JTextField();
    private final JTextField contactField = new JTextField();

    private Path selectedImage;
    private final JLabel imageLabel = new JLabel("No image selected");

    private boolean accepted = false;

    public ItemFormDialog(Frame owner) {
        super(owner, "Add Item", true);
        buildUI();
        setSize(500, 480);
        setLocationRelativeTo(owner);
    }

    private void buildUI() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        addRow(form, gc, r++, "Name*", nameField);
        addRow(form, gc, r++, "Description", descField);
        addRow(form, gc, r++, "Category", categoryField);
        addRow(form, gc, r++, "Status", statusCombo);
        addRow(form, gc, r++, "Location", locationField);
        addRow(form, gc, r++, "Date", dateField);
        addRow(form, gc, r++, "Reporter", reporterField);
        addRow(form, gc, r++, "Contact", contactField);

        JButton chooseImage = new JButton("Choose Image...");
        chooseImage.addActionListener(e -> onChooseImage());
        JPanel imgPanel = new JPanel(new BorderLayout(6, 6));
        imgPanel.add(chooseImage, BorderLayout.WEST);
        imgPanel.add(imageLabel, BorderLayout.CENTER);
        addRow(form, gc, r++, "Image", imgPanel);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton save = new JButton("Save");
        JButton cancel = new JButton("Cancel");
        buttons.add(save);
        buttons.add(cancel);

        save.addActionListener(e -> onSave());
        cancel.addActionListener(e -> onCancel());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gc, int row, String label, Component field) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.gridwidth = 1;
        panel.add(new JLabel(label), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1; gc.gridwidth = 1;
        panel.add(field, gc);
    }

    private void onChooseImage() {
        JFileChooser chooser = new JFileChooser();
        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            selectedImage = chooser.getSelectedFile().toPath();
            imageLabel.setText(selectedImage.getFileName().toString());
        }
    }

    private void onSave() {
        if (nameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name is required", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        accepted = true;
        setVisible(false);
    }

    private void onCancel() {
        accepted = false;
        setVisible(false);
    }

    public boolean isAccepted() { return accepted; }

    public Item getItem() {
        Item it = new Item();
        it.setName(nameField.getText().trim());
        it.setDescription(descField.getText().trim());
        it.setCategory(categoryField.getText().trim());
        it.setStatus((String) statusCombo.getSelectedItem());
        it.setLocation(locationField.getText().trim());
        it.setDate(dateField.getText().trim());
        it.setReporterName(reporterField.getText().trim());
        it.setContact(contactField.getText().trim());
        return it;
    }

    public Path getSelectedImage() { return selectedImage; }
}
