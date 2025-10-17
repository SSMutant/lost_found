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
import java.util.stream.Collectors;

public class AdminService {
    private final ItemRepository itemRepo = new ItemRepository();
    private final UserRepository userRepo = new UserRepository();
    
    /**
     * Get system statistics including user count, item count, status breakdown, etc.
     */
    public SystemStats getSystemStats() {
        SystemStats stats = new SystemStats();
        
        // User statistics
        List<User> allUsers = userRepo.findAll();
        stats.totalUsers = allUsers.size();
        stats.adminUsers = (int) allUsers.stream().filter(u -> "admin".equals(u.getRole())).count();
        
        // Item statistics
        List<Item> allItems = itemRepo.findAll();
        stats.totalItems = allItems.size();
        
        Map<String, Long> statusCounts = allItems.stream()
                .collect(Collectors.groupingBy(
                    item -> item.getStatus() != null ? item.getStatus() : "UNKNOWN",
                    Collectors.counting()
                ));
        
        stats.lostItems = statusCounts.getOrDefault("LOST", 0L).intValue();
        stats.foundItems = statusCounts.getOrDefault("FOUND", 0L).intValue();
        stats.claimedItems = statusCounts.getOrDefault("CLAIMED", 0L).intValue();
        
        // Recent activity (items added in last 7 days)
        String weekAgo = Instant.now().minusSeconds(7 * 24 * 60 * 60).toString();
        stats.recentItems = (int) allItems.stream()
                .filter(item -> item.getCreatedAt() != null && item.getCreatedAt().compareTo(weekAgo) > 0)
                .count();
        
        return stats;
    }
    
    /**
     * Get all users with their details
     */
    public List<User> getAllUsers() {
        return userRepo.findAll();
    }
    
    /**
     * Delete a user by username
     */
    public boolean deleteUser(String username) {
        if ("admin".equals(username)) {
            throw new IllegalArgumentException("Cannot delete admin user");
        }
        return userRepo.deleteByUsername(username);
    }
    
    /**
     * Update user role (make admin or regular user)
     */
    public void updateUserRole(String username, String role) {
        if ("admin".equals(username) && !"admin".equals(role)) {
            throw new IllegalArgumentException("Cannot remove admin role from admin user");
        }
        
        Optional<User> userOpt = userRepo.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setRole(role);
            userRepo.save(user);
        }
    }
    
    /**
     * Delete multiple items by their IDs
     */
    public int deleteItems(List<Integer> itemIds) {
        int deleted = 0;
        for (Integer id : itemIds) {
            if (itemRepo.delete(id)) {
                deleted++;
            }
        }
        return deleted;
    }
    
    /**
     * Bulk update item status
     */
    public int updateItemsStatus(List<Integer> itemIds, String newStatus) {
        int updated = 0;
        String now = Instant.now().toString();
        
        for (Integer id : itemIds) {
            Optional<Item> itemOpt = itemRepo.findById(id);
            if (itemOpt.isPresent()) {
                Item item = itemOpt.get();
                item.setStatus(newStatus);
                item.setUpdatedAt(now);
                itemRepo.save(item);
                updated++;
            }
        }
        return updated;
    }
    
    /**
     * Get items created by a specific user
     */
    public List<Item> getItemsByUser(String username) {
        return itemRepo.findAll().stream()
                .filter(item -> username.equals(item.getCreatedBy()))
                .collect(Collectors.toList());
    }
    
    /**
     * Get system activity log (simplified version)
     */
    public List<ActivityLogEntry> getRecentActivity(int limit) {
        List<ActivityLogEntry> activities = new ArrayList<>();
        
        // Get recent items (simplified activity log)
        List<Item> recentItems = itemRepo.findAll().stream()
                .sorted((a, b) -> {
                    String aTime = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    String bTime = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (aTime == null) return 1;
                    if (bTime == null) return -1;
                    return bTime.compareTo(aTime);
                })
                .limit(limit)
                .collect(Collectors.toList());
        
        for (Item item : recentItems) {
            ActivityLogEntry entry = new ActivityLogEntry();
            entry.timestamp = item.getUpdatedAt() != null ? item.getUpdatedAt() : item.getCreatedAt();
            entry.action = "Item " + (item.getUpdatedAt() != null ? "updated" : "created");
            entry.details = "Item: " + item.getName() + " (" + item.getStatus() + ")";
            entry.user = item.getCreatedBy();
            activities.add(entry);
        }
        
        return activities;
    }
    
    /**
     * Clean up old claimed items (older than specified days)
     */
    public int cleanupOldItems(int daysOld) {
        String cutoffDate = Instant.now().minusSeconds((long) daysOld * 24 * 60 * 60).toString();
        
        List<Item> oldItems = itemRepo.findAll().stream()
                .filter(item -> "CLAIMED".equals(item.getStatus()))
                .filter(item -> item.getUpdatedAt() != null && item.getUpdatedAt().compareTo(cutoffDate) < 0)
                .collect(Collectors.toList());
        
        int deleted = 0;
        for (Item item : oldItems) {
            if (itemRepo.delete(item.getId())) {
                deleted++;
            }
        }
        
        return deleted;
    }
    
    public static class SystemStats {
        public int totalUsers;
        public int adminUsers;
        public int totalItems;
        public int lostItems;
        public int foundItems;
        public int claimedItems;
        public int recentItems;
    }
    
    public static class ActivityLogEntry {
        public String timestamp;
        public String action;
        public String details;
        public String user;
    }
}