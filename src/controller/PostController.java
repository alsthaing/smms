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

}
