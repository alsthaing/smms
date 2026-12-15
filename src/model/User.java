package model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a user account managed by Administrators within the
 * Social Media Management System (SMMS).
 *
 * <p>Roles &amp; Responsibilities:</p>
 * <ul>
 *   <li><b>ADMIN</b> — Manages user accounts (create, edit, suspend/activate, delete,
 *       search &amp; sort users) and global social media platform configurations.</li>
 *   <li><b>USER (Non-Admin)</b> — Performs Social Media Management on their own
 *       isolated post workspace (personal dashboard, post CRUD, undo, search &amp; sort).</li>
 * </ul>
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";

    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_SUSPENDED = "Suspended";

    private String userId;
    private String username;
    private String password;
    private String fullName;
    private String email;
    private String role;
    private String status;
    private int joinedYear;

    public User(String userId, String username, String password, String fullName,
                String email, String role, String status, int joinedYear) {
        this.userId = userId != null ? userId.trim() : "";
        this.username = username != null ? username.trim().toLowerCase() : "";
        this.password = password != null ? password : "";
        this.fullName = fullName != null ? fullName.trim() : "";
        this.email = (email != null && !email.trim().isEmpty())
                ? email.trim()
                : (this.username + "@smms.local");
        this.role = (role != null && ROLE_ADMIN.equalsIgnoreCase(role.trim()))
                ? ROLE_ADMIN
                : ROLE_USER;
        this.status = (status != null && STATUS_SUSPENDED.equalsIgnoreCase(status.trim()))
                ? STATUS_SUSPENDED
                : STATUS_ACTIVE;
        this.joinedYear = joinedYear;
    }

    public User copy() {
        return new User(userId, username, password, fullName, email, role, status, joinedYear);
    }

    public void restoreFrom(User other) {
        if (other == null) {
            return;
        }
        this.userId = other.userId;
        this.username = other.username;
        this.password = other.password;
        this.fullName = other.fullName;
        this.email = other.email;
        this.role = other.role;
        this.status = other.status;
        this.joinedYear = other.joinedYear;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId != null ? userId.trim() : "";
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username != null ? username.trim().toLowerCase() : "";
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password != null ? password : "";
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName != null ? fullName.trim() : "";
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : "";
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = (role != null && ROLE_ADMIN.equalsIgnoreCase(role.trim()))
                ? ROLE_ADMIN
                : ROLE_USER;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equalsIgnoreCase(this.role);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = (status != null && STATUS_SUSPENDED.equalsIgnoreCase(status.trim()))
                ? STATUS_SUSPENDED
                : STATUS_ACTIVE;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(this.status);
    }

    public int getJoinedYear() {
        return joinedYear;
    }

    public void setJoinedYear(int joinedYear) {
        this.joinedYear = joinedYear;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof User)) {
            return false;
        }
        User other = (User) obj;
        return this.userId.equalsIgnoreCase(other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId.toLowerCase());
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s - %s - %s)", userId, fullName, username, role, status);
    }
}
