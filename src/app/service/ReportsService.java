package app.service;

import app.model.Item;
import app.model.User;
import app.persistence.ItemRepository;
import app.persistence.UserRepository;
import app.service.UserSessionService.SessionLogEntry;

import java.io.FileWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportsService {
    private final ItemRepository itemRepo = new ItemRepository();
    private final UserRepository userRepo = new UserRepository();
    
    /**
     * Generate comprehensive system report
     */
    public SystemReport generateSystemReport() {
        SystemReport report = new SystemReport();
        
        List<User> allUsers = userRepo.findAll();
        List<Item> allItems = itemRepo.findAll();
        
        // Basic stats
        report.totalUsers = allUsers.size();
        report.totalItems = allItems.size();
        
        // User statistics by registration date
        report.userRegistrationsByMonth = getUserRegistrationsByMonth(allUsers);
        
        // Item statistics by status and category
        report.itemsByStatus = getItemsByStatus(allItems);
        report.itemsByCategory = getItemsByCategory(allItems);
        report.itemsByMonth = getItemsByMonth(allItems);
        
        // Activity trends
        report.dailyActivity = getDailyActivity(allItems);
        report.topUsers = getTopUsers(allItems);
        
        // Performance metrics
        report.averageResolutionTime = calculateAverageResolutionTime(allItems);
        report.successRate = calculateSuccessRate(allItems);
        
        return report;
    }
    
    /**
     * Export users to CSV
     */
    public void exportUsersToCSV(String filePath) throws IOException {
        List<User> users = userRepo.findAll();
        
        try (FileWriter writer = new FileWriter(filePath)) {
            // Header
            writer.append("Username,Full Name,Email,Role,Created Date\n");
            
            // Data
            for (User user : users) {
                writer.append(csvEscape(user.getUsername())).append(",");
                writer.append(csvEscape(user.getFullName())).append(",");
                writer.append(csvEscape(user.getEmail())).append(",");
                writer.append(csvEscape(user.getRole())).append(",");
                writer.append(csvEscape(formatDateTime(user.getCreatedAt()))).append("\n");
            }
        }
    }
    
    /**
     * Export items to CSV
     */
    public void exportItemsToCSV(String filePath) throws IOException {
        List<Item> items = itemRepo.findAll();
        
        try (FileWriter writer = new FileWriter(filePath)) {
            // Header
            writer.append("ID,Name,Description,Status,Category,Location,Created By,Created Date,Updated Date\n");
            
            // Data
            for (Item item : items) {
                writer.append(String.valueOf(item.getId())).append(",");
                writer.append(csvEscape(item.getName())).append(",");
                writer.append(csvEscape(item.getDescription())).append(",");
                writer.append(csvEscape(item.getStatus())).append(",");
                writer.append(csvEscape(item.getCategory())).append(",");
                writer.append(csvEscape(item.getLocation())).append(",");
                writer.append(csvEscape(item.getCreatedBy())).append(",");
                writer.append(csvEscape(formatDateTime(item.getCreatedAt()))).append(",");
                writer.append(csvEscape(formatDateTime(item.getUpdatedAt()))).append("\n");
            }
        }
    }
    
    /**
     * Export activity log to CSV
     */
    public void exportActivityToCSV(String filePath) throws IOException {
        AdminService adminService = new AdminService();
        List<AdminService.ActivityLogEntry> activities = adminService.getRecentActivity(1000);
        
        try (FileWriter writer = new FileWriter(filePath)) {
            // Header
            writer.append("Timestamp,Action,User,Details\n");
            
            // Data
            for (AdminService.ActivityLogEntry entry : activities) {
                writer.append(csvEscape(formatDateTime(entry.timestamp))).append(",");
                writer.append(csvEscape(entry.action)).append(",");
                writer.append(csvEscape(entry.user)).append(",");
                writer.append(csvEscape(entry.details)).append("\n");
            }
        }
    }
    
    /**
     * Generate trend analysis
     */
    public TrendAnalysis generateTrendAnalysis(int days) {
        TrendAnalysis analysis = new TrendAnalysis();
        analysis.periodDays = days;
        
        String cutoffDate = Instant.now().minusSeconds((long) days * 24 * 60 * 60).toString();
        
        List<Item> recentItems = itemRepo.findAll().stream()
                .filter(item -> item.getCreatedAt() != null && item.getCreatedAt().compareTo(cutoffDate) > 0)
                .collect(Collectors.toList());
        
        analysis.totalItemsInPeriod = recentItems.size();
        analysis.itemsPerDay = (double) analysis.totalItemsInPeriod / days;
        
        // Status breakdown for the period
        analysis.statusBreakdown = recentItems.stream()
                .collect(Collectors.groupingBy(
                    item -> item.getStatus() != null ? item.getStatus() : "UNKNOWN",
                    Collectors.counting()
                ));
        
        // Most active users in period
        analysis.activeUsers = recentItems.stream()
                .filter(item -> item.getCreatedBy() != null)
                .collect(Collectors.groupingBy(Item::getCreatedBy, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    LinkedHashMap::new
                ));
        
        return analysis;
    }
    
    // Helper methods
    private Map<String, Long> getUserRegistrationsByMonth(List<User> users) {
        return users.stream()
                .filter(user -> user.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                    user -> formatMonthYear(user.getCreatedAt()),
                    LinkedHashMap::new,
                    Collectors.counting()
                ));
    }
    
    private Map<String, Long> getItemsByStatus(List<Item> items) {
        return items.stream()
                .collect(Collectors.groupingBy(
                    item -> item.getStatus() != null ? item.getStatus() : "UNKNOWN",
                    Collectors.counting()
                ));
    }
    
    private Map<String, Long> getItemsByCategory(List<Item> items) {
        return items.stream()
                .collect(Collectors.groupingBy(
                    item -> item.getCategory() != null ? item.getCategory() : "Uncategorized",
                    Collectors.counting()
                ));
    }
    
    private Map<String, Long> getItemsByMonth(List<Item> items) {
        return items.stream()
                .filter(item -> item.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                    item -> formatMonthYear(item.getCreatedAt()),
                    LinkedHashMap::new,
                    Collectors.counting()
                ));
    }
    
    private Map<String, Long> getDailyActivity(List<Item> items) {
        String weekAgo = Instant.now().minusSeconds(7 * 24 * 60 * 60).toString();
        
        return items.stream()
                .filter(item -> item.getCreatedAt() != null && item.getCreatedAt().compareTo(weekAgo) > 0)
                .collect(Collectors.groupingBy(
                    item -> formatDate(item.getCreatedAt()),
                    LinkedHashMap::new,
                    Collectors.counting()
                ));
    }
    
    private Map<String, Long> getTopUsers(List<Item> items) {
        return items.stream()
                .filter(item -> item.getCreatedBy() != null)
                .collect(Collectors.groupingBy(Item::getCreatedBy, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    LinkedHashMap::new
                ));
    }
    
    private double calculateAverageResolutionTime(List<Item> items) {
        List<Item> resolvedItems = items.stream()
                .filter(item -> "CLAIMED".equals(item.getStatus()))
                .filter(item -> item.getCreatedAt() != null && item.getUpdatedAt() != null)
                .collect(Collectors.toList());
        
        if (resolvedItems.isEmpty()) return 0.0;
        
        double totalHours = 0.0;
        for (Item item : resolvedItems) {
            try {
                Instant created = Instant.parse(item.getCreatedAt());
                Instant updated = Instant.parse(item.getUpdatedAt());
                long hours = (updated.getEpochSecond() - created.getEpochSecond()) / 3600;
                totalHours += hours;
            } catch (Exception e) {
                // Skip invalid dates
            }
        }
        
        return totalHours / resolvedItems.size();
    }
    
    private double calculateSuccessRate(List<Item> items) {
        if (items.isEmpty()) return 0.0;
        
        long claimedItems = items.stream()
                .filter(item -> "CLAIMED".equals(item.getStatus()))
                .count();
        
        return (double) claimedItems / items.size() * 100;
    }
    
    private String formatMonthYear(String isoString) {
        try {
            Instant instant = Instant.parse(isoString);
            LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
            return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String formatDate(String isoString) {
        try {
            Instant instant = Instant.parse(isoString);
            LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
            return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String formatDateTime(String isoString) {
        if (isoString == null || isoString.isBlank()) return "";
        try {
            Instant instant = Instant.parse(isoString);
            LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
            return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            return isoString;
        }
    }
    
    private String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
    
    // Data classes
    public static class SystemReport {
        public int totalUsers;
        public int totalItems;
        public Map<String, Long> userRegistrationsByMonth = new LinkedHashMap<>();
        public Map<String, Long> itemsByStatus = new HashMap<>();
        public Map<String, Long> itemsByCategory = new HashMap<>();
        public Map<String, Long> itemsByMonth = new LinkedHashMap<>();
        public Map<String, Long> dailyActivity = new LinkedHashMap<>();
        public Map<String, Long> topUsers = new LinkedHashMap<>();
        public double averageResolutionTime;
        public double successRate;
    }
    
    public static class TrendAnalysis {
        public int periodDays;
        public int totalItemsInPeriod;
        public double itemsPerDay;
        public Map<String, Long> statusBreakdown = new HashMap<>();
        public Map<String, Long> activeUsers = new LinkedHashMap<>();
    }
}