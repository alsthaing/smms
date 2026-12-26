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

}
