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

    private Queue<Post> getOrCreateOwnerQueue(String owner) {
        String key = owner.trim().toLowerCase();
        Queue<Post> q = perUserRecentQueues.get(key);
        if (q == null) {
            q = new LinkedList<>();
            perUserRecentQueues.put(key, q);
        }
        return q;
    }

    // =========================================================================
    // 2. ADMIN USER MANAGEMENT (ArrayList<User>, Queue<User>, Stack<User>)
    // =========================================================================

    private void seedDefaultUsersInMemory() {
        users.clear();
        recentUsersQueue.clear();
        addSeededUser(new User("USR-1001", "admin", "admin123", "Alex Mercer",
                "alex.admin@smms.edu", User.ROLE_ADMIN, User.STATUS_ACTIVE, 2024));
        addSeededUser(new User("USR-1002", "creator", "user123", "Maya Gurung",
                "maya.creator@smms.edu", User.ROLE_USER, User.STATUS_ACTIVE, 2025));
        addSeededUser(new User("USR-1003", "tech_society", "tech123", "Computing Society Media",
                "media@techsociety.edu", User.ROLE_USER, User.STATUS_ACTIVE, 2025));
        addSeededUser(new User("USR-1004", "cafe_nepal", "cafe123", "Himalayan Artisan Cafe",
                "hello@cafenepal.com", User.ROLE_USER, User.STATUS_ACTIVE, 2026));
        addSeededUser(new User("USR-1005", "music_club", "music123", "Campus Acoustic Club",
                "events@musicclub.edu", User.ROLE_USER, User.STATUS_SUSPENDED, 2026));
        updateNextUserIdSequence();
    }

    private void addSeededUser(User user) {
        users.add(user);
        enqueueRecentUser(user);
    }

    private void enqueueRecentUser(User user) {
        recentUsersQueue.offer(user.copy());
        while (recentUsersQueue.size() > MAX_RECENT_QUEUE_SIZE) {
            recentUsersQueue.poll();
        }
    }

    private void syncRecentUsersQueue() {
        int size = recentUsersQueue.size();
        for (int i = 0; i < size; i++) {
            User queued = recentUsersQueue.poll();
            if (queued == null) {
                continue;
            }
            User latest = findInternalUserById(queued.getUserId());
            if (latest != null) {
                recentUsersQueue.offer(latest.copy());
            }
        }
    }

    private void loadOrSeedUsers(StringBuilder warnings) throws IOException {
        users.clear();
        recentUsersQueue.clear();
        if (!usersCsvFile.exists()) {
            seedDefaultUsersInMemory();
            saveUsersToCsv();
            return;
        }
        String content = new String(Files.readAllBytes(usersCsvFile.toPath()), StandardCharsets.UTF_8);
        if (content.trim().isEmpty()) {
            seedDefaultUsersInMemory();
            saveUsersToCsv();
            return;
        }

        List<List<String>> rows = parseCsvRecords(content);
        int corrupted = 0;
        for (int i = 0; i < rows.size(); i++) {
            List<String> cols = rows.get(i);
            if (cols.isEmpty() || (cols.size() == 1 && cols.get(0).trim().isEmpty())) {
                continue;
            }
            String firstCol = cols.get(0).trim();
            if (i == 0 && ("userId".equalsIgnoreCase(firstCol) || "username".equalsIgnoreCase(firstCol))) {
                continue;
            }
            try {
                if (cols.size() >= 8) {
                    String userId = cols.get(0).trim();
                    String username = cols.get(1).trim();
                    String password = cols.get(2);
                    String fullName = cols.get(3).trim();
                    String email = cols.get(4).trim();
                    String role = cols.get(5).trim();
                    String status = cols.get(6).trim();
                    int year = Integer.parseInt(cols.get(7).trim());
                    if (!username.isEmpty() && !containsUsername(username)) {
                        addSeededUser(new User(userId, username, password, fullName, email, role, status, year));
                    }
                } else if (cols.size() >= 5) {
                    // Backward compatibility with 5-column users.csv
                    String username = cols.get(0).trim();
                    String password = cols.get(1);
                    String fullName = cols.get(2).trim();
                    String role = cols.get(3).trim();
                    int year = Integer.parseInt(cols.get(4).trim());
                    if (!username.isEmpty() && !containsUsername(username)) {
                        String genId = String.format("USR-%04d", 1001 + users.size());
                        addSeededUser(new User(genId, username, password, fullName,
                                username + "@smms.edu", role, User.STATUS_ACTIVE, year));
                    }
                } else {
                    corrupted++;
                }
            } catch (NumberFormatException ex) {
                corrupted++;
            }
        }

        if (corrupted > 0) {
            warnings.append("Skipped ").append(corrupted).append(" malformed line(s) in users.csv. ");
        }
        if (users.isEmpty()) {
            seedDefaultUsersInMemory();
            saveUsersToCsv();
        }
        updateNextUserIdSequence();
    }

    private void updateNextUserIdSequence() {
        int maxSeen = 1000;
        for (User u : users) {
            int parsed = parseNumericId(u.getUserId());
            if (parsed > maxSeen) {
                maxSeen = parsed;
            }
        }
        if (maxSeen + 1 > nextUserIdSeq) {
            nextUserIdSeq = maxSeen + 1;
        }
    }

    public String previewNextUserId() {
        updateNextUserIdSequence();
        return String.format("USR-%04d", nextUserIdSeq);
    }

    public ArrayList<User> getAllUsers() {
        ArrayList<User> copy = new ArrayList<>(users.size());
        for (User u : users) {
            copy.add(u.copy());
        }
        return copy;
    }

    public ArrayList<User> getRecentUsersQueueSnapshot() {
        ArrayList<User> snapshot = new ArrayList<>(recentUsersQueue.size());
        for (User u : recentUsersQueue) {
            snapshot.add(u.copy());
        }
        return snapshot;
    }

    public User findUserById(String userId) {
        User internal = findInternalUserById(userId);
        return internal != null ? internal.copy() : null;
    }

    public User findUserByUsername(String username) {
        if (username == null) {
            return null;
        }
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) {
                return u.copy();
            }
        }
        return null;
    }

    private User findInternalUserById(String userId) {
        if (userId == null) {
            return null;
        }
        for (User u : users) {
            if (u.getUserId().equalsIgnoreCase(userId.trim())) {
                return u;
            }
        }
        return null;
    }

    public boolean containsUsername(String username) {
        return findUserByUsername(username) != null;
    }

    public User authenticateUser(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(username.trim())
                    && user.getPassword().equals(password)) {
                return user.copy();
            }
        }
        return null;
    }

    public void addUser(User newUser) throws IOException {
        if (newUser == null || newUser.getUsername().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (containsUsername(newUser.getUsername())) {
            throw new IllegalArgumentException("Username '" + newUser.getUsername() + "' is already taken.");
        }
        if (newUser.getUserId() == null || newUser.getUserId().isEmpty()
                || findInternalUserById(newUser.getUserId()) != null) {
            newUser.setUserId(previewNextUserId());
        }
        User stored = newUser.copy();
        users.add(stored);
        updateNextUserIdSequence();

        enqueueRecentUser(stored);

        userUndoStack.push(stored.copy());
        userUndoActionStack.push(UndoActionType.ADD);
        userUndoIndexStack.push(users.size() - 1);

        saveUsersToCsv();
    }

    public boolean updateUser(User updatedUser) throws IOException {
        for (int i = 0; i < users.size(); i++) {
            User existing = users.get(i);
            if (existing.getUserId().equalsIgnoreCase(updatedUser.getUserId())) {
                String oldUsername = existing.getUsername();
                String newUsername = updatedUser.getUsername();

                // Check username collision if username was changed
                if (!oldUsername.equalsIgnoreCase(newUsername) && containsUsername(newUsername)) {
                    throw new IllegalArgumentException("Username '" + newUsername + "' is already used by another account.");
                }

                userUndoStack.push(existing.copy());
                userUndoActionStack.push(UndoActionType.EDIT);
                userUndoIndexStack.push(i);

                existing.restoreFrom(updatedUser);

                // Keep post ownership aligned if username was renamed
                if (!oldUsername.equalsIgnoreCase(newUsername)) {
                    for (Post p : posts) {
                        if (p.isOwnedBy(oldUsername)) {
                            p.setOwnerUsername(newUsername);
                        }
                    }
                    savePostsToCsv();
                }

                syncRecentUsersQueue();
                saveUsersToCsv();
                return true;
            }
        }
        return false;
    }

    public boolean deleteUser(String userId) throws IOException {
        for (int i = 0; i < users.size(); i++) {
            User existing = users.get(i);
            if (existing.getUserId().equalsIgnoreCase(userId)) {
                userUndoStack.push(existing.copy());
                userUndoActionStack.push(UndoActionType.DELETE);
                userUndoIndexStack.push(i);

                users.remove(i);
                syncRecentUsersQueue();
                saveUsersToCsv();
                return true;
            }
        }
        return false;
    }

    public boolean canUndoUserAction() {
        return !userUndoStack.isEmpty();
    }

    public String getUserUndoPreviewText() {
        if (userUndoStack.isEmpty()) {
            return "Nothing to Undo";
        }
        User top = userUndoStack.peek();
        UndoActionType type = userUndoActionStack.peek();
        switch (type) {
            case ADD:
                return "Undo Add (" + top.getUsername() + ")";
            case EDIT:
                return "Undo Edit (" + top.getUsername() + ")";
            case DELETE:
                return "Undo Delete (" + top.getUsername() + ")";
            default:
                return "Undo Last Action";
        }
    }

    public String undoLastUserAction() throws IOException {
        if (userUndoStack.isEmpty()) {
            return null;
        }
        User snapshot = userUndoStack.pop();
        UndoActionType type = userUndoActionStack.pop();
        int idx = userUndoIndexStack.pop();

        String msg;
        switch (type) {
            case ADD:
                users.removeIf(u -> u.getUserId().equalsIgnoreCase(snapshot.getUserId()));
                syncRecentUsersQueue();
                msg = "Undid creation of user account '" + snapshot.getUsername() + "'.";
                break;
            case EDIT:
                User target = findInternalUserById(snapshot.getUserId());
                if (target != null) {
                    target.restoreFrom(snapshot);
                } else {
                    users.add(Math.max(0, Math.min(idx, users.size())), snapshot.copy());
                }
                syncRecentUsersQueue();
                msg = "Restored previous account state for '" + snapshot.getUsername() + "'.";
                break;
            case DELETE:
                users.add(Math.max(0, Math.min(idx, users.size())), snapshot.copy());
                enqueueRecentUser(snapshot);
                msg = "Restored deleted user account '" + snapshot.getUsername() + "'.";
                break;
            default:
                return null;
        }
        saveUsersToCsv();
        return msg;
    }

    /** Binary Search on Users by Exact Username (case-insensitive) after manual Insertion Sort. */
    public User binarySearchUserByUsername(String targetUsername) {
        if (targetUsername == null || targetUsername.trim().isEmpty() || users.isEmpty()) {
            return null;
        }
        String needle = targetUsername.trim();
        ArrayList<User> sorted = sortUsers(users, SortAlgorithm.INSERTION_SORT, UserSortField.USERNAME, true);

        int low = 0;
        int high = sorted.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            User midUser = sorted.get(mid);
            int cmp = midUser.getUsername().compareToIgnoreCase(needle);
            if (cmp == 0) {
                return midUser.copy();
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }

    /** Linear Search on Users by Full Name, Username, or Email substring. */
    public ArrayList<User> linearSearchUsers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllUsers();
        }
        String needle = keyword.trim().toLowerCase();
        ArrayList<User> matches = new ArrayList<>();
        for (User u : users) {
            if (u.getUsername().toLowerCase().contains(needle)
                    || u.getFullName().toLowerCase().contains(needle)
                    || u.getEmail().toLowerCase().contains(needle)) {
                matches.add(u.copy());
            }
        }
        return matches;
    }

    /** Filters Users by Role ("All Roles", "USER", "ADMIN") and Status ("All Statuses", "Active", "Suspended"). */
    public ArrayList<User> filterUsers(List<User> source, String roleFilter, String statusFilter) {
        ArrayList<User> filtered = new ArrayList<>();
        boolean checkRole = roleFilter != null && !roleFilter.trim().isEmpty()
                && !"All Roles".equalsIgnoreCase(roleFilter.trim());
        boolean checkStatus = statusFilter != null && !statusFilter.trim().isEmpty()
                && !"All Statuses".equalsIgnoreCase(statusFilter.trim());

        for (User u : source) {
            if (checkRole && !u.getRole().equalsIgnoreCase(roleFilter.trim())) {
                continue;
            }
            if (checkStatus && !u.getStatus().equalsIgnoreCase(statusFilter.trim())) {
                continue;
            }
            filtered.add(u.copy());
        }
        return filtered;
    }

    /** Manual Insertion Sort, Selection Sort, and Binary Sort for User Accounts. */
    public ArrayList<User> sortUsers(List<User> input, SortAlgorithm algorithm,
                                     UserSortField field, boolean ascending) {
        ArrayList<User> list = new ArrayList<>();
        if (input != null) {
            for (User u : input) {
                list.add(u.copy());
            }
        }
        int n = list.size();
        SortAlgorithm chosen = algorithm != null ? algorithm : SortAlgorithm.INSERTION_SORT;

        if (chosen == SortAlgorithm.SELECTION_SORT) {
            for (int i = 0; i < n - 1; i++) {
                int targetIdx = i;
                for (int j = i + 1; j < n; j++) {
                    int cmp = compareUsers(list.get(targetIdx), list.get(j), field);
                    if (ascending ? (cmp > 0) : (cmp < 0)) {
                        targetIdx = j;
                    }
                }
                if (targetIdx != i) {
                    User tmp = list.get(i);
                    list.set(i, list.get(targetIdx));
                    list.set(targetIdx, tmp);
                }
            }
        } else if (chosen == SortAlgorithm.BINARY_INSERTION_SORT) {
            for (int i = 1; i < n; i++) {
                User key = list.get(i);
                int low = 0;
                int high = i - 1;
                while (low <= high) {
                    int mid = low + (high - low) / 2;
                    int cmp = compareUsers(key, list.get(mid), field);
                    if (ascending ? (cmp < 0) : (cmp > 0)) {
                        high = mid - 1;
                    } else {
                        low = mid + 1;
                    }
                }
                for (int j = i - 1; j >= low; j--) {
                    list.set(j + 1, list.get(j));
                }
                list.set(low, key);
            }
        } else {
            // Manual Insertion Sort
            for (int i = 1; i < n; i++) {
                User key = list.get(i);
                int j = i - 1;
                while (j >= 0) {
                    int cmp = compareUsers(list.get(j), key, field);
                    if (ascending ? (cmp > 0) : (cmp < 0)) {
                        list.set(j + 1, list.get(j));
                        j--;
                    } else {
                        break;
                    }
                }
                list.set(j + 1, key);
            }
        }
        return list;
    }

    private int compareUsers(User a, User b, UserSortField field) {
        switch (field) {
            case JOINED_YEAR:
                int yrCmp = Integer.compare(a.getJoinedYear(), b.getJoinedYear());
                return yrCmp != 0 ? yrCmp : a.getUsername().compareToIgnoreCase(b.getUsername());
            case POST_COUNT:
                int pcCmp = Integer.compare(countPostsByOwner(a.getUsername()), countPostsByOwner(b.getUsername()));
                return pcCmp != 0 ? pcCmp : a.getUsername().compareToIgnoreCase(b.getUsername());
            case FULL_NAME:
                return a.getFullName().compareToIgnoreCase(b.getFullName());
            case USERNAME:
            default:
                return a.getUsername().compareToIgnoreCase(b.getUsername());
        }
    }

    public int countPostsByOwner(String username) {
        if (username == null) {
            return 0;
        }
        int count = 0;
        for (Post p : posts) {
            if (p.isOwnedBy(username)) {
                count++;
            }
        }
        return count;
    }

    public int getTotalUsersCount() {
        return users.size();
    }

    public int getNonAdminUsersCount() {
        int count = 0;
        for (User u : users) {
            if (!u.isAdmin()) {
                count++;
            }
        }
        return count;
    }

    public int getActiveUsersCount() {
        int count = 0;
        for (User u : users) {
            if (u.isActive()) {
                count++;
            }
        }
        return count;
    }

    public int getSuspendedUsersCount() {
        int count = 0;
        for (User u : users) {
            if (!u.isActive()) {
                count++;
            }
        }
        return count;
    }

    public int getTotalSystemPostsCount() {
        return posts.size();
    }

    public void saveUsersToCsv() throws IOException {
        ensureParentDirectory(usersCsvFile);
        try (BufferedWriter writer = Files.newBufferedWriter(usersCsvFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write(USERS_CSV_HEADER);
            writer.newLine();
            for (User u : users) {
                String line = String.join(",",
                        escapeCsvField(u.getUserId()),
                        escapeCsvField(u.getUsername()),
                        escapeCsvField(u.getPassword()),
                        escapeCsvField(u.getFullName()),
                        escapeCsvField(u.getEmail()),
                        escapeCsvField(u.getRole()),
                        escapeCsvField(u.getStatus()),
                        String.valueOf(u.getJoinedYear())
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    // =========================================================================
    // 3. PLATFORM MANAGEMENT (LinkedList<Platform>)
    // =========================================================================

    private void seedDefaultPlatformsInMemory() {
        platforms.clear();
        platforms.add(new Platform("Instagram", "Visual & Reels Network", 2200));
        platforms.add(new Platform("Facebook", "Community & Pages", 63206));
        platforms.add(new Platform("YouTube", "Video Streaming", 5000));
        platforms.add(new Platform("TikTok", "Short-Form Video", 2200));
        platforms.add(new Platform("X (Twitter)", "Microblogging & Threads", 280));
        platforms.add(new Platform("LinkedIn", "Professional Network", 3000));
    }

    private void loadOrSeedPlatforms(StringBuilder warnings) throws IOException {
        platforms.clear();
        if (!platformsCsvFile.exists()) {
            seedDefaultPlatformsInMemory();
            savePlatformsToCsv();
            return;
        }

        String content = new String(Files.readAllBytes(platformsCsvFile.toPath()), StandardCharsets.UTF_8);
        List<List<String>> rows = parseCsvRecords(content);
        int corruptedLines = 0;

        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.isEmpty() || (row.size() == 1 && row.get(0).trim().isEmpty())) {
                continue;
            }
            if (i == 0 && "name".equalsIgnoreCase(row.get(0).trim())) {
                continue;
            }
            if (row.get(0).trim().isEmpty()) {
                corruptedLines++;
                continue;
            }
            String name = row.get(0).trim();
            String category = row.size() >= 2 ? row.get(1).trim() : "Social Network";
            int maxLen = 2200;
            if (row.size() >= 3) {
                try {
                    maxLen = Integer.parseInt(row.get(2).trim());
                    if (maxLen <= 0) {
                        maxLen = 2200;
                    }
                } catch (NumberFormatException ex) {
                    maxLen = 2200;
                }
            }
            if (!containsPlatformName(name)) {
                platforms.add(new Platform(name, category, maxLen));
            }
        }

        if (corruptedLines > 0) {
            warnings.append("Skipped ").append(corruptedLines)
                    .append(" malformed line(s) in ").append(platformsCsvFile.getName()).append(". ");
        }

        if (platforms.isEmpty()) {
            seedDefaultPlatformsInMemory();
            savePlatformsToCsv();
        }
    }

    public LinkedList<Platform> getPlatforms() {
        return new LinkedList<>(platforms);
    }

    public String[] getPlatformNames() {
        String[] names = new String[platforms.size()];
        int idx = 0;
        for (Platform platform : platforms) {
            names[idx++] = platform.getName();
        }
        return names;
    }

    public boolean containsPlatformName(String platformName) {
        if (platformName == null || platformName.trim().isEmpty()) {
            return false;
        }
        for (Platform existing : platforms) {
            if (existing.matchesName(platformName)) {
                return true;
            }
        }
        return false;
    }

    public void addPlatform(Platform platform) throws IOException {
        if (platform == null || platform.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Platform name cannot be empty.");
        }
        if (containsPlatformName(platform.getName())) {
            throw new IllegalArgumentException(
                    "Platform '" + platform.getName().trim() + "' already exists.");
        }
        platforms.add(platform);
        savePlatformsToCsv();
    }

    public boolean removePlatform(String platformName) throws IOException {
        if (platformName == null || platformName.trim().isEmpty()) {
            return false;
        }
        if (platforms.size() <= 1) {
            throw new IllegalStateException(
                    "At least one social media platform must remain in the system.");
        }
        int usageCount = countPostsUsingPlatformGlobal(platformName);
        if (usageCount > 0) {
            throw new IllegalStateException(
                    "Cannot remove '" + platformName + "' because " + usageCount
                    + " post(s) across the system currently use this platform.");
        }

        Platform target = null;
        for (Platform p : platforms) {
            if (p.matchesName(platformName)) {
                target = p;
                break;
            }
        }
        if (target != null) {
            platforms.remove(target);
            savePlatformsToCsv();
            return true;
        }
        return false;
    }

    public int countPostsUsingPlatformGlobal(String platformName) {
        if (platformName == null) {
            return 0;
        }
        int count = 0;
        for (Post post : posts) {
            if (post.getPlatform().equalsIgnoreCase(platformName.trim())) {
                count++;
            }
        }
        return count;
    }

    // =========================================================================
    // 4. USER-ISOLATED POST CRUD, FIFO QUEUE<Post>, AND LIFO UNDO STACK<Post>
    // =========================================================================

    public String previewNextPostId() {
        updateNextPostIdSequence();
        return String.format("PST-%04d", nextPostIdSeq);
    }

    private void updateNextPostIdSequence() {
        int maxSeen = 1000;
        for (Post post : posts) {
            int parsed = parseNumericId(post.getPostId());
            if (parsed > maxSeen) {
                maxSeen = parsed;
            }
        }
        if (maxSeen + 1 > nextPostIdSeq) {
            nextPostIdSeq = maxSeen + 1;
        }
    }

    private int parseNumericId(String id) {
        if (id == null) {
            return -1;
        }
        String digits = id.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * Returns ONLY the posts owned by the currently active Non-Admin User ({@code activePostOwner}).
     */
    public ArrayList<Post> getAllPosts() {
        ArrayList<Post> ownerPosts = new ArrayList<>();
        for (Post post : posts) {
            if (post.isOwnedBy(activePostOwner)) {
                ownerPosts.add(post.copy());
            }
        }
        return ownerPosts;
    }

    /**
     * Finds a post by ID ONLY if owned by the currently active user.
     */
    public Post findPostById(String postId) {
        if (postId == null) {
            return null;
        }
        for (Post post : posts) {
            if (post.isOwnedBy(activePostOwner) && post.getPostId().equalsIgnoreCase(postId.trim())) {
                return post.copy();
            }
        }
        return null;
    }

    private void enqueueOwnerPost(Post addedPost) {
        String owner = addedPost.getOwnerUsername();
        Queue<Post> ownerQ = getOrCreateOwnerQueue(owner);
        ownerQ.offer(addedPost.copy());
        while (ownerQ.size() > MAX_RECENT_QUEUE_SIZE) {
            ownerQ.poll();
        }
        if (owner.equalsIgnoreCase(activePostOwner)) {
            rebuildActiveRecentQueueForOwner(activePostOwner);
        }
    }

    private void syncOwnerRecentQueue(String owner) {
        Queue<Post> ownerQ = getOrCreateOwnerQueue(owner);
        int currentSize = ownerQ.size();
        for (int i = 0; i < currentSize; i++) {
            Post queued = ownerQ.poll();
            if (queued == null) {
                continue;
            }
            Post latest = findInternalPostById(queued.getPostId());
            if (latest != null && latest.isOwnedBy(owner)) {
                ownerQ.offer(latest.copy());
            }
        }
        if (owner.equalsIgnoreCase(activePostOwner)) {
            rebuildActiveRecentQueueForOwner(activePostOwner);
        }
    }

    private Post findInternalPostById(String postId) {
        for (Post post : posts) {
            if (post.getPostId().equalsIgnoreCase(postId)) {
                return post;
            }
        }
        return null;
    }

    /**
     * Returns ONLY the active user's FIFO {@code Queue<Post>} snapshot (up to 5 recent posts).
     * Newly registered users have an empty queue until they create their own posts!
     */
    public ArrayList<Post> getRecentlyAddedQueueSnapshot() {
        ArrayList<Post> snapshot = new ArrayList<>(recentlyAddedQueue.size());
        for (Post queuedPost : recentlyAddedQueue) {
            snapshot.add(queuedPost.copy());
        }
        return snapshot;
    }

    public void addPost(Post post) throws IOException {
        if (post.getPostId() == null || post.getPostId().trim().isEmpty()
                || findInternalPostById(post.getPostId()) != null) {
            post.setPostId(previewNextPostId());
        }
        post.setOwnerUsername(activePostOwner);
        Post storedCopy = post.copy();
        posts.add(storedCopy);
        updateNextPostIdSequence();

        enqueueOwnerPost(storedCopy);

        undoStack.push(storedCopy.copy());
        undoActionTypeStack.push(UndoActionType.ADD);
        undoIndexStack.push(posts.size() - 1);

        if (!containsPlatformName(storedCopy.getPlatform())) {
            platforms.add(new Platform(storedCopy.getPlatform()));
            savePlatformsToCsv();
        }

        savePostsToCsv();
    }

    public boolean updatePost(Post updatedPost) throws IOException {
        for (int i = 0; i < posts.size(); i++) {
            Post existing = posts.get(i);
            if (existing.isOwnedBy(activePostOwner)
                    && existing.getPostId().equalsIgnoreCase(updatedPost.getPostId())) {
                updatedPost.setOwnerUsername(activePostOwner);
                undoStack.push(existing.copy());
                undoActionTypeStack.push(UndoActionType.EDIT);
                undoIndexStack.push(i);

                existing.restoreFrom(updatedPost);
                syncOwnerRecentQueue(activePostOwner);
                savePostsToCsv();
                return true;
            }
        }
        return false;
    }

    public boolean deletePost(String postId) throws IOException {
        for (int i = 0; i < posts.size(); i++) {
            Post existing = posts.get(i);
            if (existing.isOwnedBy(activePostOwner)
                    && existing.getPostId().equalsIgnoreCase(postId)) {
                undoStack.push(existing.copy());
                undoActionTypeStack.push(UndoActionType.DELETE);
                undoIndexStack.push(i);

                posts.remove(i);
                syncOwnerRecentQueue(activePostOwner);
                savePostsToCsv();
                return true;
            }
        }
        return false;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public String getUndoPreviewText() {
        if (undoStack.isEmpty()) {
            return "Nothing to Undo";
        }
        Post topPost = undoStack.peek();
        UndoActionType actionType = undoActionTypeStack.peek();
        switch (actionType) {
            case ADD:
                return "Undo Add (" + topPost.getPostId() + ")";
            case EDIT:
                return "Undo Edit (" + topPost.getPostId() + ")";
            case DELETE:
                return "Undo Delete (" + topPost.getPostId() + ")";
            default:
                return "Undo Last Action";
        }
    }

    public String undoLastAction() throws IOException {
        if (undoStack.isEmpty()) {
            return null;
        }

        Post snapshot = undoStack.pop();
        UndoActionType actionType = undoActionTypeStack.pop();
        int originalIndex = undoIndexStack.pop();

        String message;
        switch (actionType) {
            case ADD:
                posts.removeIf(p -> p.isOwnedBy(activePostOwner)
                        && p.getPostId().equalsIgnoreCase(snapshot.getPostId()));
                refillOwnerQueueFromPosts(activePostOwner);
                message = "Undid addition of post " + snapshot.getPostId()
                        + " (\"" + snapshot.getTitle() + "\").";
                break;

            case EDIT:
                Post target = findInternalPostById(snapshot.getPostId());
                if (target != null && target.isOwnedBy(activePostOwner)) {
                    target.restoreFrom(snapshot);
                } else {
                    int insertIdx = Math.max(0, Math.min(originalIndex, posts.size()));
                    posts.add(insertIdx, snapshot.copy());
                }
                syncOwnerRecentQueue(activePostOwner);
                message = "Undid edit on post " + snapshot.getPostId()
                        + " (restored \"" + snapshot.getTitle() + "\").";
                break;

            case DELETE:
                int insertPos = Math.max(0, Math.min(originalIndex, posts.size()));
                posts.add(insertPos, snapshot.copy());
                refillOwnerQueueFromPosts(activePostOwner);
                message = "Restored deleted post " + snapshot.getPostId()
                        + " (\"" + snapshot.getTitle() + "\").";
                break;

            default:
                return null;
        }

        savePostsToCsv();
        return message;
    }

    private void refillOwnerQueueFromPosts(String owner) {
        Queue<Post> ownerQ = getOrCreateOwnerQueue(owner);
        ownerQ.clear();
        ArrayList<Post> ownerPosts = new ArrayList<>();
        for (Post p : posts) {
            if (p.isOwnedBy(owner)) {
                ownerPosts.add(p);
            }
        }
        int start = Math.max(0, ownerPosts.size() - MAX_RECENT_QUEUE_SIZE);
        for (int i = start; i < ownerPosts.size(); i++) {
            ownerQ.offer(ownerPosts.get(i).copy());
        }
        if (owner.equalsIgnoreCase(activePostOwner)) {
            rebuildActiveRecentQueueForOwner(activePostOwner);
        }
    }

    // =========================================================================
    // 5. USER-SCOPED SEARCH & MANUAL SORTING (INSERTION / SELECTION / BINARY)
    // =========================================================================

    public Post binarySearchByExactTitle(String targetTitle) {
        ArrayList<Post> ownerPosts = getAllPosts();
        if (targetTitle == null || targetTitle.trim().isEmpty() || ownerPosts.isEmpty()) {
            return null;
        }

        String normalizedTarget = targetTitle.trim();
        ArrayList<Post> sortedByTitle = insertionSort(ownerPosts, SortField.TITLE, true);

        int low = 0;
        int high = sortedByTitle.size() - 1;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            Post midPost = sortedByTitle.get(mid);
            String midTitle = midPost.getTitle() != null ? midPost.getTitle().trim() : "";
            int comparison = midTitle.compareToIgnoreCase(normalizedTarget);

            if (comparison == 0) {
                return midPost.copy();
            } else if (comparison < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }

    public ArrayList<Post> binarySearchByDate(LocalDate targetDate) {
        ArrayList<Post> results = new ArrayList<>();
        ArrayList<Post> ownerPosts = getAllPosts();
        if (targetDate == null || ownerPosts.isEmpty()) {
            return results;
        }

        ArrayList<Post> sortedByDate = insertionSort(ownerPosts, SortField.SCHEDULED_DATE, true);

        int low = 0;
        int high = sortedByDate.size() - 1;
        int foundIndex = -1;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            LocalDate midDate = sortedByDate.get(mid).getScheduledDate();
            int cmp = midDate.compareTo(targetDate);

            if (cmp == 0) {
                foundIndex = mid;
                break;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }

        if (foundIndex == -1) {
            return results;
        }

        int start = foundIndex;
        while (start > 0 && targetDate.equals(sortedByDate.get(start - 1).getScheduledDate())) {
            start--;
        }
        int end = foundIndex;
        while (end + 1 < sortedByDate.size() && targetDate.equals(sortedByDate.get(end + 1).getScheduledDate())) {
            end++;
        }
        for (int i = start; i <= end; i++) {
            results.add(sortedByDate.get(i).copy());
        }
        return results;
    }

    public ArrayList<Post> linearSearchByPartialTitle(String partialTitle) {
        ArrayList<Post> ownerPosts = getAllPosts();
        if (partialTitle == null || partialTitle.trim().isEmpty()) {
            return ownerPosts;
        }

        ArrayList<Post> matches = new ArrayList<>();
        String needle = partialTitle.trim().toLowerCase();
        for (int i = 0; i < ownerPosts.size(); i++) {
            Post current = ownerPosts.get(i);
            if (current.getTitle() != null && current.getTitle().toLowerCase().contains(needle)) {
                matches.add(current.copy());
            }
        }
        return matches;
    }

    public ArrayList<Post> linearSearchByCaption(String captionKeyword) {
        ArrayList<Post> ownerPosts = getAllPosts();
        if (captionKeyword == null || captionKeyword.trim().isEmpty()) {
            return ownerPosts;
        }

        ArrayList<Post> matches = new ArrayList<>();
        String needle = captionKeyword.trim().toLowerCase();
        for (int i = 0; i < ownerPosts.size(); i++) {
            Post current = ownerPosts.get(i);
            if (current.getCaption() != null && current.getCaption().toLowerCase().contains(needle)) {
                matches.add(current.copy());
            }
        }
        return matches;
    }

    public ArrayList<Post> linearSearchByDate(LocalDate targetDate) {
        ArrayList<Post> matches = new ArrayList<>();
        if (targetDate == null) {
            return matches;
        }
        ArrayList<Post> ownerPosts = getAllPosts();
        for (int i = 0; i < ownerPosts.size(); i++) {
            Post current = ownerPosts.get(i);
            if (targetDate.equals(current.getScheduledDate())) {
                matches.add(current.copy());
            }
        }
        return matches;
    }

    public ArrayList<Post> filterByPlatformAndStatus(List<Post> sourcePosts,
                                                     String platformFilter,
                                                     String statusFilter) {
        ArrayList<Post> filtered = new ArrayList<>();
        if (sourcePosts == null) {
            return filtered;
        }

        boolean filterPlatform = platformFilter != null
                && !platformFilter.trim().isEmpty()
                && !"All Platforms".equalsIgnoreCase(platformFilter.trim());

        boolean filterStatus = statusFilter != null
                && !statusFilter.trim().isEmpty()
                && !"All Statuses".equalsIgnoreCase(statusFilter.trim());

        for (int i = 0; i < sourcePosts.size(); i++) {
            Post post = sourcePosts.get(i);
            if (filterPlatform && !post.getPlatform().equalsIgnoreCase(platformFilter.trim())) {
                continue;
            }
            if (filterStatus && !post.getStatus().equalsIgnoreCase(statusFilter.trim())) {
                continue;
            }
            filtered.add(post.copy());
        }
        return filtered;
    }

    public ArrayList<Post> sortPosts(List<Post> inputList,
                                     SortAlgorithm algorithm,
                                     SortField field,
                                     boolean ascending) {
        SortAlgorithm chosen = algorithm != null ? algorithm : SortAlgorithm.INSERTION_SORT;
        switch (chosen) {
            case SELECTION_SORT:
                return selectionSort(inputList, field, ascending);
            case BINARY_INSERTION_SORT:
                return binaryInsertionSort(inputList, field, ascending);
            case INSERTION_SORT:
            default:
                return insertionSort(inputList, field, ascending);
        }
    }

    /** Manual Insertion Sort (No Collections.sort). */
    public ArrayList<Post> insertionSort(List<Post> inputList, SortField field, boolean ascending) {
        ArrayList<Post> list = copyPostList(inputList);
        int n = list.size();

        for (int i = 1; i < n; i++) {
            Post key = list.get(i);
            int j = i - 1;
            while (j >= 0 && shouldSwapOrder(list.get(j), key, field, ascending)) {
                list.set(j + 1, list.get(j));
                j--;
            }
            list.set(j + 1, key);
        }
        return list;
    }

    /** Manual Selection Sort (No Collections.sort). */
    public ArrayList<Post> selectionSort(List<Post> inputList, SortField field, boolean ascending) {
        ArrayList<Post> list = copyPostList(inputList);
        int n = list.size();

        for (int i = 0; i < n - 1; i++) {
            int targetIdx = i;
            for (int j = i + 1; j < n; j++) {
                if (shouldSwapOrder(list.get(targetIdx), list.get(j), field, ascending)) {
                    targetIdx = j;
                }
            }
            if (targetIdx != i) {
                Post temp = list.get(i);
                list.set(i, list.get(targetIdx));
                list.set(targetIdx, temp);
            }
        }
        return list;
    }

    /** Manual Binary Sort / Binary Insertion Sort (No Collections.sort). */
    public ArrayList<Post> binaryInsertionSort(List<Post> inputList, SortField field, boolean ascending) {
        ArrayList<Post> list = copyPostList(inputList);
        int n = list.size();

        for (int i = 1; i < n; i++) {
            Post key = list.get(i);
            int low = 0;
            int high = i - 1;
            while (low <= high) {
                int mid = low + (high - low) / 2;
                int cmp = comparePosts(key, list.get(mid), field);
                boolean keyGoesBeforeMid = ascending ? (cmp < 0) : (cmp > 0);
                if (keyGoesBeforeMid) {
                    high = mid - 1;
                } else {
                    low = mid + 1;
                }
            }
            int insertPos = low;
            for (int j = i - 1; j >= insertPos; j--) {
                list.set(j + 1, list.get(j));
            }
            list.set(insertPos, key);
        }
        return list;
    }

    private ArrayList<Post> copyPostList(List<Post> inputList) {
        ArrayList<Post> copy = new ArrayList<>();
        if (inputList == null) {
            return copy;
        }
        for (Post p : inputList) {
            copy.add(p.copy());
        }
        return copy;
    }

    private boolean shouldSwapOrder(Post current, Post candidate, SortField field, boolean ascending) {
        int cmp = comparePosts(current, candidate, field);
        return ascending ? (cmp > 0) : (cmp < 0);
    }

    private int comparePosts(Post a, Post b, SortField field) {
        switch (field) {
            case SCHEDULED_DATE:
                LocalDate dateA = a.getScheduledDate();
                LocalDate dateB = b.getScheduledDate();
                if (dateA == null && dateB == null) {
                    return 0;
                }
                if (dateA == null) {
                    return -1;
                }
                if (dateB == null) {
                    return 1;
                }
                int dateCmp = dateA.compareTo(dateB);
                return dateCmp != 0 ? dateCmp : a.getPostId().compareToIgnoreCase(b.getPostId());

            case ENGAGEMENT_SCORE:
                int scoreCmp = Integer.compare(a.getEngagementScore(), b.getEngagementScore());
                return scoreCmp != 0 ? scoreCmp : a.getPostId().compareToIgnoreCase(b.getPostId());

            case TITLE:
            default:
                String titleA = a.getTitle() != null ? a.getTitle().trim() : "";
                String titleB = b.getTitle() != null ? b.getTitle().trim() : "";
                return titleA.compareToIgnoreCase(titleB);
        }
    }

    // =========================================================================
    // 6. USER-ISOLATED DASHBOARD STATISTICS
    // =========================================================================

    public int getTotalPostsCount() {
        return countPostsByOwner(activePostOwner);
    }

    public int getCountByStatus(String status) {
        if (status == null) {
            return 0;
        }
        int count = 0;
        for (Post post : posts) {
            if (post.isOwnedBy(activePostOwner) && status.equalsIgnoreCase(post.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getScheduledThisWeekCount() {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        int count = 0;
        for (Post post : posts) {
            LocalDate date = post.getScheduledDate();
            if (post.isOwnedBy(activePostOwner)
                    && date != null
                    && "Scheduled".equalsIgnoreCase(post.getStatus())
                    && !date.isBefore(weekStart)
                    && !date.isAfter(weekEnd)) {
                count++;
            }
        }
        return count;
    }

    public int getPostsThisMonthCount() {
        YearMonth currentMonth = YearMonth.from(LocalDate.now());
        int count = 0;
        for (Post post : posts) {
            if (post.isOwnedBy(activePostOwner)
                    && post.getScheduledDate() != null
                    && YearMonth.from(post.getScheduledDate()).equals(currentMonth)) {
                count++;
            }
        }
        return count;
    }

    public long getTotalEngagementScore() {
        long sum = 0L;
        for (Post post : posts) {
            if (post.isOwnedBy(activePostOwner)) {
                sum += post.getEngagementScore();
            }
        }
        return sum;
    }

    public Map<String, Integer> getPlatformDistribution() {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (Platform platform : platforms) {
            distribution.put(platform.getName(), 0);
        }
        for (Post post : posts) {
            if (!post.isOwnedBy(activePostOwner)) {
                continue;
            }
            String platName = post.getPlatform();
            String matchedKey = null;
            for (String key : distribution.keySet()) {
                if (key.equalsIgnoreCase(platName)) {
                    matchedKey = key;
                    break;
                }
            }
            if (matchedKey != null) {
                distribution.put(matchedKey, distribution.get(matchedKey) + 1);
            } else {
                distribution.put(platName, 1);
            }
        }
        return distribution;
    }

    /** System-wide platform usage distribution across ALL users (shown on Admin Overview). */
    public Map<String, Integer> getGlobalPlatformDistribution() {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (Platform platform : platforms) {
            distribution.put(platform.getName(), 0);
        }
        for (Post post : posts) {
            String platName = post.getPlatform();
            String matchedKey = null;
            for (String key : distribution.keySet()) {
                if (key.equalsIgnoreCase(platName)) {
                    matchedKey = key;
                    break;
                }
            }
            if (matchedKey != null) {
                distribution.put(matchedKey, distribution.get(matchedKey) + 1);
            } else {
                distribution.put(platName, 1);
            }
        }
        return distribution;
    }

    // =========================================================================
    // 7. CSV PERSISTENCE
    // =========================================================================

    private void seedSamplePostsInMemory() {
        posts.clear();
        perUserRecentQueues.clear();
        recentlyAddedQueue.clear();

        LocalDate today = LocalDate.now();
        LocalDate weekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        ArrayList<Post> samples = new ArrayList<>();
        samples.add(new Post("PST-1001", "Spring Semester Society Welcome Reel",
                "Kickstarting the new semester with behind-the-scenes club highlights, committee intros, and free merch giveaways! Join us at Main Atrium, 2 PM.",
                "Instagram", "Reel", today.minusDays(5), "Published", 1480, "creator"));
        samples.add(new Post("PST-1002", "Campus Tech Hackathon Teaser",
                "48 hours, 120 student builders, and prizes worth £2,500. Registration closes Friday — tag your teammates below! \"Build boldly, ship fast.\"",
                "LinkedIn", "Carousel", weekMonday.plusDays(5), "Scheduled", 0, "creator"));
        samples.add(new Post("PST-1003", "5 Java Data Structures Explained in 60 Seconds",
                "Quick visual breakdown of ArrayList, LinkedList, Stack (LIFO), and Queue (FIFO) for CS5003NI revision week.",
                "TikTok", "Short Video", today.minusDays(2), "Published", 3290, "creator"));
        samples.add(new Post("PST-1004", "Small Business Artisan Coffee Launch",
                "New single-origin Nepalese pour-over menu drops this weekend! Show your student ID for 20% off any handcrafted espresso drink.",
                "Facebook", "Image Post", weekMonday.plusDays(6), "Scheduled", 0, "creator"));
        samples.add(new Post("PST-1005", "Full Desk Setup & Coding Workflow Tour",
                "Deep-dive 14-minute walkthrough covering dual-monitor productivity, Ant build automation, mechanical keyboards, and study focus habits.",
                "YouTube", "Long Video", today.minusDays(10), "Published", 4920, "creator"));
        samples.add(new Post("PST-1006", "Weekly Product Changelog Thread",
                "1/6 Shipped dark-navy analytics cards, faster binary search lookups, and CSV export improvements. Here is everything new this week:",
                "X (Twitter)", "Thread", today.plusDays(3), "Scheduled", 0, "creator"));
        samples.add(new Post("PST-1007", "Behind the Scenes Acoustic Rehearsal",
                "Drafting 24-hour story clips from the Music Society's unplugged evening session — awaiting final audio mix approval.",
                "Instagram", "Story", today.plusDays(7), "Draft", 0, "creator"));
        samples.add(new Post("PST-1008", "Graduate Internship Q&A Panel Highlights",
                "Key takeaways from alumni software engineers on technical interviews, portfolio projects, and clean MVC design.",
                "LinkedIn", "Image Post", today.plusDays(10), "Draft", 0, "creator"));

        for (Post sample : samples) {
            posts.add(sample);
            enqueueOwnerPost(sample);
        }
        updateNextPostIdSequence();
    }

    private void loadOrSeedPosts(StringBuilder warnings) throws IOException {
        posts.clear();
        perUserRecentQueues.clear();
        recentlyAddedQueue.clear();

        if (!postsCsvFile.exists()) {
            seedSamplePostsInMemory();
            savePostsToCsv();
            return;
        }

        String content;
        try {
            content = new String(Files.readAllBytes(postsCsvFile.toPath()), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            warnings.append("Could not read ").append(postsCsvFile.getName())
                    .append(" (").append(ex.getMessage()).append("). Loaded sample records. ");
            seedSamplePostsInMemory();
            return;
        }

        if (content.trim().isEmpty()) {
            seedSamplePostsInMemory();
            savePostsToCsv();
            return;
        }

        List<List<String>> rows = parseCsvRecords(content);
        int corruptedCount = 0;

        for (int i = 0; i < rows.size(); i++) {
            List<String> cols = rows.get(i);
            if (cols.isEmpty() || (cols.size() == 1 && cols.get(0).trim().isEmpty())) {
                continue;
            }
            if (i == 0 && "postId".equalsIgnoreCase(cols.get(0).trim())) {
                continue;
            }
            if (cols.size() < 8) {
                corruptedCount++;
                continue;
            }

            try {
                String postId = cols.get(0).trim();
                String title = cols.get(1).trim();
                String caption = cols.get(2);
                String platform = cols.get(3).trim();
                String contentType = cols.get(4).trim();
                LocalDate scheduledDate = LocalDate.parse(cols.get(5).trim(), Post.DATE_FORMATTER);
                String status = cols.get(6).trim();
                int engagementScore = Integer.parseInt(cols.get(7).trim());
                String ownerUsername = cols.size() >= 9 && !cols.get(8).trim().isEmpty()
                        ? cols.get(8).trim().toLowerCase()
                        : "creator";

                if (postId.isEmpty() || title.isEmpty() || platform.isEmpty()
                        || contentType.isEmpty() || status.isEmpty() || engagementScore < 0) {
                    corruptedCount++;
                    continue;
                }

                Post loadedPost = new Post(
                        postId, title, caption, platform, contentType,
                        scheduledDate, status, engagementScore, ownerUsername
                );
                posts.add(loadedPost);
                enqueueOwnerPost(loadedPost);

                if (!containsPlatformName(platform)) {
                    platforms.add(new Platform(platform));
                }
            } catch (DateTimeParseException | NumberFormatException ex) {
                corruptedCount++;
            }
        }

        if (corruptedCount > 0) {
            warnings.append("Detected and skipped ").append(corruptedCount)
                    .append(" corrupted record(s) in ").append(postsCsvFile.getName()).append(".");
        }

        if (posts.isEmpty() && corruptedCount > 0) {
            warnings.append(" Restored default sample posts so the application remains usable.");
            seedSamplePostsInMemory();
            savePostsToCsv();
        }

        updateNextPostIdSequence();
    }

    public String reloadFromCsv() throws IOException {
        StringBuilder warnings = new StringBuilder();
        loadOrSeedUsers(warnings);
        loadOrSeedPlatforms(warnings);
        loadOrSeedPosts(warnings);
        rebuildActiveRecentQueueForOwner(activePostOwner);
        return warnings.length() > 0 ? warnings.toString().trim() : null;
    }

    public void savePostsToCsv() throws IOException {
        ensureParentDirectory(postsCsvFile);
        try (BufferedWriter writer = Files.newBufferedWriter(postsCsvFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write(POSTS_CSV_HEADER);
            writer.newLine();
            for (Post post : posts) {
                String line = String.join(",",
                        escapeCsvField(post.getPostId()),
                        escapeCsvField(post.getTitle()),
                        escapeCsvField(post.getCaption()),
                        escapeCsvField(post.getPlatform()),
                        escapeCsvField(post.getContentType()),
                        escapeCsvField(post.getFormattedDate()),
                        escapeCsvField(post.getStatus()),
                        String.valueOf(post.getEngagementScore()),
                        escapeCsvField(post.getOwnerUsername())
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    public void savePlatformsToCsv() throws IOException {
        ensureParentDirectory(platformsCsvFile);
        try (BufferedWriter writer = Files.newBufferedWriter(platformsCsvFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write(PLATFORMS_CSV_HEADER);
            writer.newLine();
            for (Platform platform : platforms) {
                String line = String.join(",",
                        escapeCsvField(platform.getName()),
                        escapeCsvField(platform.getCategory()),
                        String.valueOf(platform.getMaxCaptionLength())
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    public static String escapeCsvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public static List<List<String>> parseCsvRecords(String csvContent) {
        List<List<String>> records = new ArrayList<>();
        if (csvContent == null || csvContent.isEmpty()) {
            return records;
        }

        List<String> currentRow = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;
        int length = csvContent.length();

        for (int i = 0; i < length; i++) {
            char ch = csvContent.charAt(i);

            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < length && csvContent.charAt(i + 1) == '"') {
                        currentField.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    currentField.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    currentRow.add(currentField.toString());
                    currentField.setLength(0);
                } else if (ch == '\r') {
                    if (i + 1 < length && csvContent.charAt(i + 1) == '\n') {
                        i++;
                    }
                    currentRow.add(currentField.toString());
                    currentField.setLength(0);
                    records.add(currentRow);
                    currentRow = new ArrayList<>();
                } else if (ch == '\n') {
                    currentRow.add(currentField.toString());
                    currentField.setLength(0);
                    records.add(currentRow);
                    currentRow = new ArrayList<>();
                } else {
                    currentField.append(ch);
                }
            }
        }

        if (currentField.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(currentField.toString());
            records.add(currentRow);
        }

        return records;
    }
}
