package app.service;

import app.model.User;
import app.persistence.UserRepository;
import app.util.SecurityUtil;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

public class AuthService {
    private final UserRepository repo = new UserRepository();
    private User currentUser;

    public static boolean isValidUsername(String username) {
        if (username == null) return false;
        String u = username.trim();
        if (u.length() < 3 || u.length() > 32) return false;
        return u.matches("[a-zA-Z0-9_.-]+");
    }

    public User signup(String username, String password, String fullName, String email) {
        if (!isValidUsername(username)) throw new IllegalArgumentException("Invalid username (3-32, letters/digits/._-)");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters");

        if (repo.findByUsername(username).isPresent())
            throw new IllegalArgumentException("Username already exists");

        byte[] salt = SecurityUtil.generateSalt(16);
        byte[] hash = SecurityUtil.hashPassword(password, salt);

        User u = new User();
        u.setUsername(username);
        u.setFullName(fullName);
        u.setEmail(email);
        u.setSaltHex(SecurityUtil.toHex(salt));
        u.setPasswordHashHex(SecurityUtil.toHex(hash));
        u.setCreatedAt(Instant.now().toString());
        u.setRole("user"); // default role
        repo.saveNew(u);
        return u;
    }

    public User login(String username, String password) {
        Optional<User> opt = repo.findByUsername(username);
        if (opt.isEmpty()) throw new IllegalArgumentException("Invalid username or password");
        User u = opt.get();
        byte[] salt = SecurityUtil.fromHex(u.getSaltHex());
        byte[] hash = SecurityUtil.hashPassword(password, salt);
        String hashHex = SecurityUtil.toHex(hash);
        if (!hashHex.equalsIgnoreCase(u.getPasswordHashHex()))
            throw new IllegalArgumentException("Invalid username or password");
        this.currentUser = u;
        UserSessionService.recordLogin(u); // Track login
        return u;
    }

    public User getCurrentUser() { return currentUser; }

    /**
     * Creates default admin user if none exists
     */
    public void ensureAdminExists() {
        // Check if admin user already exists
        if (repo.findByUsername("admin").isPresent()) {
            return;
        }
        
        // Create default admin user
        byte[] salt = SecurityUtil.generateSalt(16);
        byte[] hash = SecurityUtil.hashPassword("admin123", salt); // default password
        
        User admin = new User();
        admin.setUsername("admin");
        admin.setFullName("System Administrator");
        admin.setEmail("admin@lostandfound.local");
        admin.setSaltHex(SecurityUtil.toHex(salt));
        admin.setPasswordHashHex(SecurityUtil.toHex(hash));
        admin.setRole("admin");
        admin.setCreatedAt(Instant.now().toString());
        
        repo.saveNew(admin);
    }
}
