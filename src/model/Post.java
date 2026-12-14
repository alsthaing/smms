package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents a social media content post managed within the
 * Social Media Management System (SMMS).
 *
 * <p>Each post is strictly owned by a specific non-admin creator account
 * ({@code ownerUsername}) so every user's posts, KPIs, recent queue, and undo
 * history are completely isolated from other users.</p>
 */
public class Post implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static final String[] CONTENT_TYPES = {
        "Image Post",
        "Reel",
        "Short Video",
        "Long Video",
        "Story",
        "Thread",
        "Carousel"
    };

    public static final String[] STATUSES = {
        "Draft",
        "Scheduled",
        "Published"
    };

    private String postId;
    private String title;
    private String caption;
    private String platform;
    private String contentType;
    private LocalDate scheduledDate;
    private String status;
    private int engagementScore;
    private String ownerUsername;

    /**
     * Constructs a Post owned by a specific user account.
     */
    public Post(String postId, String title, String caption, String platform,
                String contentType, LocalDate scheduledDate, String status,
                int engagementScore, String ownerUsername) {
        this.postId = postId;
        this.title = title;
        this.caption = caption;
        this.platform = platform;
        this.contentType = contentType;
        this.scheduledDate = scheduledDate;
        this.status = status;
        this.engagementScore = engagementScore;
        this.ownerUsername = (ownerUsername != null && !ownerUsername.trim().isEmpty())
                ? ownerUsername.trim().toLowerCase()
                : "creator";
    }

    /**
     * Creates an independent deep copy of this Post instance.
     */
    public Post copy() {
        return new Post(
                this.postId,
                this.title,
                this.caption,
                this.platform,
                this.contentType,
                this.scheduledDate,
                this.status,
                this.engagementScore,
                this.ownerUsername
        );
    }

    /**
     * Restores all attributes from another Post snapshot into this instance.
     */
    public void restoreFrom(Post other) {
        if (other == null) {
            return;
        }
        this.postId = other.postId;
        this.title = other.title;
        this.caption = other.caption;
        this.platform = other.platform;
        this.contentType = other.contentType;
        this.scheduledDate = other.scheduledDate;
        this.status = other.status;
        this.engagementScore = other.engagementScore;
        this.ownerUsername = other.ownerUsername;
    }

    public boolean isOwnedBy(String username) {
        if (username == null || this.ownerUsername == null) {
            return false;
        }
        return this.ownerUsername.equalsIgnoreCase(username.trim());
    }

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public String getFormattedDate() {
        return scheduledDate != null ? scheduledDate.format(DATE_FORMATTER) : "";
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getEngagementScore() {
        return engagementScore;
    }

    public void setEngagementScore(int engagementScore) {
        this.engagementScore = engagementScore;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public void setOwnerUsername(String ownerUsername) {
        if (ownerUsername != null && !ownerUsername.trim().isEmpty()) {
            this.ownerUsername = ownerUsername.trim().toLowerCase();
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Post)) {
            return false;
        }
        Post other = (Post) obj;
        return Objects.equals(postId, other.postId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(postId);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s - %s, owner=%s)", postId, title, platform, status, ownerUsername);
    }
}
