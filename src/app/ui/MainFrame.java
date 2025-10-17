package app.ui;

import app.model.Item;
import app.service.LostFoundService;
import app.model.User;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    private final LostFoundService service = new LostFoundService();

    private final JTextField searchField = new JTextField();
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"ALL", "LOST", "FOUND", "CLAIMED"});
    private final JButton searchBtn = new JButton("Search");
    private final JButton addBtn = new JButton("Add Item");
    private final JButton markBtn = new JButton("Mark Claimed");
    private final JButton refreshBtn = new JButton("Refresh");

    private final ItemTableModel tableModel = new ItemTableModel();
    private final JTable table = new JTable(tableModel);

    private User currentUser;
    private final JLabel statusLabel = new JLabel();

    // Preview panel components
    private final JPanel previewPanel = new JPanel(new BorderLayout());
    private final JLabel previewImage = new JLabel("No image", SwingConstants.CENTER);
    private final JTextArea previewText = new JTextArea();

    public MainFrame() {
        super("Lost & Found (Offline)");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 560);
        setLocationRelativeTo(null);

        setJMenuBar(createMenuBar());
        buildUI();
        wireEvents();
        reload();
        updateStatusBar();
    }

    public MainFrame(User user) {
        this();
        this.currentUser = user;
        updateStatusBar();
    }

    private void buildUI() {
        JPanel top = new JPanel(new BorderLayout(8, 8));
        JPanel left = new JPanel(new GridLayout(1, 4, 8, 8));
        left.add(new JLabel("Search:"));
        left.add(searchField);
        left.add(new JLabel("Status:"));
        left.add(statusCombo);
        top.add(left, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(searchBtn);
        top.add(right, BorderLayout.EAST);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        getContentPane().setLayout(new BorderLayout(8, 8));

        // Toolbar with primary actions
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.add(addBtn);
        tb.add(markBtn);
        tb.add(refreshBtn);

        JPanel north = new JPanel(new BorderLayout());
        north.add(tb, BorderLayout.NORTH);
        north.add(top, BorderLayout.SOUTH);
        getContentPane().add(north, BorderLayout.NORTH);

        // Preview panel
        previewText.setEditable(false);
        previewText.setLineWrap(true);
        previewText.setWrapStyleWord(true);
        previewPanel.setBorder(BorderFactory.createTitledBorder("Details"));
        previewImage.setHorizontalAlignment(SwingConstants.CENTER);
        previewPanel.add(previewImage, BorderLayout.CENTER);
        previewPanel.add(new JScrollPane(previewText), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), previewPanel);
        split.setResizeWeight(0.7);
        getContentPane().add(split, BorderLayout.CENTER);

        // Status bar
        JPanel status = new JPanel(new BorderLayout());
        status.add(statusLabel, BorderLayout.WEST);
        getContentPane().add(status, BorderLayout.SOUTH);
    }

    private void wireEvents() {
        searchBtn.addActionListener(e -> search());
        refreshBtn.addActionListener(e -> reload());
        addBtn.addActionListener(e -> addItem());
        markBtn.addActionListener(e -> markClaimed());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updatePreviewSelected();
        });
    }

    private void reload() {
        List<Item> items = service.listAll();
        tableModel.setItems(items);
    }

    private void search() {
        String q = searchField.getText();
        String st = (String) statusCombo.getSelectedItem();
        List<Item> items = service.search(q, st);
        tableModel.setItems(items);
    }

    private void addItem() {
        updateUserActivity();
        ItemFormDialog dlg = new ItemFormDialog(this);
        dlg.setVisible(true);
        if (dlg.isAccepted()) {
            try {
                Item it = dlg.getItem();
                String creator = (currentUser != null ? currentUser.getUsername() : null);
                service.addItem(it, dlg.getSelectedImage(), creator);
                reload();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Failed to add item: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void markClaimed() {
        updateUserActivity();
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an item to mark as claimed.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        Item it = tableModel.getItemAt(modelRow);
        int res = JOptionPane.showConfirmDialog(this,
                "Mark item '" + it.getName() + "' as CLAIMED?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            try {
                service.markClaimed(it.getId());
                reload();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Failed to update: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void updateStatusBar() {
        String who = (currentUser != null && currentUser.getUsername() != null) ? currentUser.getUsername() : "Guest";
        statusLabel.setText("Logged in as: " + who);
    }

    private void updatePreviewSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { updatePreview(null); return; }
        int modelRow = table.convertRowIndexToModel(row);
        Item it = tableModel.getItemAt(modelRow);
        updatePreview(it);
    }

    private void updatePreview(Item it) {
        if (it == null) {
            previewImage.setIcon(null);
            previewImage.setText("No image");
            previewText.setText("Select an item to see details.");
            return;
        }
        // Text
        StringBuilder sb = new StringBuilder();
        sb.append("Name: ").append(nvl(it.getName())).append('\n');
        sb.append("Status: ").append(nvl(it.getStatus())).append('\n');
        sb.append("Category: ").append(nvl(it.getCategory())).append('\n');
        sb.append("Location: ").append(nvl(it.getLocation())).append('\n');
        sb.append("Date: ").append(nvl(it.getDate())).append('\n');
        sb.append("Reporter: ").append(nvl(it.getReporterName())).append('\n');
        sb.append("Contact: ").append(nvl(it.getContact())).append('\n');
        sb.append("Created By: ").append(nvl(it.getCreatedBy())).append('\n');
        previewText.setText(sb.toString());

        // Image
        previewImage.setText("");
        javax.swing.ImageIcon icon = null;
        try {
            if (it.getImagePath() != null && !it.getImagePath().isBlank()) {
                java.nio.file.Path p = app.storage.FileStorage.resolveRelative(it.getImagePath());
                if (p != null && java.nio.file.Files.exists(p)) {
                    icon = new ImageIcon(p.toString());
                    Image scaled = icon.getImage().getScaledInstance(320, 240, Image.SCALE_SMOOTH);
                    icon = new ImageIcon(scaled);
                }
            }
        } catch (Exception ignore) {}
        previewImage.setIcon(icon);
        if (icon == null) previewImage.setText("No image");
    }

    private String nvl(String s) { return (s == null || s.isBlank()) ? "-" : s; }
    
    private void updateUserActivity() {
        if (currentUser != null) {
            app.service.UserSessionService.updateActivity(currentUser.getUsername());
        }
    }

    private JMenuBar createMenuBar() {
        JMenuBar mb = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem logout = new JMenuItem("Logout");
        JMenuItem exit = new JMenuItem("Exit");
        logout.addActionListener(e -> doLogout());
        exit.addActionListener(e -> dispose());
        file.add(logout);
        file.addSeparator();
        file.add(exit);
        mb.add(file);
        return mb;
    }

    private void doLogout() {
        if (currentUser != null) {
            app.service.UserSessionService.recordLogout(currentUser.getUsername());
        }
        dispose();
        SwingUtilities.invokeLater(() -> {
            LoginDialog dlg = new LoginDialog(null);
            dlg.setVisible(true);
            app.model.User u = dlg.getLoggedInUser();
            if (u != null) {
                if (u.isAdmin()) {
                    new app.ui.AdminFrame(u).setVisible(true);
                } else {
                    new MainFrame(u).setVisible(true);
                }
            }
        });
    }

    private static class ItemTableModel extends AbstractTableModel {
        private final String[] cols = {"ID", "Name", "Status", "Category", "Location", "Date", "Reporter", "Contact"};
        private List<Item> items = new ArrayList<>();

        public void setItems(List<Item> items) {
            this.items = new ArrayList<>(items);
            fireTableDataChanged();
        }

        public Item getItemAt(int row) { return items.get(row); }

        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override public Object getValueAt(int rowIndex, int columnIndex) {
            Item it = items.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> it.getId();
                case 1 -> it.getName();
                case 2 -> it.getStatus();
                case 3 -> it.getCategory();
                case 4 -> it.getLocation();
                case 5 -> it.getDate();
                case 6 -> it.getReporterName();
                case 7 -> it.getContact();
                default -> "";
            };
        }

        @Override public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Integer.class;
                default -> String.class;
            };
        }
    }
}
