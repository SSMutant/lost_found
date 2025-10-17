package app.service;

import app.model.Item;
import app.model.User;
import app.persistence.ItemRepository;
import app.persistence.UserRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

public class NotificationService {
    private static final Queue<Notification> notifications = new ConcurrentLinkedQueue<>();
    private static final int MAX_NOTIFICATIONS = 100;
    
    private final ItemRepository itemRepo = new ItemRepository();
    private final UserRepository userRepo = new UserRepository();
    
    /**
     * Add a new notification
     */
    public static void addNotification(String type, String title, String message, String user) {
        Notification notification = new Notification();
        notification.id = UUID.randomUUID().toString();
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.timestamp = Instant.now().toString();
        notification.user = user;
        notification.read = false;
        
        notifications.offer(notification);
        
        // Keep only the latest notifications
        while (notifications.size() > MAX_NOTIFICATIONS) {
            notifications.poll();
        }
    }
    
    /**
     * Get all notifications
     */
    public static List<Notification> getAllNotifications() {
        return new ArrayList<>(notifications);
    }
    
    /**
     * Get unread notifications count
     */
    public static int getUnreadCount() {
        return (int) notifications.stream().filter(n -> !n.read).count();
    }
    
    /**
     * Mark notification as read
     */
    public static void markAsRead(String notificationId) {
        notifications.stream()
                .filter(n -> n.id.equals(notificationId))
                .findFirst()
                .ifPresent(n -> n.read = true);
    }
    
    /**
     * Mark all notifications as read
     */
    public static void markAllAsRead() {
        notifications.forEach(n -> n.read = true);
    }
    
    /**
     * Clear all notifications
     */
    public static void clearAll() {
        notifications.clear();
    }
    
    /**
     * Generate system health alerts
     */
    public List<SystemAlert> generateSystemAlerts() {
        List<SystemAlert> alerts = new ArrayList<>();
        
        // Check for old unresolved items
        List<Item> oldItems = getOldUnresolvedItems();
        if (oldItems.size() > 10) {
            SystemAlert alert = new SystemAlert();
            alert.level = "WARNING";
            alert.title = "Many Old Unresolved Items";
            alert.message = "There are " + oldItems.size() + " items older than 30 days that haven't been claimed.";
            alert.actionSuggestion = "Consider reviewing and cleaning up old items";
            alerts.add(alert);
        }
        
        // Check for inactive users
        List<User> inactiveUsers = getInactiveUsers();
        if (inactiveUsers.size() > 5) {
            SystemAlert alert = new SystemAlert();
            alert.level = "INFO";
            alert.title = "Inactive Users Detected";
            alert.message = inactiveUsers.size() + " users haven't logged in recently.";
            alert.actionSuggestion = "Consider sending engagement notifications";
            alerts.add(alert);
        }
        
        // Check storage usage
        int totalItems = itemRepo.findAll().size();
        if (totalItems > 1000) {
            SystemAlert alert = new SystemAlert();
            alert.level = "WARNING";
            alert.title = "High Storage Usage";
            alert.message = "System has " + totalItems + " items. Consider archiving old items.";
            alert.actionSuggestion = "Run cleanup for claimed items older than 90 days";
            alerts.add(alert);
        }
        
        // Check for rapid item creation
        List<Item> recentItems = getItemsFromLastHour();
        if (recentItems.size() > 20) {
            SystemAlert alert = new SystemAlert();
            alert.level = "INFO";
            alert.title = "High Activity Detected";
            alert.message = recentItems.size() + " items created in the last hour.";
            alert.actionSuggestion = "Monitor for spam or unusual activity";
            alerts.add(alert);
        }
        
        return alerts;
    }
    
    /**
     * Generate daily summary notification
     */
    public void generateDailySummary() {
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        
        List<Item> todayItems = itemRepo.findAll().stream()
                .filter(item -> item.getCreatedAt() != null && item.getCreatedAt().startsWith(today))
                .collect(Collectors.toList());
        
        List<User> newUsers = userRepo.findAll().stream()
                .filter(user -> user.getCreatedAt() != null && user.getCreatedAt().startsWith(today))
                .collect(Collectors.toList());
        
        String summary = String.format("Daily Summary for %s:\n• %d new items added\n• %d new users registered",
                today, todayItems.size(), newUsers.size());
        
        addNotification("SYSTEM", "Daily Summary", summary, "system");
    }
    
    /**
     * Simulate item status change notifications
     */
    public static void notifyItemStatusChange(Item item, String oldStatus, String newStatus, String user) {
        String message = String.format("Item '%s' status changed from %s to %s", 
                item.getName(), oldStatus, newStatus);
        addNotification("ITEM_UPDATE", "Item Status Changed", message, user);
    }
    
    /**
     * Simulate new user registration notification
     */
    public static void notifyNewUserRegistration(User user) {
        String message = String.format("New user registered: %s (%s)", 
                user.getUsername(), user.getEmail() != null ? user.getEmail() : "No email");
        addNotification("USER_REGISTRATION", "New User Registration", message, "system");
    }
    
    /**
     * Simulate new item notification
     */
    public static void notifyNewItem(Item item) {
        String message = String.format("New %s item added: %s", 
                item.getStatus().toLowerCase(), item.getName());
        addNotification("NEW_ITEM", "New Item Added", message, item.getCreatedBy());
    }
    
    /**
     * Simulate security alert
     */
    public static void notifySecurityAlert(String alertType, String details, String user) {
        addNotification("SECURITY", "Security Alert: " + alertType, details, user);
    }
    
    // Helper methods
    private List<Item> getOldUnresolvedItems() {
        String thirtyDaysAgo = Instant.now().minusSeconds(30L * 24 * 60 * 60).toString();
        
        return itemRepo.findAll().stream()
                .filter(item -> item.getCreatedAt() != null)
                .filter(item -> item.getCreatedAt().compareTo(thirtyDaysAgo) < 0)
                .filter(item -> !"CLAIMED".equals(item.getStatus()))
                .collect(Collectors.toList());
    }
    
    private List<User> getInactiveUsers() {
        // For now, return users created more than 30 days ago (simplified)
        String thirtyDaysAgo = Instant.now().minusSeconds(30L * 24 * 60 * 60).toString();
        
        return userRepo.findAll().stream()
                .filter(user -> user.getCreatedAt() != null)
                .filter(user -> user.getCreatedAt().compareTo(thirtyDaysAgo) < 0)
                .collect(Collectors.toList());
    }
    
    private List<Item> getItemsFromLastHour() {
        String oneHourAgo = Instant.now().minusSeconds(60 * 60).toString();
        
        return itemRepo.findAll().stream()
                .filter(item -> item.getCreatedAt() != null)
                .filter(item -> item.getCreatedAt().compareTo(oneHourAgo) > 0)
                .collect(Collectors.toList());
    }
    
    // Data classes
    public static class Notification {
        public String id;
        public String type;
        public String title;
        public String message;
        public String timestamp;
        public String user;
        public boolean read;
        
        public String getFormattedTimestamp() {
            try {
                Instant instant = Instant.parse(timestamp);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            } catch (Exception e) {
                return timestamp;
            }
        }
        
        public String getTypeIcon() {
            return switch (type) {
                case "SECURITY" -> "⚠️";
                case "NEW_ITEM" -> "📦";
                case "ITEM_UPDATE" -> "🔄";
                case "USER_REGISTRATION" -> "👤";
                case "SYSTEM" -> "⚙️";
                default -> "ℹ️";
            };
        }
    }
    
    public static class SystemAlert {
        public String level; // INFO, WARNING, ERROR
        public String title;
        public String message;
        public String actionSuggestion;
        
        public String getLevelIcon() {
            return switch (level) {
                case "ERROR" -> "🔴";
                case "WARNING" -> "🟡";
                case "INFO" -> "🔵";
                default -> "⚪";
            };
        }
    }
}