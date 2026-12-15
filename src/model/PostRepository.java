package model;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Stack;

/**
 * Central repository managing user-isolated social media posts, user accounts,
 * global platforms, mandatory Java Collections data structures, manual search
 * and sorting algorithms, and CSV persistence.
 *
 * <h3>Strict Multi-User Isolation &amp; Role Separation:</h3>
 * <ul>
 *   <li><b>Non-Admin Users ({@code USER}):</b> Manage their own private social media posts
 *       filtered strictly by {@code ownerUsername}. Newly created users start with 0 posts.</li>
 *   <li><b>Administrators ({@code ADMIN}):</b> Manage User Accounts ({@code ArrayList<User>},
 *       {@code Queue<User>}, {@code Stack<User>}) and Global Platforms ({@code LinkedList<Platform>}).</li>
 * </ul>
 */
public class PostRepository {

    public static final int MAX_RECENT_QUEUE_SIZE = 5;

    private static final String POSTS_CSV_HEADER =
            "postId,title,caption,platform,contentType,scheduledDate,status,engagementScore,ownerUsername";
    private static final String PLATFORMS_CSV_HEADER =
            "name,category,maxCaptionLength";
    private static final String USERS_CSV_HEADER =
            "userId,username,password,fullName,email,role,status,joinedYear";

    /** Sort fields for Social Media Posts (Non-Admin User Workspace). */
    public enum SortField {
        SCHEDULED_DATE,
        ENGAGEMENT_SCORE,
        TITLE
    }

    /** Sort fields for User Accounts (Admin User Management Console). */
    public enum UserSortField {
        JOINED_YEAR,
        USERNAME,
        FULL_NAME,
        POST_COUNT
    }

    /** Manual sorting algorithms selectable in both User and Admin workspaces. */
    public enum SortAlgorithm {
        INSERTION_SORT("Insertion Sort"),
        SELECTION_SORT("Selection Sort"),
        BINARY_INSERTION_SORT("Binary Sort (Binary Insertion)");

        private final String displayName;

        SortAlgorithm(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public enum UndoActionType {
        ADD,
        EDIT,
        DELETE
    }

    // =========================================================================
    // 1. MANDATORY DATA STRUCTURES
    // =========================================================================

    /** Primary ArrayList storing all posts across users (isolated per user via ownerUsername). */
    private final ArrayList<Post> posts = new ArrayList<>();

    /** FIFO Queue (LinkedList) storing the active non-admin user's 5 most recently added posts. */
    private final Queue<Post> recentlyAddedQueue = new LinkedList<>();

    /** Per-user FIFO queues so switching users preserves each user's isolated recent queue. */
    private final Map<String, Queue<Post>> perUserRecentQueues = new HashMap<>();

    /** LIFO Stack<Post> storing the active non-admin user's post state snapshots for Undo. */
    private final Stack<Post> undoStack = new Stack<>();
    private final Stack<UndoActionType> undoActionTypeStack = new Stack<>();
    private final Stack<Integer> undoIndexStack = new Stack<>();
    private String undoStackOwner = "";

    /** Dynamic LinkedList<Platform> managed globally by Administrators. */
    private final LinkedList<Platform> platforms = new LinkedList<>();

    /** Primary ArrayList<User> managed by Administrators in the User Management Console. */
    private final ArrayList<User> users = new ArrayList<>();

    /** FIFO Queue<User> (LinkedList) tracking the 5 most recently registered user accounts for Admin. */
    private final Queue<User> recentUsersQueue = new LinkedList<>();

    /** LIFO Stack<User> storing user account snapshots so Administrators can Undo user CRUD actions. */
    private final Stack<User> userUndoStack = new Stack<>();
    private final Stack<UndoActionType> userUndoActionStack = new Stack<>();
    private final Stack<Integer> userUndoIndexStack = new Stack<>();

    // =========================================================================
    // PERSISTENCE STATE
    // =========================================================================

    private final File postsCsvFile;
    private final File platformsCsvFile;
    private final File usersCsvFile;
    private int nextPostIdSeq = 1001;
    private int nextUserIdSeq = 1001;
    private String activePostOwner = "creator";
    private String lastLoadWarning = null;

    public PostRepository() {
        this(new File("data/posts.csv"), new File("data/platforms.csv"), new File("data/users.csv"));
    }

    public PostRepository(File postsCsvFile, File platformsCsvFile) {
        this(postsCsvFile, platformsCsvFile,
                new File(postsCsvFile.getParentFile() != null ? postsCsvFile.getParentFile() : new File("data"),
                        "users.csv"));
    }

    public PostRepository(File postsCsvFile, File platformsCsvFile, File usersCsvFile) {
        this.postsCsvFile = postsCsvFile;
        this.platformsCsvFile = platformsCsvFile;
        this.usersCsvFile = usersCsvFile;
        initializeRepository();
    }

    private void initializeRepository() {
        StringBuilder warnings = new StringBuilder();
        try {
            ensureParentDirectory(postsCsvFile);
            ensureParentDirectory(platformsCsvFile);
            ensureParentDirectory(usersCsvFile);
            loadOrSeedUsers(warnings);
            loadOrSeedPlatforms(warnings);
            loadOrSeedPosts(warnings);
            setActivePostOwner("creator");
        } catch (IOException ex) {
            warnings.append("Storage initialization warning: ").append(ex.getMessage());
            if (users.isEmpty()) {
                seedDefaultUsersInMemory();
            }
            if (platforms.isEmpty()) {
                seedDefaultPlatformsInMemory();
            }
            if (posts.isEmpty()) {
                seedSamplePostsInMemory();
            }
            setActivePostOwner("creator");
        }
        if (warnings.length() > 0) {
            this.lastLoadWarning = warnings.toString().trim();
        }
    }

    private void ensureParentDirectory(File file) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Unable to create data directory: " + parent.getAbsolutePath());
        }
    }

    public String consumeLastLoadWarning() {
        String warning = this.lastLoadWarning;
        this.lastLoadWarning = null;
        return warning;
    }

    /**
     * Switches the active Non-Admin User workspace context.
     * Clears any foreign user's undo history and loads ONLY {@code username}'s
     * own FIFO {@code Queue<Post>} so zero data ever leaks between users.
     *
     * @param username Logged-in non-admin username
     */
    public final void setActivePostOwner(String username) {
        String normalized = (username != null && !username.trim().isEmpty())
                ? username.trim().toLowerCase()
                : "creator";
        this.activePostOwner = normalized;

        if (!normalized.equalsIgnoreCase(undoStackOwner)) {
            undoStack.clear();
            undoActionTypeStack.clear();
            undoIndexStack.clear();
            undoStackOwner = normalized;
        }

        rebuildActiveRecentQueueForOwner(normalized);
    }

    public String getActivePostOwner() {
        return activePostOwner;
    }

    private void rebuildActiveRecentQueueForOwner(String owner) {
        recentlyAddedQueue.clear();
        Queue<Post> savedOwnerQueue = perUserRecentQueues.get(owner.toLowerCase());
        if (savedOwnerQueue != null) {
            for (Post p : savedOwnerQueue) {
                recentlyAddedQueue.offer(p.copy());
            }
        }
    }

}
