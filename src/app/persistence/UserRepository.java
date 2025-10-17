package app.persistence;

import app.model.User;
import app.storage.FileStorage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class UserRepository {
    private static final Path USERS_DIR = FileStorage.DATA_DIR.resolve("users");

    static {
        try {
            if (!Files.exists(USERS_DIR)) Files.createDirectories(USERS_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create users directory", e);
        }
    }

    public Optional<User> findByUsername(String username) {
        Path f = fileFor(username);
        if (!Files.exists(f)) return Optional.empty();
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            return Optional.of(fromProperties(p));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read user " + username, e);
        }
    }

    public void saveNew(User user) {
        Path f = fileFor(user.getUsername());
        if (Files.exists(f)) throw new IllegalArgumentException("User already exists");
        write(f, user);
    }

    public void save(User user) {
        Path f = fileFor(user.getUsername());
        write(f, user);
    }

    private void write(Path f, User u) {
        Properties p = new Properties();
        p.setProperty("username", u.getUsername());
        if (u.getFullName() != null) p.setProperty("fullName", u.getFullName());
        if (u.getEmail() != null) p.setProperty("email", u.getEmail());
        if (u.getPasswordHashHex() != null) p.setProperty("passwordHashHex", u.getPasswordHashHex());
        if (u.getSaltHex() != null) p.setProperty("saltHex", u.getSaltHex());
        if (u.getCreatedAt() != null) p.setProperty("createdAt", u.getCreatedAt());
        if (u.getRole() != null) p.setProperty("role", u.getRole());
        try (OutputStream out = Files.newOutputStream(f, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            p.store(out, "User " + u.getUsername());
        } catch (IOException e) {
            throw new RuntimeException("Failed to write user " + u.getUsername(), e);
        }
    }

    private User fromProperties(Properties p) {
        User u = new User();
        u.setUsername(p.getProperty("username"));
        u.setFullName(p.getProperty("fullName"));
        u.setEmail(p.getProperty("email"));
        u.setPasswordHashHex(p.getProperty("passwordHashHex"));
        u.setSaltHex(p.getProperty("saltHex"));
        u.setCreatedAt(p.getProperty("createdAt"));
        u.setRole(p.getProperty("role", "user")); // default to "user" role
        return u;
    }

    private Path fileFor(String username) {
        return USERS_DIR.resolve(username + ".properties");
    }

    public List<User> findAll() {
        try {
            List<User> users = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(USERS_DIR, "*.properties")) {
                for (Path p : stream) {
                    try (InputStream in = Files.newInputStream(p)) {
                        Properties props = new Properties();
                        props.load(in);
                        users.add(fromProperties(props));
                    }
                }
            }
            return users;
        } catch (IOException e) {
            throw new RuntimeException("Failed to list users", e);
        }
    }

    public boolean deleteByUsername(String username) {
        Path f = fileFor(username);
        try {
            return Files.deleteIfExists(f);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete user " + username, e);
        }
    }
}
