package app.model;

public class User {
    private String username;
    private String fullName;
    private String email;
    private String passwordHashHex; // stored for verification; avoid exposing in UI
    private String saltHex;
    private String createdAt;
    private String role; // "admin" or "user"

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHashHex() { return passwordHashHex; }
    public void setPasswordHashHex(String passwordHashHex) { this.passwordHashHex = passwordHashHex; }

    public String getSaltHex() { return saltHex; }
    public void setSaltHex(String saltHex) { this.saltHex = saltHex; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isAdmin() { return "admin".equals(role); }
}
