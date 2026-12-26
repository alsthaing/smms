import controller.PostController;
import controller.PostController.QueryResult;
import controller.PostController.SearchMode;
import controller.PostController.SortOption;
import controller.PostController.UserQueryResult;
import controller.PostController.UserSearchMode;
import controller.PostController.UserSortOption;
import controller.PostController.ValidationException;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import javax.swing.SwingUtilities;
import model.Post;
import model.PostRepository;
import model.PostRepository.SortAlgorithm;
import model.User;
import view.AdminDashboard;
import view.LoginScreen;
import view.UITheme;
import view.UserDashboard;

/**
 * Application entry point for the Social Media Management System (SMMS).
 * CS5003NI – Data Structure and Specialist Programming (Academic Year
 * 2026/2027).
 *
 * <h3>Strict Role Separation:</h3>
 * <ul>
 * <li><b>Non-Admin User ({@code USER})</b> &rarr; {@link UserDashboard}
 * (Performs Social Media Management on their own 100% isolated private
 * posts).</li>
 * <li><b>Administrator ({@code ADMIN})</b> &rarr; {@link AdminDashboard}
 * (Performs User Account Management &amp; Global Platform Governance).</li>
 * </ul>
 */
public class Main {

    public static void main(String[] args) {
        for (String arg : args) {
            if ("--self-test".equalsIgnoreCase(arg)) {
                runSelfTestSuite();
                return;
            }
        }

        SwingUtilities.invokeLater(() -> {
            UITheme.setupLookAndFeel();
            PostRepository repository = new PostRepository();
            PostController controller = new PostController(repository);
            LoginScreen loginScreen = new LoginScreen(controller);
            loginScreen.setVisible(true);
        });
    }

    private static void runSelfTestSuite() {
        System.out.println("======================================================================");
        System.out.println(" SMMS Automated Verification Suite (CS5003NI 2026/2027)");
        System.out.println("======================================================================");

        int passed = 0;
        int failed = 0;

        File tempDir = new File("build/test-tmp");
        File testPostsCsv = new File(tempDir, "posts_test.csv");
        File testPlatformsCsv = new File(tempDir, "platforms_test.csv");
        File testUsersCsv = new File(tempDir, "users_test.csv");
        deleteIfExists(testPostsCsv);
        deleteIfExists(testPlatformsCsv);
        deleteIfExists(testUsersCsv);

        try {
            PostRepository repo = new PostRepository(testPostsCsv, testPlatformsCsv, testUsersCsv);
            PostController controller = new PostController(repo);

            // 1. Verify Demo User ('creator') loads >= 5 sample posts AND Admin loads >= 5 user accounts
            User creatorUser = controller.authenticate("creator", "user123");
            int creatorInitialCount = controller.getTotalPostsCount();
            assertCondition(!creatorUser.isAdmin() && creatorInitialCount >= 5,
                    "Test 1: Demo User (@creator) loads " + creatorInitialCount + " sample posts");

            User adminUser = controller.authenticate("admin", "admin123");
            assertCondition(adminUser.isAdmin() && controller.getTotalUsersCount() >= 5,
                    "Test 2: Admin Console (@admin) loads " + controller.getTotalUsersCount() + " user accounts");
            passed++;

            // 2. STRICT MULTI-USER DATA ISOLATION TEST
            User brandNewUser = controller.registerNewUser(
                    "Rohan Sharma", "rohan_new", "rohan@college.edu", "pass123", "2026");
            controller.activateUserWorkspace(brandNewUser.getUsername());

            assertCondition(controller.getTotalPostsCount() == 0
                    && controller.getAllPosts().isEmpty()
                    && controller.getRecentlyAddedQueuePosts().isEmpty()
                    && controller.getTotalEngagementScore() == 0
                    && !controller.canUndo(),
                    "Test 3a: Newly created user (@rohan_new) starts with 0 posts, 0 engagement, and empty Queue/Stack!");

            String futureDate = LocalDate.now().plusDays(3).format(Post.DATE_FORMATTER);
            Post rohanPost = controller.createPost(
                    "Rohan Exclusive Product Teaser",
                    "Private campaign post owned strictly by @rohan_new!",
                    "Instagram",
                    "Reel",
                    futureDate,
                    "Scheduled",
                    "0"
            );
            assertCondition(controller.getTotalPostsCount() == 1
                    && controller.getRecentlyAddedQueuePosts().size() == 1,
                    "Test 3b: @rohan_new now sees exactly 1 post in their private workspace");

            // Switch back to @creator and verify ZERO leakage in either direction
            controller.activateUserWorkspace("creator");
            assertCondition(controller.getTotalPostsCount() == creatorInitialCount
                    && controller.getPostById(rohanPost.getPostId()) == null,
                    "Test 3c: @creator still has exactly " + creatorInitialCount
                    + " posts and CANNOT see @rohan_new's post!");

            controller.activateUserWorkspace("rohan_new");
            assertCondition(controller.getTotalPostsCount() == 1
                    && controller.getPostById("PST-1001") == null,
                    "Test 3d: @rohan_new CANNOT see @creator's PST-1001 post!");
            passed++;

            // 3. ADMIN USER MANAGEMENT CRUD, SUSPEND/ACTIVATE, UNDO & USER SEARCH/SORT
            controller.toggleUserAccountStatus(brandNewUser.getUserId(), adminUser.getUsername());
            boolean suspendedLoginBlocked = false;
            try {
                controller.authenticate("rohan_new", "pass123");
            } catch (ValidationException expected) {
                suspendedLoginBlocked = true;
            }
            assertCondition(suspendedLoginBlocked,
                    "Test 4a: Admin suspended @rohan_new and login was immediately blocked");

            // Undo suspension via Admin Stack<User>
            controller.undoLastUserAction();
            User reactivated = controller.authenticate("rohan_new", "pass123");
            assertCondition(reactivated != null && reactivated.isActive(),
                    "Test 4b: Admin Undo Stack<User> restored @rohan_new's Active status");

            // Admin User Binary Search & Manual User Sorting
            UserQueryResult userBinHit = controller.executeUserSearchFilterSort(
                    UserSearchMode.EXACT_USERNAME_BINARY, "rohan_new",
                    "All Roles", "All Statuses", SortAlgorithm.SELECTION_SORT, null);
            UserQueryResult userSorted = controller.executeUserSearchFilterSort(
                    UserSearchMode.KEYWORD_LINEAR, "",
                    "All Roles", "All Statuses", SortAlgorithm.INSERTION_SORT, UserSortOption.POSTS_DESC);
            assertCondition(userBinHit.getUsers().size() == 1
                    && userSorted.getUsers().size() >= 5,
                    "Test 4c: Admin User Binary Search & manual User Sorting work accurately");
            passed++;

            // 4. NON-ADMIN SOCIAL MEDIA POST CRUD, UNDO, BINARY/LINEAR SEARCH & INSERTION/SELECTION/BINARY SORT
            controller.activateUserWorkspace("creator");
            Post added = controller.createPost(
                    "AI Study Group Kickoff",
                    "Join our \"Hands-On Java\" session, bring laptops, notes, and snacks!",
                    "Instagram", "Carousel", futureDate, "Scheduled", "0");
            String pastDate = LocalDate.now().minusDays(1).format(Post.DATE_FORMATTER);
            controller.updateExistingPost(
                    added.getPostId(),
                    "AI Study Group Kickoff — Recap",
                    "Amazing turnout at yesterday's \"Hands-On Java\" workshop!",
                    "LinkedIn", "Image Post", pastDate, "Published", "845");
            controller.deletePost(added.getPostId());
            controller.undoLastAction(); // Undo Delete
            controller.undoLastAction(); // Undo Edit
            controller.undoLastAction(); // Undo Add
            assertCondition(controller.getTotalPostsCount() == creatorInitialCount,
                    "Test 5: Non-Admin Post CRUD + multi-step LIFO Stack<Post> Undo verified");
            passed++;

            for (SortAlgorithm algo : SortAlgorithm.values()) {
                QueryResult sortedEng = controller.executeSearchFilterSort(
                        SearchMode.PARTIAL_TITLE_LINEAR, "", "All Platforms", "All Statuses",
                        algo, SortOption.ENGAGEMENT_DESC);
                ArrayList<Post> list = sortedEng.getPosts();
                for (int i = 1; i < list.size(); i++) {
                    assertCondition(list.get(i - 1).getEngagementScore() >= list.get(i).getEngagementScore(),
                            "Sort check (" + algo.getDisplayName() + ")");
                }
            }
            System.out.println("[PASS] Test 6: Manual Insertion Sort, Selection Sort & Binary Sort verified on user posts");
            passed++;

            // 5. GUI Construction Test for LoginScreen, UserDashboard, and AdminDashboard
            if (!GraphicsEnvironment.isHeadless()) {
                UITheme.setupLookAndFeel();
                LoginScreen login = new LoginScreen(controller);
                UserDashboard userDash = new UserDashboard(controller, creatorUser);
                AdminDashboard adminDash = new AdminDashboard(controller, adminUser);
                assertCondition(login.getContentPane().getComponentCount() > 0
                        && userDash.getContentPane().getComponentCount() > 0
                        && adminDash.getContentPane().getComponentCount() > 0,
                        "Test 7: LoginScreen, Non-Admin UserDashboard, and Admin User-Management Console construct cleanly");
                login.dispose();
                userDash.dispose();
                adminDash.dispose();
            }
            passed++;

            // 6. CSV Restart Persistence Verification (Preserving per-user post isolation!)
            PostRepository restarted = new PostRepository(testPostsCsv, testPlatformsCsv, testUsersCsv);
            restarted.setActivePostOwner("rohan_new");
            int rohanReloadedCount = restarted.getTotalPostsCount();
            restarted.setActivePostOwner("creator");
            int creatorReloadedCount = restarted.getTotalPostsCount();
            assertCondition(rohanReloadedCount == 1 && creatorReloadedCount == creatorInitialCount,
                    "Test 8: Per-user isolated posts and user accounts persist accurately across CSV restarts");
            passed++;

        } catch (Exception ex) {
            failed++;
            System.err.println("[FAIL] Unexpected exception: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            deleteIfExists(testPostsCsv);
            deleteIfExists(testPlatformsCsv);
            deleteIfExists(testUsersCsv);
            deleteIfExists(tempDir);
        }

        System.out.println("----------------------------------------------------------------------");
        System.out.println(" Verification Result: " + passed + " test groups passed, " + failed + " failed.");
        System.out.println("======================================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void deleteIfExists(File f) {
        if (f != null && f.exists()) {
            f.delete();
        }
    }

    private static void assertCondition(boolean condition, String description) {
        if (!condition) {
            throw new IllegalStateException("Assertion failed -> " + description);
        }
        System.out.println("[PASS] " + description);
    }
}
