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

}
