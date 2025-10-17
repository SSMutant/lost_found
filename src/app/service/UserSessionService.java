package app.service;

import app.model.User;
import app.storage.FileStorage;

import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class UserSessionService {
    private static final Path SESSION_LOG_FILE = FileStorage.DATA_DIR.resolve("session_log.txt");
    private static final Path ACTIVE_SESSIONS_FILE = FileStorage.DATA_DIR.resolve("active_sessions.properties");
    
    // In-memory tracking of active sessions
    private static final Map<String, UserSession> activeSessions = new ConcurrentHashMap<>();
    
    static {
        try {
            if (!Files.exists(FileStorage.DATA_DIR)) {
                Files.createDirectories(FileStorage.DATA_DIR);
            }
            // Load active sessions on startup
            loadActiveSessions();
        } catch (IOException e) {
            System.err.println("Warning: Failed to initialize session tracking: " + e.getMessage());
        }
    }
    
    /**
     * Records a user login
     */
    public static void recordLogin(User user) {
        String sessionId = generateSessionId(user.getUsername());
        String timestamp = Instant.now().toString();
        
        UserSession session = new UserSession();
        session.username = user.getUsername();
        session.sessionId = sessionId;
        session.loginTime = timestamp;
        session.lastActivity = timestamp;
        session.isActive = true;
        
        // Add to active sessions
        activeSessions.put(user.getUsername(), session);
        
        // Log the login event
        logSessionEvent(user.getUsername(), "LOGIN", timestamp, "User logged in");
        
        // Save active sessions to file
        saveActiveSessions();
    }
    
    /**
     * Records a user logout
     */
    public static void recordLogout(String username) {
        UserSession session = activeSessions.get(username);
        if (session != null) {
            String timestamp = Instant.now().toString();
            session.logoutTime = timestamp;
            session.isActive = false;
            
            // Log the logout event
            logSessionEvent(username, "LOGOUT", timestamp, "User logged out");
            
            // Remove from active sessions
            activeSessions.remove(username);
            
            // Save updated active sessions
            saveActiveSessions();
        }
    }
    
    /**
     * Updates last activity time for a user
     */
    public static void updateActivity(String username) {
        UserSession session = activeSessions.get(username);
        if (session != null) {
            session.lastActivity = Instant.now().toString();
            saveActiveSessions();
        }
    }
    
    /**
     * Gets all currently active user sessions
     */
    public static List<UserSession> getActiveSessions() {
        // Clean up stale sessions (inactive for more than 1 hour)
        cleanupStaleSessions();
        return new ArrayList<>(activeSessions.values());
    }
    
    /**
     * Gets recent login history
     */
    public static List<SessionLogEntry> getRecentLoginHistory(int limit) {
        List<SessionLogEntry> history = new ArrayList<>();
        
        if (!Files.exists(SESSION_LOG_FILE)) {
            return history;
        }
        
        try {
            List<String> lines = Files.readAllLines(SESSION_LOG_FILE);
            
            // Read from end of file (most recent first)
            for (int i = Math.max(0, lines.size() - limit); i < lines.size(); i++) {
                String line = lines.get(i);
                SessionLogEntry entry = parseLogLine(line);
                if (entry != null) {
                    history.add(entry);
                }
            }
            
            // Reverse to show most recent first
            Collections.reverse(history);
            
        } catch (IOException e) {
            System.err.println("Error reading session log: " + e.getMessage());
        }
        
        return history;
    }
    
    /**
     * Gets login statistics
     */
    public static LoginStats getLoginStats() {
        LoginStats stats = new LoginStats();
        
        // Current active users
        stats.currentActiveUsers = activeSessions.size();
        
        // Today's logins
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        List<SessionLogEntry> todayLogins = getRecentLoginHistory(1000).stream()
                .filter(entry -> entry.timestamp.startsWith(today) && "LOGIN".equals(entry.action))
                .collect(Collectors.toList());
        stats.todayLogins = todayLogins.size();
        
        // Unique users today
        stats.uniqueUsersToday = (int) todayLogins.stream()
                .map(entry -> entry.username)
                .distinct()
                .count();
        
        // Total login events (approximate from recent history)
        stats.totalLogins = getRecentLoginHistory(10000).stream()
                .mapToInt(entry -> "LOGIN".equals(entry.action) ? 1 : 0)
                .sum();
        
        return stats;
    }
    
    /**
     * Checks if a specific user is currently logged in
     */
    public static boolean isUserActive(String username) {
        UserSession session = activeSessions.get(username);
        if (session == null) return false;
        
        // Check if session is stale (inactive for more than 1 hour)
        try {
            Instant lastActivity = Instant.parse(session.lastActivity);
            Instant oneHourAgo = Instant.now().minusSeconds(3600);
            return lastActivity.isAfter(oneHourAgo);
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Gets session info for a specific user
     */
    public static UserSession getUserSession(String username) {
        return activeSessions.get(username);
    }
    
    private static String generateSessionId(String username) {
        return username + "_" + System.currentTimeMillis();
    }
    
    private static void logSessionEvent(String username, String action, String timestamp, String details) {
        try {
            String logLine = String.format("%s|%s|%s|%s%n", timestamp, username, action, details);
            Files.write(SESSION_LOG_FILE, logLine.getBytes(), 
                       StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Error logging session event: " + e.getMessage());
        }
    }
    
    private static void saveActiveSessions() {
        try {
            Properties props = new Properties();
            for (Map.Entry<String, UserSession> entry : activeSessions.entrySet()) {
                UserSession session = entry.getValue();
                String value = String.format("%s,%s,%s,%s,%s", 
                    session.sessionId, session.loginTime, session.lastActivity,
                    session.logoutTime != null ? session.logoutTime : "",
                    session.isActive);
                props.setProperty(entry.getKey(), value);
            }
            
            try (OutputStream out = Files.newOutputStream(ACTIVE_SESSIONS_FILE)) {
                props.store(out, "Active user sessions");
            }
        } catch (IOException e) {
            System.err.println("Error saving active sessions: " + e.getMessage());
        }
    }
    
    private static void loadActiveSessions() {
        if (!Files.exists(ACTIVE_SESSIONS_FILE)) return;
        
        try {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(ACTIVE_SESSIONS_FILE)) {
                props.load(in);
            }
            
            for (String username : props.stringPropertyNames()) {
                String value = props.getProperty(username);
                String[] parts = value.split(",");
                if (parts.length >= 4) {
                    UserSession session = new UserSession();
                    session.username = username;
                    session.sessionId = parts[0];
                    session.loginTime = parts[1];
                    session.lastActivity = parts[2];
                    session.logoutTime = parts[3].isEmpty() ? null : parts[3];
                    session.isActive = parts.length > 4 ? Boolean.parseBoolean(parts[4]) : true;
                    
                    // Only restore if still active and not stale
                    if (session.isActive && isSessionFresh(session.lastActivity)) {
                        activeSessions.put(username, session);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading active sessions: " + e.getMessage());
        }
    }
    
    private static boolean isSessionFresh(String lastActivityTime) {
        try {
            Instant lastActivity = Instant.parse(lastActivityTime);
            Instant oneHourAgo = Instant.now().minusSeconds(3600);
            return lastActivity.isAfter(oneHourAgo);
        } catch (Exception e) {
            return false;
        }
    }
    
    private static void cleanupStaleSession(String username, UserSession session) {
        logSessionEvent(username, "TIMEOUT", Instant.now().toString(), "Session timed out due to inactivity");
        activeSessions.remove(username);
        saveActiveSessions();
    }
    
    private static void cleanupStaleSessions() {
        List<String> staleUsers = new ArrayList<>();
        Instant oneHourAgo = Instant.now().minusSeconds(3600);
        
        for (Map.Entry<String, UserSession> entry : activeSessions.entrySet()) {
            try {
                Instant lastActivity = Instant.parse(entry.getValue().lastActivity);
                if (lastActivity.isBefore(oneHourAgo)) {
                    staleUsers.add(entry.getKey());
                }
            } catch (Exception e) {
                staleUsers.add(entry.getKey()); // Remove invalid sessions
            }
        }
        
        for (String username : staleUsers) {
            UserSession session = activeSessions.get(username);
            if (session != null) {
                cleanupStaleSession(username, session);
            }
        }
    }
    
    private static SessionLogEntry parseLogLine(String line) {
        try {
            String[] parts = line.split("\\|", 4);
            if (parts.length >= 4) {
                SessionLogEntry entry = new SessionLogEntry();
                entry.timestamp = parts[0];
                entry.username = parts[1];
                entry.action = parts[2];
                entry.details = parts[3];
                return entry;
            }
        } catch (Exception e) {
            // Ignore malformed lines
        }
        return null;
    }
    
    public static class UserSession {
        public String username;
        public String sessionId;
        public String loginTime;
        public String lastActivity;
        public String logoutTime;
        public boolean isActive;
        
        public String getFormattedLoginTime() {
            return formatTimestamp(loginTime);
        }
        
        public String getFormattedLastActivity() {
            return formatTimestamp(lastActivity);
        }
        
        public String getDuration() {
            if (loginTime == null) return "-";
            try {
                Instant start = Instant.parse(loginTime);
                Instant end = logoutTime != null ? Instant.parse(logoutTime) : Instant.now();
                long minutes = java.time.Duration.between(start, end).toMinutes();
                long hours = minutes / 60;
                minutes = minutes % 60;
                return hours > 0 ? String.format("%dh %dm", hours, minutes) : String.format("%dm", minutes);
            } catch (Exception e) {
                return "-";
            }
        }
        
        private String formatTimestamp(String isoString) {
            if (isoString == null || isoString.isEmpty()) return "-";
            try {
                Instant instant = Instant.parse(isoString);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            } catch (Exception e) {
                return isoString;
            }
        }
    }
    
    public static class SessionLogEntry {
        public String timestamp;
        public String username;
        public String action;
        public String details;
        
        public String getFormattedTimestamp() {
            try {
                Instant instant = Instant.parse(timestamp);
                LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneOffset.systemDefault());
                return ldt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            } catch (Exception e) {
                return timestamp;
            }
        }
    }
    
    public static class LoginStats {
        public int currentActiveUsers;
        public int todayLogins;
        public int uniqueUsersToday;
        public int totalLogins;
    }
}