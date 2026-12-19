package controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import model.Platform;
import model.Post;
import model.PostRepository;
import model.PostRepository.SortAlgorithm;
import model.PostRepository.SortField;
import model.PostRepository.UserSortField;
import model.User;

/**
 * MVC Controller coordinating two strictly separated role domains:
 * <ul>
 * <li><b>Non-Admin User Domain ({@code USER}):</b> Full Social Media Post
 * Management
 * (Dashboard KPIs, Post CRUD, Undo {@code Stack<Post>}, Recent
 * {@code Queue<Post>},
 * Binary/Linear Search, and Insertion/Selection/Binary Sort) strictly isolated
 * to
 * the logged-in user's own {@code ownerUsername}.</li>
 * <li><b>Administrator Domain ({@code ADMIN}):</b> User Account Management
 * (User CRUD, Suspend/Activate, Undo {@code Stack<User>}, Recent
 * {@code Queue<User>},
 * User Search &amp; Sort) and Global Platform Management
 * ({@code LinkedList<Platform>}).</li>
 * </ul>
 */
public class PostController {

    private static final DateTimeFormatter STRICT_DATE_PARSER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final int MIN_ALLOWED_YEAR = 2020;
    private static final int MAX_ALLOWED_YEAR = 2035;

    /** Search modes for Non-Admin Social Media Post Search &amp; Sort. */
    public enum SearchMode {
        PARTIAL_TITLE_LINEAR("Partial Title (Linear Search)"),
        EXACT_TITLE_BINARY("Exact Title (Binary Search)"),
        DATE_BINARY("Exact Date YYYY-MM-DD (Binary Search)"),
        CAPTION_LINEAR("Caption Keyword (Linear Search)"),
        DATE_LINEAR("Scheduled Date YYYY-MM-DD (Linear Search)");

        private final String displayName;

        SearchMode(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    /** Sort criteria for Non-Admin Social Media Posts. */
    public enum SortOption {
        DATE_ASC("Scheduled Date (Ascending)", SortField.SCHEDULED_DATE, true),
        DATE_DESC("Scheduled Date (Descending)", SortField.SCHEDULED_DATE, false),
        ENGAGEMENT_DESC("Engagement Score (Descending)", SortField.ENGAGEMENT_SCORE, false),
        ENGAGEMENT_ASC("Engagement Score (Ascending)", SortField.ENGAGEMENT_SCORE, true),
        TITLE_ASC("Post Title (Ascending)", SortField.TITLE, true),
        TITLE_DESC("Post Title (Descending)", SortField.TITLE, false);

        private final String label;
        private final SortField field;
        private final boolean ascending;

        SortOption(String label, SortField field, boolean ascending) {
            this.label = label;
            this.field = field;
            this.ascending = ascending;
        }

        public String getLabel() {
            return label;
        }

        public SortField getField() {
            return field;
        }

        public boolean isAscending() {
            return ascending;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Search modes for Admin User Directory Search &amp; Sort. */
    public enum UserSearchMode {
        KEYWORD_LINEAR("Name / Username / Email (Linear Search)"),
        EXACT_USERNAME_BINARY("Exact Username (Binary Search)");

        private final String label;

        UserSearchMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Sort criteria for Admin User Directory Sorting. */
    public enum UserSortOption {
        USERNAME_ASC("Username (Ascending)", UserSortField.USERNAME, true),
        USERNAME_DESC("Username (Descending)", UserSortField.USERNAME, false),
        YEAR_ASC("Joined Year (Ascending)", UserSortField.JOINED_YEAR, true),
        YEAR_DESC("Joined Year (Descending)", UserSortField.JOINED_YEAR, false),
        POSTS_DESC("Owned Posts (Descending)", UserSortField.POST_COUNT, false),
        POSTS_ASC("Owned Posts (Ascending)", UserSortField.POST_COUNT, true),
        NAME_ASC("Full Name (Ascending)", UserSortField.FULL_NAME, true);

        private final String label;
        private final UserSortField field;
        private final boolean ascending;

        UserSortOption(String label, UserSortField field, boolean ascending) {
            this.label = label;
            this.field = field;
            this.ascending = ascending;
        }

        public String getLabel() {
            return label;
        }

        public UserSortField getField() {
            return field;
        }

        public boolean isAscending() {
            return ascending;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Outcome of a Non-Admin Post search/filter/sort request. */
    public static class QueryResult {
        private final ArrayList<Post> posts;
        private final String summaryMessage;
        private final boolean binarySearchNotFound;
        private final long elapsedMicros;

        public QueryResult(ArrayList<Post> posts, String summaryMessage,
                boolean binarySearchNotFound, long elapsedMicros) {
            this.posts = posts;
            this.summaryMessage = summaryMessage;
            this.binarySearchNotFound = binarySearchNotFound;
            this.elapsedMicros = elapsedMicros;
        }

        public ArrayList<Post> getPosts() {
            return posts;
        }

        public String getSummaryMessage() {
            return summaryMessage;
        }

        public boolean isBinarySearchNotFound() {
            return binarySearchNotFound;
        }

        public long getElapsedMicros() {
            return elapsedMicros;
        }
    }

    /** Outcome of an Admin User search/filter/sort request. */
    public static class UserQueryResult {
        private final ArrayList<User> users;
        private final String summaryMessage;
        private final boolean binarySearchNotFound;
        private final long elapsedMicros;

        public UserQueryResult(ArrayList<User> users, String summaryMessage,
                boolean binarySearchNotFound, long elapsedMicros) {
            this.users = users;
            this.summaryMessage = summaryMessage;
            this.binarySearchNotFound = binarySearchNotFound;
            this.elapsedMicros = elapsedMicros;
        }

        public ArrayList<User> getUsers() {
            return users;
        }

        public String getSummaryMessage() {
            return summaryMessage;
        }

        public boolean isBinarySearchNotFound() {
            return binarySearchNotFound;
        }

        public long getElapsedMicros() {
            return elapsedMicros;
        }
    }

    public static class ValidationException extends Exception {
        private static final long serialVersionUID = 1L;

        public ValidationException(String message) {
            super(message);
        }
    }

    private final PostRepository repository;
    private final List<Runnable> changeListeners = new ArrayList<>();

    public PostController(PostRepository repository) {
        this.repository = repository;
    }

    public void addChangeListener(Runnable listener) {
        if (listener != null && !changeListeners.contains(listener)) {
            changeListeners.add(listener);
        }
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    private void notifyListeners() {
        List<Runnable> snapshot = new ArrayList<>(changeListeners);
        for (Runnable listener : snapshot) {
            listener.run();
        }
    }

    public String consumeStartupWarning() {
        return repository.consumeLastLoadWarning();
    }

    /**
     * Switches the active isolated post workspace to the specified Non-Admin
     * username.
     *
     * @param username Authenticated Non-Admin username
     */
    public void activateUserWorkspace(String username) {
        repository.setActivePostOwner(username);
        notifyListeners();
    }

    public String getActiveWorkspaceUsername() {
        return repository.getActivePostOwner();
    }

    // =========================================================================
    // AUTHENTICATION & PUBLIC REGISTRATION
    // =========================================================================

    public User authenticate(String rawUsername, String rawPassword) throws ValidationException {
        String username = rawUsername != null ? rawUsername.trim() : "";
        String password = rawPassword != null ? rawPassword.trim() : "";

        if (username.isEmpty() || password.isEmpty()) {
            throw new ValidationException("Please enter both Username and Password before signing in.");
        }

        User matched = repository.authenticateUser(username, password);
        if (matched == null) {
            throw new ValidationException(
                    "Invalid username or password.\n\n"
                            + "Admin (User Management):        admin / admin123\n"
                            + "User (Social Media Manager):    creator / user123");
        }

        if (!matched.isActive()) {
            throw new ValidationException(
                    "Account Suspended:\nYour account ('" + matched.getUsername()
                            + "') has been suspended by an Administrator.\nPlease contact your system administrator.");
        }

        if (!matched.isAdmin()) {
            repository.setActivePostOwner(matched.getUsername());
        }
        return matched;
    }

    /**
     * Self-service registration from LoginScreen: creates a brand-new Non-Admin
     * USER
     * account whose private post workspace starts completely empty (0 posts).
     */
    public User registerNewUser(String rawFullName,
            String rawUsername,
            String rawEmail,
            String rawPassword,
            String rawJoinedYear) throws ValidationException, IOException {
        User built = validateAndBuildUser(
                repository.previewNextUserId(),
                rawUsername,
                rawPassword,
                rawFullName,
                rawEmail,
                User.ROLE_USER,
                User.STATUS_ACTIVE,
                rawJoinedYear,
                true);
        repository.addUser(built);
        notifyListeners();
        return built;
    }

    // =========================================================================
    // ADMIN DOMAIN: USER ACCOUNT MANAGEMENT CRUD, UNDO & SEARCH/SORT
    // =========================================================================

    public String previewNextUserId() {
        return repository.previewNextUserId();
    }

    public ArrayList<User> getAllUsers() {
        return repository.getAllUsers();
    }

    public User getUserById(String userId) {
        return repository.findUserById(userId);
    }

    public ArrayList<User> getRecentUsersQueue() {
        return repository.getRecentUsersQueueSnapshot();
    }

    public int getTotalUsersCount() {
        return repository.getTotalUsersCount();
    }

    public int getNonAdminUsersCount() {
        return repository.getNonAdminUsersCount();
    }

    public int getActiveUsersCount() {
        return repository.getActiveUsersCount();
    }

    public int getSuspendedUsersCount() {
        return repository.getSuspendedUsersCount();
    }

    public int getTotalSystemPostsCount() {
        return repository.getTotalSystemPostsCount();
    }

    public int countPostsByOwner(String username) {
        return repository.countPostsByOwner(username);
    }

    public Map<String, Integer> getGlobalPlatformDistribution() {
        return repository.getGlobalPlatformDistribution();
    }

    private User validateAndBuildUser(String userId,
            String rawUsername,
            String rawPassword,
            String rawFullName,
            String rawEmail,
            String rawRole,
            String rawStatus,
            String rawJoinedYear,
            boolean checkDuplicateUsername) throws ValidationException {
        if (rawFullName == null || rawFullName.trim().isEmpty()) {
            throw new ValidationException("Full Name cannot be empty.");
        }
        if (rawUsername == null || rawUsername.trim().isEmpty()) {
            throw new ValidationException("Username cannot be empty.");
        }
        String username = rawUsername.trim().toLowerCase();
        if (!username.matches("[a-z0-9_.-]{3,25}")) {
            throw new ValidationException(
                    "Username must be 3–25 characters using letters, numbers, dots, hyphens, or underscores.");
        }
        if (checkDuplicateUsername && repository.containsUsername(username)) {
            throw new ValidationException("Username '" + username + "' is already registered.");
        }
        if (rawPassword == null || rawPassword.trim().length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }

        String email = (rawEmail == null || rawEmail.trim().isEmpty())
                ? (username + "@smms.edu")
                : rawEmail.trim();
        if (!email.contains("@") || !email.contains(".")) {
            throw new ValidationException("Please enter a valid email address (e.g., user@domain.com).");
        }

        if (rawJoinedYear == null || rawJoinedYear.trim().isEmpty()) {
            throw new ValidationException("Joining Year is required (enter a 4-digit year such as 2026).");
        }
        final int joinedYear;
        try {
            joinedYear = Integer.parseInt(rawJoinedYear.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException(
                    "Invalid Year '" + rawJoinedYear.trim() + "': Characters are not permitted in the Year field.\n"
                            + "Please enter a valid 4-digit numeric year between 2000 and 2035 (e.g., 2026).");
        }
        if (joinedYear < 2000 || joinedYear > 2035) {
            throw new ValidationException("Joining Year must be between 2000 and 2035.");
        }

        String resolvedId = (userId == null || userId.trim().isEmpty())
                ? repository.previewNextUserId()
                : userId.trim();

        return new User(resolvedId, username, rawPassword.trim(), rawFullName.trim(),
                email, rawRole, rawStatus, joinedYear);
    }

    public User createUserByAdmin(String rawFullName,
            String rawUsername,
            String rawEmail,
            String rawPassword,
            String role,
            String status,
            String rawJoinedYear) throws ValidationException, IOException {
        User validated = validateAndBuildUser(
                repository.previewNextUserId(),
                rawUsername, rawPassword, rawFullName, rawEmail, role, status, rawJoinedYear, true);
        repository.addUser(validated);
        notifyListeners();
        return validated;
    }

    public User updateUserByAdmin(String userId,
            String rawFullName,
            String rawUsername,
            String rawEmail,
            String rawPassword,
            String role,
            String status,
            String rawJoinedYear,
            String currentAdminUsername) throws ValidationException, IOException {
        User existing = repository.findUserById(userId);
        if (existing == null) {
            throw new ValidationException("User account '" + userId + "' was not found.");
        }

        // Prevent active admin from accidentally suspending or demoting their own
        // logged-in account
        if (currentAdminUsername != null && existing.getUsername().equalsIgnoreCase(currentAdminUsername)) {
            if (User.STATUS_SUSPENDED.equalsIgnoreCase(status)) {
                throw new ValidationException("You cannot suspend your own currently signed-in Administrator account.");
            }
            if (!User.ROLE_ADMIN.equalsIgnoreCase(role)) {
                throw new ValidationException(
                        "You cannot remove ADMIN role from your own currently signed-in account.");
            }
        }

        boolean usernameChanged = !existing.getUsername()
                .equalsIgnoreCase(rawUsername != null ? rawUsername.trim() : "");
        User validated = validateAndBuildUser(
                userId,
                rawUsername, rawPassword, rawFullName, rawEmail, role, status, rawJoinedYear, usernameChanged);
        try {
            repository.updateUser(validated);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage());
        }
        notifyListeners();
        return validated;
    }

    public User toggleUserAccountStatus(String userId, String currentAdminUsername)
            throws ValidationException, IOException {
        User target = repository.findUserById(userId);
        if (target == null) {
            throw new ValidationException("Selected user account was not found.");
        }
        if (currentAdminUsername != null && target.getUsername().equalsIgnoreCase(currentAdminUsername)) {
            throw new ValidationException("You cannot suspend your own currently signed-in Administrator account.");
        }
        target.setStatus(target.isActive() ? User.STATUS_SUSPENDED : User.STATUS_ACTIVE);
        repository.updateUser(target);
        notifyListeners();
        return target;
    }

    public boolean deleteUserByAdmin(String userId, String currentAdminUsername)
            throws ValidationException, IOException {
        User target = repository.findUserById(userId);
        if (target == null) {
            return false;
        }
        if (currentAdminUsername != null && target.getUsername().equalsIgnoreCase(currentAdminUsername)) {
            throw new ValidationException("You cannot delete your own currently signed-in Administrator account.");
        }
        boolean deleted = repository.deleteUser(userId);
        if (deleted) {
            notifyListeners();
        }
        return deleted;
    }

    public boolean canUndoUserAction() {
        return repository.canUndoUserAction();
    }

    public String getUserUndoPreviewText() {
        return repository.getUserUndoPreviewText();
    }

    public String undoLastUserAction() throws IOException {
        String msg = repository.undoLastUserAction();
        if (msg != null) {
            notifyListeners();
        }
        return msg;
    }

    public UserQueryResult executeUserSearchFilterSort(UserSearchMode mode,
            String rawQuery,
            String roleFilter,
            String statusFilter,
            SortAlgorithm algorithm,
            UserSortOption sortOption) {
        long startNanos = System.nanoTime();
        String query = rawQuery != null ? rawQuery.trim() : "";
        ArrayList<User> working;
        StringBuilder summary = new StringBuilder();
        boolean binaryMiss = false;

        if (query.isEmpty()) {
            working = repository.getAllUsers();
            summary.append("All Accounts");
        } else if (mode == UserSearchMode.EXACT_USERNAME_BINARY) {
            User match = repository.binarySearchUserByUsername(query);
            working = new ArrayList<>();
            if (match != null) {
                working.add(match);
                summary.append("Binary Search (Username \"").append(query).append("\"): Found");
            } else {
                binaryMiss = true;
                summary.append("Binary Search (Username \"").append(query).append("\"): Not found");
            }
        } else {
            working = repository.linearSearchUsers(query);
            summary.append("Linear Search (\"").append(query).append("\")");
        }

        working = repository.filterUsers(working, roleFilter, statusFilter);
        if (roleFilter != null && !"All Roles".equalsIgnoreCase(roleFilter)) {
            summary.append(" - Role: ").append(roleFilter);
        }
        if (statusFilter != null && !"All Statuses".equalsIgnoreCase(statusFilter)) {
            summary.append(" - Status: ").append(statusFilter);
        }

        SortAlgorithm chosen = algorithm != null ? algorithm : SortAlgorithm.INSERTION_SORT;
        if (sortOption != null) {
            if (working.size() > 1) {
                working = repository.sortUsers(working, chosen, sortOption.getField(), sortOption.isAscending());
            }
            summary.append(" - ").append(chosen.getDisplayName()).append(": ").append(sortOption.getLabel());
        }

        long elapsedMicros = Math.max(1L, (System.nanoTime() - startNanos) / 1000L);
        summary.append(" (").append(working.size()).append(" account")
                .append(working.size() == 1 ? "" : "s")
                .append(" in ").append(elapsedMicros).append(" µs)");

        return new UserQueryResult(working, summary.toString(), binaryMiss, elapsedMicros);
    }

    // =========================================================================
    // NON-ADMIN USER DOMAIN: PERSONAL SOCIAL MEDIA POST MANAGEMENT
    // =========================================================================

    public LocalDate parseAndValidateDate(String rawDate) throws ValidationException {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            throw new ValidationException("Scheduled date is required (format: YYYY-MM-DD).");
        }
        String trimmed = rawDate.trim();
        final LocalDate parsed;
        try {
            parsed = LocalDate.parse(trimmed, STRICT_DATE_PARSER);
        } catch (DateTimeParseException ex) {
            throw new ValidationException(
                    "Invalid date '" + trimmed + "'. Please enter a valid calendar date in YYYY-MM-DD format (e.g., "
                            + LocalDate.now().format(Post.DATE_FORMATTER) + ").");
        }

        int year = parsed.getYear();
        if (year < MIN_ALLOWED_YEAR || year > MAX_ALLOWED_YEAR) {
            throw new ValidationException(
                    "Scheduled date year must be between " + MIN_ALLOWED_YEAR + " and " + MAX_ALLOWED_YEAR + ".");
        }
        return parsed;
    }

    public Post validateAndBuildPost(String postId,
            String rawTitle,
            String rawCaption,
            String platform,
            String contentType,
            String rawDate,
            String status,
            String rawEngagementScore) throws ValidationException {

        if (rawTitle == null || rawTitle.trim().isEmpty()) {
            throw new ValidationException("Post Title cannot be empty. Please enter a descriptive title.");
        }
        String title = rawTitle.trim();
        if (title.length() > 150) {
            throw new ValidationException("Post Title is too long (maximum 150 characters).");
        }

        if (rawCaption == null || rawCaption.trim().isEmpty()) {
            throw new ValidationException("Caption cannot be blank. Please write a post caption.");
        }
        String caption = rawCaption.trim();

        if (platform == null || platform.trim().isEmpty()) {
            throw new ValidationException("Please select a target social media platform.");
        }

        Platform platformMeta = findPlatformByName(platform.trim());
        if (platformMeta != null && caption.length() > platformMeta.getMaxCaptionLength()) {
            throw new ValidationException(
                    "Caption length (" + caption.length() + " characters) exceeds "
                            + platformMeta.getName() + "'s limit of " + platformMeta.getMaxCaptionLength()
                            + " characters.");
        }

        if (contentType == null || contentType.trim().isEmpty()) {
            throw new ValidationException("Please select a content type.");
        }

        if (status == null || status.trim().isEmpty()) {
            throw new ValidationException("Please select a post status (Draft, Scheduled, or Published).");
        }
        String cleanStatus = status.trim();

        LocalDate scheduledDate = parseAndValidateDate(rawDate);
        LocalDate today = LocalDate.now();

        if ("Scheduled".equalsIgnoreCase(cleanStatus) && scheduledDate.isBefore(today)) {
            throw new ValidationException(
                    "Invalid Scheduled Date: A post with status 'Scheduled' cannot be set to a past date ("
                            + scheduledDate.format(Post.DATE_FORMATTER) + "). Please choose today ("
                            + today.format(Post.DATE_FORMATTER)
                            + ") or a future date, or change status to 'Draft' or 'Published'.");
        }

        if ("Published".equalsIgnoreCase(cleanStatus) && scheduledDate.isAfter(today)) {
            throw new ValidationException(
                    "Invalid Publication Date: A post marked as 'Published' cannot have a future date ("
                            + scheduledDate.format(Post.DATE_FORMATTER)
                            + "). Please choose today or an earlier date, or change status to 'Scheduled'.");
        }

        if (rawEngagementScore == null || rawEngagementScore.trim().isEmpty()) {
            throw new ValidationException("Engagement Score is required (enter 0 if unrecorded).");
        }

        final int engagementScore;
        try {
            engagementScore = Integer.parseInt(rawEngagementScore.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException(
                    "Engagement Score must be a whole number (e.g., 0, 250, 1480). Invalid input: '"
                            + rawEngagementScore.trim() + "'.");
        }

        if (engagementScore < 0) {
            throw new ValidationException(
                    "Engagement Score cannot be negative (" + engagementScore
                            + "). Please enter 0 or a positive integer.");
        }

        String resolvedId = (postId == null || postId.trim().isEmpty())
                ? repository.previewNextPostId()
                : postId.trim();

        return new Post(
                resolvedId,
                title,
                caption,
                platform.trim(),
                contentType.trim(),
                scheduledDate,
                cleanStatus,
                engagementScore,
                repository.getActivePostOwner());
    }

    public String previewNextPostId() {
        return repository.previewNextPostId();
    }

    public ArrayList<Post> getAllPosts() {
        return repository.getAllPosts();
    }

    public Post getPostById(String postId) {
        return repository.findPostById(postId);
    }

    public Post createPost(String rawTitle,
            String rawCaption,
            String platform,
            String contentType,
            String rawDate,
            String status,
            String rawEngagementScore) throws ValidationException, IOException {
        Post validated = validateAndBuildPost(
                repository.previewNextPostId(),
                rawTitle, rawCaption, platform, contentType, rawDate, status, rawEngagementScore);
        repository.addPost(validated);
        notifyListeners();
        return validated;
    }

    public Post updateExistingPost(String postId,
            String rawTitle,
            String rawCaption,
            String platform,
            String contentType,
            String rawDate,
            String status,
            String rawEngagementScore) throws ValidationException, IOException {
        Post validated = validateAndBuildPost(
                postId,
                rawTitle, rawCaption, platform, contentType, rawDate, status, rawEngagementScore);
        boolean updated = repository.updatePost(validated);
        if (!updated) {
            throw new ValidationException("Post '" + postId + "' could not be found in your workspace.");
        }
        notifyListeners();
        return validated;
    }

    public boolean deletePost(String postId) throws IOException {
        boolean removed = repository.deletePost(postId);
        if (removed) {
            notifyListeners();
        }
        return removed;
    }

    public boolean canUndo() {
        return repository.canUndo();
    }

    public String getUndoPreviewText() {
        return repository.getUndoPreviewText();
    }

    public String undoLastAction() throws IOException {
        String summary = repository.undoLastAction();
        if (summary != null) {
            notifyListeners();
        }
        return summary;
    }

    public String refreshFromStorage() throws IOException {
        String warning = repository.reloadFromCsv();
        notifyListeners();
        return warning;
    }

    // =========================================================================
    // PLATFORM ACCESS & MANAGEMENT (LinkedList<Platform>)
    // =========================================================================

    public LinkedList<Platform> getPlatforms() {
        return repository.getPlatforms();
    }

    public String[] getPlatformNames() {
        return repository.getPlatformNames();
    }

    public Platform findPlatformByName(String name) {
        if (name == null) {
            return null;
        }
        for (Platform p : repository.getPlatforms()) {
            if (p.matchesName(name)) {
                return p;
            }
        }
        return null;
    }

    public int countPostsUsingPlatform(String platformName) {
        return repository.countPostsUsingPlatformGlobal(platformName);
    }

    public Platform addPlatform(String rawName, String rawCategory, String rawMaxLength)
            throws ValidationException, IOException {
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new ValidationException("Platform name cannot be empty.");
        }
        String cleanName = rawName.trim();
        if (cleanName.length() > 40) {
            throw new ValidationException("Platform name is too long (maximum 40 characters).");
        }
        if (repository.containsPlatformName(cleanName)) {
            throw new ValidationException(
                    "Duplicate platform rejected: '" + cleanName + "' already exists in the platform list.");
        }

        String cleanCategory = (rawCategory == null || rawCategory.trim().isEmpty())
                ? "Social Network"
                : rawCategory.trim();

        int maxCaptionLength = 2200;
        if (rawMaxLength != null && !rawMaxLength.trim().isEmpty()) {
            try {
                maxCaptionLength = Integer.parseInt(rawMaxLength.trim());
            } catch (NumberFormatException ex) {
                throw new ValidationException(
                        "Maximum caption length must be a valid positive integer (e.g., 280, 2200, 5000).");
            }
            if (maxCaptionLength < 20 || maxCaptionLength > 100000) {
                throw new ValidationException(
                        "Maximum caption length must be between 20 and 100,000 characters.");
            }
        }

        Platform created = new Platform(cleanName, cleanCategory, maxCaptionLength);
        try {
            repository.addPlatform(created);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage());
        }
        notifyListeners();
        return created;
    }

    public void removePlatform(String platformName) throws ValidationException, IOException {
        if (platformName == null || platformName.trim().isEmpty()) {
            throw new ValidationException("Please select a platform to remove.");
        }
        try {
            boolean removed = repository.removePlatform(platformName.trim());
            if (!removed) {
                throw new ValidationException("Platform '" + platformName + "' was not found.");
            }
        } catch (IllegalStateException ex) {
            throw new ValidationException(ex.getMessage());
        }
        notifyListeners();
    }

    // =========================================================================
    // NON-ADMIN USER POST SEARCH, FILTERING & MANUAL SORTING
    // =========================================================================

    public QueryResult executeSearchFilterSort(SearchMode mode,
            String rawQuery,
            String platformFilter,
            String statusFilter,
            SortAlgorithm sortAlgorithm,
            SortOption sortOption) throws ValidationException {
        long startNanos = System.nanoTime();
        String query = rawQuery != null ? rawQuery.trim() : "";
        ArrayList<Post> workingResults;
        StringBuilder summary = new StringBuilder();
        boolean binaryNotFound = false;

        if (query.isEmpty()) {
            workingResults = repository.getAllPosts();
            summary.append("My Posts");
        } else {
            switch (mode) {
                case EXACT_TITLE_BINARY:
                    Post exactMatch = repository.binarySearchByExactTitle(query);
                    workingResults = new ArrayList<>();
                    if (exactMatch != null) {
                        workingResults.add(exactMatch);
                        summary.append("Binary Search (Title): Match found");
                    } else {
                        binaryNotFound = true;
                        summary.append("Binary Search (Title): No exact match for \"").append(query).append("\"");
                    }
                    break;

                case DATE_BINARY:
                    LocalDate binaryDate = parseAndValidateDate(query);
                    workingResults = repository.binarySearchByDate(binaryDate);
                    if (workingResults.isEmpty()) {
                        binaryNotFound = true;
                        summary.append("Binary Search (Date ").append(binaryDate.format(Post.DATE_FORMATTER))
                                .append("): No match");
                    } else {
                        summary.append("Binary Search (Date ").append(binaryDate.format(Post.DATE_FORMATTER))
                                .append(")");
                    }
                    break;

                case PARTIAL_TITLE_LINEAR:
                    workingResults = repository.linearSearchByPartialTitle(query);
                    summary.append("Linear Search (Title \"").append(query).append("\")");
                    break;

                case CAPTION_LINEAR:
                    workingResults = repository.linearSearchByCaption(query);
                    summary.append("Linear Search (Caption \"").append(query).append("\")");
                    break;

                case DATE_LINEAR:
                    LocalDate searchDate = parseAndValidateDate(query);
                    workingResults = repository.linearSearchByDate(searchDate);
                    summary.append("Linear Search (Date ").append(searchDate.format(Post.DATE_FORMATTER)).append(")");
                    break;

                default:
                    workingResults = repository.getAllPosts();
                    break;
            }
        }

        boolean hasPlatformFilter = platformFilter != null
                && !"All Platforms".equalsIgnoreCase(platformFilter.trim())
                && !platformFilter.trim().isEmpty();
        boolean hasStatusFilter = statusFilter != null
                && !"All Statuses".equalsIgnoreCase(statusFilter.trim())
                && !statusFilter.trim().isEmpty();

        if (hasPlatformFilter || hasStatusFilter) {
            workingResults = repository.filterByPlatformAndStatus(workingResults, platformFilter, statusFilter);
            if (hasPlatformFilter) {
                summary.append(" - Platform: ").append(platformFilter);
            }
            if (hasStatusFilter) {
                summary.append(" - Status: ").append(statusFilter);
            }
        }

        SortAlgorithm chosenAlgo = sortAlgorithm != null ? sortAlgorithm : SortAlgorithm.INSERTION_SORT;
        if (sortOption != null) {
            if (workingResults.size() > 1) {
                workingResults = repository.sortPosts(
                        workingResults,
                        chosenAlgo,
                        sortOption.getField(),
                        sortOption.isAscending());
            }
            summary.append(" - ").append(chosenAlgo.getDisplayName()).append(": ").append(sortOption.getLabel());
        }

        long elapsedMicros = Math.max(1L, (System.nanoTime() - startNanos) / 1000L);
        summary.append(" (").append(workingResults.size()).append(" result")
                .append(workingResults.size() == 1 ? "" : "s")
                .append(" in ").append(elapsedMicros).append(" µs)");

        return new QueryResult(workingResults, summary.toString(), binaryNotFound, elapsedMicros);
    }

    // =========================================================================
    // NON-ADMIN USER PERSONAL DASHBOARD METRICS
    // =========================================================================

    public int getTotalPostsCount() {
        return repository.getTotalPostsCount();
    }

    public int getDraftPostsCount() {
        return repository.getCountByStatus("Draft");
    }

    public int getScheduledPostsCount() {
        return repository.getCountByStatus("Scheduled");
    }

    public int getPublishedPostsCount() {
        return repository.getCountByStatus("Published");
    }

    public int getScheduledThisWeekCount() {
        return repository.getScheduledThisWeekCount();
    }

    public int getPostsThisMonthCount() {
        return repository.getPostsThisMonthCount();
    }

    public long getTotalEngagementScore() {
        return repository.getTotalEngagementScore();
    }

    public Map<String, Integer> getPlatformDistribution() {
        return repository.getPlatformDistribution();
    }

    public ArrayList<Post> getRecentlyAddedQueuePosts() {
        return repository.getRecentlyAddedQueueSnapshot();
    }
}
