package app.ui;

import app.model.Item;
import app.model.User;
import app.service.AdminService;
import app.service.AdminService.SystemStats;
import app.service.AdminService.ActivityLogEntry;
import app.service.LostFoundService;
import app.service.UserSessionService;
import app.service.UserSessionService.UserSession;
import app.service.UserSessionService.SessionLogEntry;
import app.service.UserSessionService.LoginStats;
import app.service.ReportsService;
import app.service.ReportsService.SystemReport;
import app.service.ReportsService.TrendAnalysis;
import app.service.NotificationService;
import app.service.NotificationService.Notification;
import app.service.NotificationService.SystemAlert;
import app.service.BackupService;
import app.service.BackupService.BackupResult;
import app.service.BackupService.RestoreResult;
import app.service.BackupService.BackupInfo;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminFrame extends JFrame {
    private final AdminService adminService = new AdminService();
    private final LostFoundService lostFoundService = new LostFoundService();
    private final ReportsService reportsService = new ReportsService();
    private final NotificationService notificationService = new NotificationService();
    private final BackupService backupService = new BackupService();
    private final User currentUser;
    
    // UI Components
    private JTabbedPane tabbedPane;
    
    // Dashboard components
    private JLabel totalUsersLabel, totalItemsLabel, lostItemsLabel, foundItemsLabel, claimedItemsLabel;
    private JLabel adminUsersLabel, recentItemsLabel;
    
    // User management components
    private UserTableModel userTableModel;
    private JTable userTable;
    private JButton deleteUserBtn, toggleRoleBtn, refreshUsersBtn;
    
    // Item management components  
    private ItemTableModel itemTableModel;
    private JTable itemTable;
    private JButton deleteItemsBtn, bulkUpdateStatusBtn, refreshItemsBtn;
    private JComboBox<String> bulkStatusCombo;
    
    // Activity log components
    private ActivityTableModel activityTableModel;
    private JTable activityTable;
    private JButton refreshActivityBtn;
    
    // User session monitoring components
    private ActiveSessionTableModel activeSessionTableModel;
    private JTable activeSessionTable;
    private LoginHistoryTableModel loginHistoryTableModel;
    private JTable loginHistoryTable;
    private JButton refreshSessionsBtn, forceLogoutBtn;
    private JLabel activeUsersLabel, todayLoginsLabel, uniqueUsersLabel, totalLoginsLabel;
    
    // System management components
    private JSpinner cleanupDaysSpinner;
    private JButton cleanupBtn;
    
    // Reports components
    private JTextArea reportTextArea;
    private JButton generateReportBtn, exportUsersBtn, exportItemsBtn, exportActivityBtn;
    private JComboBox<String> trendPeriodCombo;
    
    // Notifications components
    private NotificationTableModel notificationTableModel;
    private JTable notificationTable;
    private JButton refreshNotificationsBtn, markAllReadBtn, clearNotificationsBtn;
    private JLabel unreadCountLabel;
    private JTextArea alertsTextArea;
    
    // Backup components
    private BackupTableModel backupTableModel;
    private JTable backupTable;
    private JTextField backupNameField;
    private JButton createBackupBtn, restoreBackupBtn, deleteBackupBtn, verifyBackupBtn;
    private JLabel backupStatusLabel;
    
    public AdminFrame(User user) {
        super("Lost & Found - Administration Panel");
        this.currentUser = user;
        
        if (!user.isAdmin()) {
            throw new IllegalArgumentException("User must be admin to access admin panel");
        }
        
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        initializeComponents();
        buildUI();
        wireEvents();
        loadData();
    }
    
    private void initializeComponents() {
        tabbedPane = new JTabbedPane();
        
        // Dashboard labels
        totalUsersLabel = new JLabel("0");
        adminUsersLabel = new JLabel("0");
        totalItemsLabel = new JLabel("0");
        lostItemsLabel = new JLabel("0");
        foundItemsLabel = new JLabel("0");
        claimedItemsLabel = new JLabel("0");
        recentItemsLabel = new JLabel("0");
        
        // User management
        userTableModel = new UserTableModel();
        userTable = new JTable(userTableModel);
        userTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        deleteUserBtn = new JButton("Delete Selected Users");
        toggleRoleBtn = new JButton("Toggle Admin Role");
        refreshUsersBtn = new JButton("Refresh");
        
        // Item management
        itemTableModel = new ItemTableModel();
        itemTable = new JTable(itemTableModel);
        itemTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        deleteItemsBtn = new JButton("Delete Selected Items");
        bulkUpdateStatusBtn = new JButton("Update Status");
        refreshItemsBtn = new JButton("Refresh");
        bulkStatusCombo = new JComboBox<>(new String[]{"LOST", "FOUND", "CLAIMED"});
        
        // Activity log
        activityTableModel = new ActivityTableModel();
        activityTable = new JTable(activityTableModel);
        refreshActivityBtn = new JButton("Refresh");
        
        // User session monitoring
        activeSessionTableModel = new ActiveSessionTableModel();
        activeSessionTable = new JTable(activeSessionTableModel);
        loginHistoryTableModel = new LoginHistoryTableModel();
        loginHistoryTable = new JTable(loginHistoryTableModel);
        refreshSessionsBtn = new JButton("Refresh Sessions");
        forceLogoutBtn = new JButton("Force Logout");
        
        // Session stats labels
        activeUsersLabel = new JLabel("0");
        todayLoginsLabel = new JLabel("0");
        uniqueUsersLabel = new JLabel("0");
        totalLoginsLabel = new JLabel("0");
        
        // System management
        cleanupDaysSpinner = new JSpinner(new SpinnerNumberModel(30, 1, 365, 1));
        cleanupBtn = new JButton("Cleanup Old Items");
        
        // Reports
        reportTextArea = new JTextArea(20, 50);
        reportTextArea.setEditable(false);
        reportTextArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        generateReportBtn = new JButton("Generate System Report");
        exportUsersBtn = new JButton("Export Users");
        exportItemsBtn = new JButton("Export Items");
        exportActivityBtn = new JButton("Export Activity Log");
        trendPeriodCombo = new JComboBox<>(new String[]{"7 days", "30 days", "90 days"});
        
        // Notifications
        notificationTableModel = new NotificationTableModel();
        notificationTable = new JTable(notificationTableModel);
        refreshNotificationsBtn = new JButton("Refresh");
        markAllReadBtn = new JButton("Mark All Read");
        clearNotificationsBtn = new JButton("Clear All");
        unreadCountLabel = new JLabel("0 unread");
        alertsTextArea = new JTextArea(10, 50);
        alertsTextArea.setEditable(false);
        
        // Backup
        backupTableModel = new BackupTableModel();
        backupTable = new JTable(backupTableModel);
        backupNameField = new JTextField(20);
        createBackupBtn = new JButton("Create Backup");
        restoreBackupBtn = new JButton("Restore from Backup");
        deleteBackupBtn = new JButton("Delete Backup");
        verifyBackupBtn = new JButton("Verify Backup");
        backupStatusLabel = new JLabel(" ");
    }
    
    private void buildUI() {
        setLayout(new BorderLayout());
        
        // Create tabs
        tabbedPane.addTab("Dashboard", createDashboardPanel());
        tabbedPane.addTab("User Management", createUserManagementPanel());
        tabbedPane.addTab("Item Management", createItemManagementPanel());
        tabbedPane.addTab("User Sessions", createUserSessionPanel());
        tabbedPane.addTab("Activity Log", createActivityLogPanel());
        tabbedPane.addTab("Reports", createReportsPanel());
        tabbedPane.addTab("Notifications", createNotificationsPanel());
        tabbedPane.addTab("Backup/Restore", createBackupPanel());
        tabbedPane.addTab("System", createSystemPanel());
        
        add(tabbedPane, BorderLayout.CENTER);
        
        // Status bar
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.add(new JLabel("Logged in as admin: " + currentUser.getUsername()), BorderLayout.WEST);
        add(statusPanel, BorderLayout.SOUTH);
    }
    
    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Stats grid
        JPanel statsPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        
        statsPanel.add(createStatCard("Total Users", totalUsersLabel, Color.BLUE));
        statsPanel.add(createStatCard("Active Users", activeUsersLabel, Color.GREEN));
        statsPanel.add(createStatCard("Total Items", totalItemsLabel, Color.MAGENTA));
        statsPanel.add(createStatCard("Today's Logins", todayLoginsLabel, Color.ORANGE));
        
        statsPanel.add(createStatCard("Lost Items", lostItemsLabel, new Color(220, 20, 60)));
        statsPanel.add(createStatCard("Found Items", foundItemsLabel, new Color(34, 139, 34)));
        statsPanel.add(createStatCard("Claimed Items", claimedItemsLabel, new Color(128, 128, 128)));
        statsPanel.add(createStatCard("Unique Users Today", uniqueUsersLabel, new Color(75, 0, 130)));
        
        panel.add(statsPanel, BorderLayout.CENTER);
        
        JButton refreshDashboardBtn = new JButton("Refresh Dashboard");
        refreshDashboardBtn.addActionListener(e -> loadDashboardStats());
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(refreshDashboardBtn);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createStatCard(String title, JLabel valueLabel, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 2),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12f));
        
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 24f));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        valueLabel.setForeground(color);
        
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        
        return card;
    }
    
    private JPanel createUserManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Table
        JScrollPane scrollPane = new JScrollPane(userTable);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonPanel.add(deleteUserBtn);
        buttonPanel.add(toggleRoleBtn);
        buttonPanel.add(refreshUsersBtn);
        
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createItemManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Table
        JScrollPane scrollPane = new JScrollPane(itemTable);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Buttons and controls
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.add(deleteItemsBtn);
        controlPanel.add(new JLabel("Status:"));
        controlPanel.add(bulkStatusCombo);
        controlPanel.add(bulkUpdateStatusBtn);
        controlPanel.add(refreshItemsBtn);
        
        panel.add(controlPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createActivityLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Table
        JScrollPane scrollPane = new JScrollPane(activityTable);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Refresh button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonPanel.add(refreshActivityBtn);
        
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createSystemPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel systemOpsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        
        // Cleanup section
        gbc.gridx = 0; gbc.gridy = 0;
        systemOpsPanel.add(new JLabel("Cleanup claimed items older than:"), gbc);
        
        gbc.gridx = 1;
        systemOpsPanel.add(cleanupDaysSpinner, gbc);
        
        gbc.gridx = 2;
        systemOpsPanel.add(new JLabel("days"), gbc);
        
        gbc.gridx = 3;
        systemOpsPanel.add(cleanupBtn, gbc);
        
        // User management section
        gbc.gridx = 0; gbc.gridy = 1;
        JButton switchToUserModeBtn = new JButton("Switch to User Mode");
        switchToUserModeBtn.addActionListener(e -> switchToUserMode());
        systemOpsPanel.add(switchToUserModeBtn, gbc);
        
        gbc.gridx = 1; gbc.gridy = 1;
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> logout());
        systemOpsPanel.add(logoutBtn, gbc);
        
        panel.add(systemOpsPanel, BorderLayout.NORTH);
        
        return panel;
    }
    
    private JPanel createUserSessionPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Create tabbed pane for sessions
        JTabbedPane sessionTabs = new JTabbedPane();
        
        // Active Sessions Tab
        JPanel activePanel = new JPanel(new BorderLayout());
        activePanel.add(new JScrollPane(activeSessionTable), BorderLayout.CENTER);
        
        JPanel activeButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        activeButtonPanel.add(refreshSessionsBtn);
        activeButtonPanel.add(forceLogoutBtn);
        activePanel.add(activeButtonPanel, BorderLayout.SOUTH);
        
        sessionTabs.addTab("Active Sessions", activePanel);
        
        // Login History Tab
        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.add(new JScrollPane(loginHistoryTable), BorderLayout.CENTER);
        
        JPanel historyButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshHistoryBtn = new JButton("Refresh History");
        refreshHistoryBtn.addActionListener(e -> loadLoginHistory());
        historyButtonPanel.add(refreshHistoryBtn);
        historyPanel.add(historyButtonPanel, BorderLayout.SOUTH);
        
        sessionTabs.addTab("Login History", historyPanel);
        
        // Session Statistics Panel
        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 10, 10));
        statsPanel.setBorder(BorderFactory.createTitledBorder("Session Statistics"));
        
        JPanel activeUsersCard = createSessionStatCard("Active Users", activeUsersLabel, Color.GREEN);
        JPanel todayLoginsCard = createSessionStatCard("Today's Logins", todayLoginsLabel, Color.BLUE);
        JPanel uniqueUsersCard = createSessionStatCard("Unique Users Today", uniqueUsersLabel, Color.ORANGE);
        JPanel totalLoginsCard = createSessionStatCard("Total Login Events", totalLoginsLabel, Color.MAGENTA);
        
        statsPanel.add(activeUsersCard);
        statsPanel.add(todayLoginsCard);
        statsPanel.add(uniqueUsersCard);
        statsPanel.add(totalLoginsCard);
        
        panel.add(statsPanel, BorderLayout.NORTH);
        panel.add(sessionTabs, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createSessionStatCard(String title, JLabel valueLabel, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 1),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 10f));
        
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 16f));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        valueLabel.setForeground(color);
        
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        
        return card;
    }
    
    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Control panel
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.add(generateReportBtn);
        controlPanel.add(new JLabel("Trend Period:"));
        controlPanel.add(trendPeriodCombo);
        controlPanel.add(Box.createHorizontalStrut(20));
        controlPanel.add(exportUsersBtn);
        controlPanel.add(exportItemsBtn);
        controlPanel.add(exportActivityBtn);
        
        // Report display area
        JScrollPane scrollPane = new JScrollPane(reportTextArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("System Report"));
        
        panel.add(controlPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createNotificationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Status panel
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.add(new JLabel("Unread notifications:"));
        statusPanel.add(unreadCountLabel);
        statusPanel.add(Box.createHorizontalStrut(20));
        statusPanel.add(refreshNotificationsBtn);
        statusPanel.add(markAllReadBtn);
        statusPanel.add(clearNotificationsBtn);
        
        // Create tabbed pane for notifications
        JTabbedPane notificationTabs = new JTabbedPane();
        
        // Notifications table
        JScrollPane notificationScroll = new JScrollPane(notificationTable);
        notificationTabs.addTab("Notifications", notificationScroll);
        
        // System alerts
        JScrollPane alertsScroll = new JScrollPane(alertsTextArea);
        alertsScroll.setBorder(BorderFactory.createTitledBorder("System Alerts"));
        notificationTabs.addTab("System Health", alertsScroll);
        
        panel.add(statusPanel, BorderLayout.NORTH);
        panel.add(notificationTabs, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBackupPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Control panel
        JPanel controlPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        
        gbc.gridx = 0; gbc.gridy = 0;
        controlPanel.add(new JLabel("Backup Name:"), gbc);
        
        gbc.gridx = 1;
        controlPanel.add(backupNameField, gbc);
        
        gbc.gridx = 2;
        controlPanel.add(createBackupBtn, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1;
        controlPanel.add(restoreBackupBtn, gbc);
        
        gbc.gridx = 1;
        controlPanel.add(deleteBackupBtn, gbc);
        
        gbc.gridx = 2;
        controlPanel.add(verifyBackupBtn, gbc);
        
        // Status label
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3;
        controlPanel.add(backupStatusLabel, gbc);
        
        // Backup list
        JScrollPane scrollPane = new JScrollPane(backupTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Available Backups"));
        
        panel.add(controlPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void wireEvents() {
        // User management events
        deleteUserBtn.addActionListener(this::deleteSelectedUsers);
        toggleRoleBtn.addActionListener(this::toggleUserRole);
        refreshUsersBtn.addActionListener(e -> loadUsers());
        
        // Item management events
        deleteItemsBtn.addActionListener(this::deleteSelectedItems);
        bulkUpdateStatusBtn.addActionListener(this::bulkUpdateStatus);
        refreshItemsBtn.addActionListener(e -> loadItems());
        
        // Activity log events
        refreshActivityBtn.addActionListener(e -> loadActivity());
        
        // Session monitoring events
        refreshSessionsBtn.addActionListener(e -> loadSessions());
        forceLogoutBtn.addActionListener(this::forceLogoutUser);
        
        // System events
        cleanupBtn.addActionListener(this::cleanupOldItems);
        
        // Reports events
        generateReportBtn.addActionListener(e -> generateSystemReport());
        exportUsersBtn.addActionListener(e -> exportUsers());
        exportItemsBtn.addActionListener(e -> exportItems());
        exportActivityBtn.addActionListener(e -> exportActivity());
        
        // Notification events
        refreshNotificationsBtn.addActionListener(e -> loadNotifications());
        markAllReadBtn.addActionListener(e -> markAllNotificationsRead());
        clearNotificationsBtn.addActionListener(e -> clearAllNotifications());
        
        // Backup events
        createBackupBtn.addActionListener(e -> createBackup());
        restoreBackupBtn.addActionListener(e -> restoreFromBackup());
        deleteBackupBtn.addActionListener(e -> deleteSelectedBackup());
        verifyBackupBtn.addActionListener(e -> verifySelectedBackup());
    }
    
    private void loadData() {
        loadDashboardStats();
        loadUsers();
        loadItems();
        loadActivity();
        loadSessions();
        loadLoginHistory();
        loadNotifications();
        loadBackups();
        loadSystemAlerts();
    }
    
    private void loadDashboardStats() {
        SystemStats stats = adminService.getSystemStats();
        LoginStats loginStats = UserSessionService.getLoginStats();
        
        totalUsersLabel.setText(String.valueOf(stats.totalUsers));
        activeUsersLabel.setText(String.valueOf(loginStats.currentActiveUsers));
        totalItemsLabel.setText(String.valueOf(stats.totalItems));
        todayLoginsLabel.setText(String.valueOf(loginStats.todayLogins));
        
        lostItemsLabel.setText(String.valueOf(stats.lostItems));
        foundItemsLabel.setText(String.valueOf(stats.foundItems));
        claimedItemsLabel.setText(String.valueOf(stats.claimedItems));
        uniqueUsersLabel.setText(String.valueOf(loginStats.uniqueUsersToday));
        
        totalLoginsLabel.setText(String.valueOf(loginStats.totalLogins));
    }
    
    private void loadUsers() {
        List<User> users = adminService.getAllUsers();
        userTableModel.setUsers(users);
    }
    
    private void loadItems() {
        List<Item> items = lostFoundService.listAll();
        itemTableModel.setItems(items);
    }
    
    private void loadActivity() {
        List<ActivityLogEntry> activities = adminService.getRecentActivity(50);
        activityTableModel.setActivities(activities);
    }
    
    private void loadSessions() {
        List<UserSession> activeSessions = UserSessionService.getActiveSessions();
        activeSessionTableModel.setActiveSessions(activeSessions);
        
        // Update session stats labels
        LoginStats stats = UserSessionService.getLoginStats();
        activeUsersLabel.setText(String.valueOf(stats.currentActiveUsers));
        todayLoginsLabel.setText(String.valueOf(stats.todayLogins));
        uniqueUsersLabel.setText(String.valueOf(stats.uniqueUsersToday));
        totalLoginsLabel.setText(String.valueOf(stats.totalLogins));
    }
    
    private void loadLoginHistory() {
        List<SessionLogEntry> history = UserSessionService.getRecentLoginHistory(100);
        loginHistoryTableModel.setLoginHistory(history);
    }
    
    private void deleteSelectedUsers(ActionEvent e) {
        int[] selectedRows = userTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select users to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete " + selectedRows.length + " user(s)?", 
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            int deleted = 0;
            for (int row : selectedRows) {
                User user = userTableModel.getUserAt(row);
                try {
                    if (adminService.deleteUser(user.getUsername())) {
                        deleted++;
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Failed to delete user " + user.getUsername() + ": " + ex.getMessage(), 
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
            
            JOptionPane.showMessageDialog(this, "Deleted " + deleted + " user(s).", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadUsers();
            loadDashboardStats();
        }
    }
    
    private void toggleUserRole(ActionEvent e) {
        int selectedRow = userTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a user to toggle role.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        User user = userTableModel.getUserAt(selectedRow);
        String newRole = user.isAdmin() ? "user" : "admin";
        
        try {
            adminService.updateUserRole(user.getUsername(), newRole);
            JOptionPane.showMessageDialog(this, "User role updated to: " + newRole, "Success", JOptionPane.INFORMATION_MESSAGE);
            loadUsers();
            loadDashboardStats();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to update role: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void deleteSelectedItems(ActionEvent e) {
        int[] selectedRows = itemTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select items to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete " + selectedRows.length + " item(s)?", 
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            List<Integer> itemIds = new ArrayList<>();
            for (int row : selectedRows) {
                Item item = itemTableModel.getItemAt(row);
                itemIds.add(item.getId());
            }
            
            int deleted = adminService.deleteItems(itemIds);
            JOptionPane.showMessageDialog(this, "Deleted " + deleted + " item(s).", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadItems();
            loadDashboardStats();
        }
    }
    
    private void bulkUpdateStatus(ActionEvent e) {
        int[] selectedRows = itemTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select items to update.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String newStatus = (String) bulkStatusCombo.getSelectedItem();
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Update " + selectedRows.length + " item(s) to status: " + newStatus + "?", 
            "Confirm Update", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            List<Integer> itemIds = new ArrayList<>();
            for (int row : selectedRows) {
                Item item = itemTableModel.getItemAt(row);
                itemIds.add(item.getId());
            }
            
            int updated = adminService.updateItemsStatus(itemIds, newStatus);
            JOptionPane.showMessageDialog(this, "Updated " + updated + " item(s).", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadItems();
            loadDashboardStats();
        }
    }
    
    private void cleanupOldItems(ActionEvent e) {
        int days = (Integer) cleanupDaysSpinner.getValue();
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Delete all CLAIMED items older than " + days + " days?", 
            "Confirm Cleanup", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            int deleted = adminService.cleanupOldItems(days);
            JOptionPane.showMessageDialog(this, "Deleted " + deleted + " old item(s).", "Cleanup Complete", JOptionPane.INFORMATION_MESSAGE);
            loadItems();
            loadDashboardStats();
        }
    }
    
    private void switchToUserMode() {
        dispose();
        SwingUtilities.invokeLater(() -> {
            new MainFrame(currentUser).setVisible(true);
        });
    }
    
    private void forceLogoutUser(ActionEvent e) {
        int selectedRow = activeSessionTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a user session to logout.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        UserSession session = activeSessionTableModel.getSessionAt(selectedRow);
        String username = session.username;
        
        if (username.equals(currentUser.getUsername())) {
            JOptionPane.showMessageDialog(this, "Cannot force logout yourself!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Force logout user '" + username + "'?", 
            "Confirm Force Logout", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            UserSessionService.recordLogout(username);
            JOptionPane.showMessageDialog(this, "User '" + username + "' has been logged out.", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadSessions();
            loadDashboardStats();
        }
    }
    
    private void logout() {
        UserSessionService.recordLogout(currentUser.getUsername());
        dispose();
        SwingUtilities.invokeLater(() -> {
            LoginDialog dlg = new LoginDialog(null);
            dlg.setVisible(true);
            User u = dlg.getLoggedInUser();
            if (u != null) {
                if (u.isAdmin()) {
                    new AdminFrame(u).setVisible(true);
                } else {
                    new MainFrame(u).setVisible(true);
                }
            }
        });
    }
    
    // New functionality methods
    private void generateSystemReport() {
        try {
            SystemReport report = reportsService.generateSystemReport();
            
            StringBuilder sb = new StringBuilder();
            sb.append("=== SYSTEM REPORT ===").append("\n\n");
            sb.append("Basic Statistics:\n");
            sb.append("  Total Users: ").append(report.totalUsers).append("\n");
            sb.append("  Total Items: ").append(report.totalItems).append("\n");
            sb.append("  Average Resolution Time: ").append(String.format("%.1f hours", report.averageResolutionTime)).append("\n");
            sb.append("  Success Rate: ").append(String.format("%.1f%%", report.successRate)).append("\n\n");
            
            sb.append("Items by Status:\n");
            report.itemsByStatus.forEach((status, count) -> 
                sb.append("  ").append(status).append(": ").append(count).append("\n"));
            
            sb.append("\nItems by Category:\n");
            report.itemsByCategory.forEach((category, count) -> 
                sb.append("  ").append(category).append(": ").append(count).append("\n"));
            
            sb.append("\nTop Users:\n");
            report.topUsers.forEach((user, count) -> 
                sb.append("  ").append(user).append(": ").append(count).append(" items\n"));
            
            // Add trend analysis
            String periodStr = (String) trendPeriodCombo.getSelectedItem();
            int days = Integer.parseInt(periodStr.split(" ")[0]);
            TrendAnalysis trend = reportsService.generateTrendAnalysis(days);
            
            sb.append("\n=== TREND ANALYSIS (").append(periodStr).append(") ===\n");
            sb.append("Items in period: ").append(trend.totalItemsInPeriod).append("\n");
            sb.append("Items per day: ").append(String.format("%.1f", trend.itemsPerDay)).append("\n");
            
            sb.append("\nStatus breakdown:\n");
            trend.statusBreakdown.forEach((status, count) -> 
                sb.append("  ").append(status).append(": ").append(count).append("\n"));
            
            reportTextArea.setText(sb.toString());
            reportTextArea.setCaretPosition(0);
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to generate report: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void exportUsers() {
        try {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new java.io.File("users_export.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                reportsService.exportUsersToCSV(chooser.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Users exported successfully!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void exportItems() {
        try {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new java.io.File("items_export.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                reportsService.exportItemsToCSV(chooser.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Items exported successfully!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void exportActivity() {
        try {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new java.io.File("activity_export.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                reportsService.exportActivityToCSV(chooser.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Activity log exported successfully!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void loadNotifications() {
        List<Notification> notifications = NotificationService.getAllNotifications();
        notificationTableModel.setNotifications(notifications);
        
        int unreadCount = NotificationService.getUnreadCount();
        unreadCountLabel.setText(unreadCount + " unread");
    }
    
    private void loadSystemAlerts() {
        List<SystemAlert> alerts = notificationService.generateSystemAlerts();
        
        StringBuilder sb = new StringBuilder();
        sb.append("=== SYSTEM HEALTH ALERTS ===\n\n");
        
        if (alerts.isEmpty()) {
            sb.append("✅ All systems operating normally.\n");
        } else {
            for (SystemAlert alert : alerts) {
                sb.append(alert.getLevelIcon()).append(" ").append(alert.level)
                  .append(": ").append(alert.title).append("\n");
                sb.append("   ").append(alert.message).append("\n");
                if (alert.actionSuggestion != null) {
                    sb.append("   💡 ").append(alert.actionSuggestion).append("\n");
                }
                sb.append("\n");
            }
        }
        
        alertsTextArea.setText(sb.toString());
        alertsTextArea.setCaretPosition(0);
    }
    
    private void markAllNotificationsRead() {
        NotificationService.markAllAsRead();
        loadNotifications();
    }
    
    private void clearAllNotifications() {
        int confirm = JOptionPane.showConfirmDialog(this, "Clear all notifications?", 
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            NotificationService.clearAll();
            loadNotifications();
        }
    }
    
    private void loadBackups() {
        BackupInfo[] backups = backupService.listBackups();
        backupTableModel.setBackups(backups);
    }
    
    private void createBackup() {
        String backupName = backupNameField.getText().trim();
        
        SwingUtilities.invokeLater(() -> {
            backupStatusLabel.setText("Creating backup...");
            BackupResult result = backupService.createBackup(backupName.isEmpty() ? null : backupName);
            
            backupStatusLabel.setText(result.message);
            
            if (result.success) {
                backupNameField.setText("");
                loadBackups();
                JOptionPane.showMessageDialog(this, "Backup created: " + result.backupPath, 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, result.message, "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
    
    private void restoreFromBackup() {
        int selectedRow = backupTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a backup to restore.", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        BackupInfo backup = backupTableModel.getBackupAt(selectedRow);
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Restore from backup: " + backup.filename + "?\n\nThis will replace all current data!", 
            "Confirm Restore", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            SwingUtilities.invokeLater(() -> {
                backupStatusLabel.setText("Restoring from backup...");
                RestoreResult result = backupService.restoreFromBackup(backup.fullPath);
                
                backupStatusLabel.setText(result.message);
                
                if (result.success) {
                    JOptionPane.showMessageDialog(this, "Restore completed!\n" + result.message, 
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadData(); // Reload all data
                } else {
                    JOptionPane.showMessageDialog(this, result.message, "Error", JOptionPane.ERROR_MESSAGE);
                }
            });
        }
    }
    
    private void deleteSelectedBackup() {
        int selectedRow = backupTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a backup to delete.", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        BackupInfo backup = backupTableModel.getBackupAt(selectedRow);
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Delete backup: " + backup.filename + "?", 
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            if (backupService.deleteBackup(backup.fullPath)) {
                loadBackups();
                backupStatusLabel.setText("Backup deleted: " + backup.filename);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete backup.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void verifySelectedBackup() {
        int selectedRow = backupTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a backup to verify.", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        BackupInfo backup = backupTableModel.getBackupAt(selectedRow);
        BackupService.VerificationResult result = backupService.verifyBackup(backup.fullPath);
        
        String icon = result.valid ? "✅" : "❌";
        String title = result.valid ? "Backup Valid" : "Backup Invalid";
        int messageType = result.valid ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE;
        
        JOptionPane.showMessageDialog(this, icon + " " + result.message, title, messageType);
        backupStatusLabel.setText(result.message);
    }
    
    // Table Models
    private static class UserTableModel extends AbstractTableModel {
        private final String[] columns = {"Username", "Full Name", "Email", "Role", "Created"};
        private List<User> users = new ArrayList<>();
        
        public void setUsers(List<User> users) {
            this.users = new ArrayList<>(users);
            fireTableDataChanged();
        }
        
        public User getUserAt(int row) {
            return users.get(row);
        }
        
        @Override
        public int getRowCount() {
            return users.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            User user = users.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> user.getUsername();
                case 1 -> nvl(user.getFullName());
                case 2 -> nvl(user.getEmail());
                case 3 -> nvl(user.getRole());
                case 4 -> formatDateTime(user.getCreatedAt());
                default -> "";
            };
        }
        
        private String nvl(String s) {
            return (s == null || s.isBlank()) ? "-" : s;
        }
        
        private String formatDateTime(String isoString) {
            if (isoString == null || isoString.isBlank()) return "-";
            try {
                Instant instant = Instant.parse(isoString);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            } catch (Exception e) {
                return isoString;
            }
        }
    }
    
    private static class ItemTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Name", "Status", "Category", "Location", "Created By", "Created"};
        private List<Item> items = new ArrayList<>();
        
        public void setItems(List<Item> items) {
            this.items = new ArrayList<>(items);
            fireTableDataChanged();
        }
        
        public Item getItemAt(int row) {
            return items.get(row);
        }
        
        @Override
        public int getRowCount() {
            return items.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Item item = items.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> item.getId();
                case 1 -> nvl(item.getName());
                case 2 -> nvl(item.getStatus());
                case 3 -> nvl(item.getCategory());
                case 4 -> nvl(item.getLocation());
                case 5 -> nvl(item.getCreatedBy());
                case 6 -> formatDateTime(item.getCreatedAt());
                default -> "";
            };
        }
        
        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Integer.class;
                default -> String.class;
            };
        }
        
        private String nvl(String s) {
            return (s == null || s.isBlank()) ? "-" : s;
        }
        
        private String formatDateTime(String isoString) {
            if (isoString == null || isoString.isBlank()) return "-";
            try {
                Instant instant = Instant.parse(isoString);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            } catch (Exception e) {
                return isoString;
            }
        }
    }
    
    private static class ActivityTableModel extends AbstractTableModel {
        private final String[] columns = {"Timestamp", "Action", "User", "Details"};
        private List<ActivityLogEntry> activities = new ArrayList<>();
        
        public void setActivities(List<ActivityLogEntry> activities) {
            this.activities = new ArrayList<>(activities);
            fireTableDataChanged();
        }
        
        @Override
        public int getRowCount() {
            return activities.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ActivityLogEntry entry = activities.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> formatDateTime(entry.timestamp);
                case 1 -> nvl(entry.action);
                case 2 -> nvl(entry.user);
                case 3 -> nvl(entry.details);
                default -> "";
            };
        }
        
        private String nvl(String s) {
            return (s == null || s.isBlank()) ? "-" : s;
        }
        
        private String formatDateTime(String isoString) {
            if (isoString == null || isoString.isBlank()) return "-";
            try {
                Instant instant = Instant.parse(isoString);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            } catch (Exception e) {
                return isoString;
            }
        }
    }
    
    // Session Table Models
    private static class ActiveSessionTableModel extends AbstractTableModel {
        private final String[] columns = {"Username", "Login Time", "Last Activity", "Duration", "Status"};
        private List<UserSession> sessions = new ArrayList<>();
        
        public void setActiveSessions(List<UserSession> sessions) {
            this.sessions = new ArrayList<>(sessions);
            fireTableDataChanged();
        }
        
        public UserSession getSessionAt(int row) {
            return sessions.get(row);
        }
        
        @Override
        public int getRowCount() {
            return sessions.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            UserSession session = sessions.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> session.username;
                case 1 -> session.getFormattedLoginTime();
                case 2 -> session.getFormattedLastActivity();
                case 3 -> session.getDuration();
                case 4 -> session.isActive ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
    
    private static class LoginHistoryTableModel extends AbstractTableModel {
        private final String[] columns = {"Timestamp", "Username", "Action", "Details"};
        private List<SessionLogEntry> history = new ArrayList<>();
        
        public void setLoginHistory(List<SessionLogEntry> history) {
            this.history = new ArrayList<>(history);
            fireTableDataChanged();
        }
        
        @Override
        public int getRowCount() {
            return history.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SessionLogEntry entry = history.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> entry.getFormattedTimestamp();
                case 1 -> nvl(entry.username);
                case 2 -> nvl(entry.action);
                case 3 -> nvl(entry.details);
                default -> "";
            };
        }
        
        private String nvl(String s) {
            return (s == null || s.isBlank()) ? "-" : s;
        }
    }
    
    // Notification Table Model
    private static class NotificationTableModel extends AbstractTableModel {
        private final String[] columns = {"Type", "Title", "Message", "User", "Time", "Read"};
        private List<Notification> notifications = new ArrayList<>();
        
        public void setNotifications(List<Notification> notifications) {
            this.notifications = new ArrayList<>(notifications);
            Collections.reverse(this.notifications); // Show newest first
            fireTableDataChanged();
        }
        
        @Override
        public int getRowCount() {
            return notifications.size();
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Notification notification = notifications.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> notification.getTypeIcon() + " " + notification.type;
                case 1 -> nvl(notification.title);
                case 2 -> truncate(nvl(notification.message), 50);
                case 3 -> nvl(notification.user);
                case 4 -> notification.getFormattedTimestamp();
                case 5 -> notification.read ? "✓" : "●";
                default -> "";
            };
        }
        
        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return String.class;
        }
        
        private String nvl(String s) {
            return (s == null || s.isBlank()) ? "-" : s;
        }
        
        private String truncate(String s, int maxLength) {
            if (s.length() <= maxLength) return s;
            return s.substring(0, maxLength) + "...";
        }
    }
    
    // Backup Table Model
    private static class BackupTableModel extends AbstractTableModel {
        private final String[] columns = {"Filename", "Size", "Created"};
        private BackupInfo[] backups = new BackupInfo[0];
        
        public void setBackups(BackupInfo[] backups) {
            this.backups = backups;
            fireTableDataChanged();
        }
        
        public BackupInfo getBackupAt(int row) {
            return backups[row];
        }
        
        @Override
        public int getRowCount() {
            return backups.length;
        }
        
        @Override
        public int getColumnCount() {
            return columns.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columns[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            BackupInfo backup = backups[rowIndex];
            return switch (columnIndex) {
                case 0 -> backup.filename;
                case 1 -> backup.getFormattedSize();
                case 2 -> backup.createdTime;
                default -> "";
            };
        }
    }
}
