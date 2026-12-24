package view;

import controller.PostController;
import controller.PostController.UserQueryResult;
import controller.PostController.UserSearchMode;
import controller.PostController.UserSortOption;
import controller.PostController.ValidationException;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.PostRepository.SortAlgorithm;
import model.User;

/**
 * System &amp; User Administration Console ({@code ADMIN} role).
 *
 * <p>
 * Uses the same modern dashboard architecture as the Creator Workspace,
 * styled with a distinct <b>Midnight Indigo &amp; Electric Violet</b>
 * governance theme
 * across all four Admin pages:
 * </p>
 * <ol>
 * <li><b>System Overview</b> — 6 Sparkline KPI cards, FIFO {@code Queue<User>}
 * recent accounts,
 * and Per-User Isolated Workspace Post Counts.</li>
 * <li><b>User Management</b> — Clean white header, live quick search, full User
 * CRUD,
 * Suspend/Activate access control, and LIFO {@code Stack<User>} Undo.</li>
 * <li><b>User Search &amp; Sort</b> — Separate standalone multi-algorithm
 * search &amp; sort studio
 * for User Accounts (Binary Search, Linear Search, Insertion/Selection/Binary
 * Sort).</li>
 * <li><b>Platform Management</b> — Global {@code LinkedList<Platform>}
 * configuration.</li>
 * </ol>
 */
public class AdminDashboard extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String CARD_OVERVIEW = "ADMIN_OVERVIEW";
    private static final String CARD_USERS = "USER_MANAGEMENT";
    private static final String CARD_USER_SEARCH = "USER_SEARCH_SORT";
    private static final String CARD_PLATFORMS = "PLATFORM_MANAGEMENT";

    private final PostController controller;
    private final User adminUser;
    private final Runnable changeListener = this::refreshAllViews;

    private CardLayout contentCardLayout;
    private JPanel contentCardContainer;
    private VioletSidebarNavButton navOverviewBtn;
    private VioletSidebarNavButton navUsersBtn;
    private VioletSidebarNavButton navUserSearchBtn;
    private VioletSidebarNavButton navPlatformsBtn;

    // Page 1: Admin Overview Components
    private JLabel kpiTotalUsers;
    private JLabel kpiCreatorUsers;
    private JLabel kpiActiveUsers;
    private JLabel kpiSuspendedUsers;
    private JLabel kpiGlobalPlatforms;
    private JLabel kpiSystemPosts;
    private JLabel kpiSystemPostsBadge;
    private JPanel recentUsersQueueContainer;
    private JPanel perUserIsolationBarsContainer;

    // Page 2: User Management CRUD Components
    private DefaultTableModel userTableModel;
    private JTable userTable;
    private JButton userUndoBtn;
    private JLabel userDirectorySummaryLabel;
    private JLabel userShowingCountLabel;

    // Page 3: Standalone User Search & Sort Components
    private JComboBox<UserSearchMode> userSearchModeCombo;
    private JTextField userSearchQueryField;
    private JComboBox<String> roleFilterCombo;
    private JComboBox<String> accountStatusFilterCombo;
    private JComboBox<SortAlgorithm> userSortAlgoCombo;
    private JComboBox<UserSortOption> userSortOptionCombo;
    private UserSortOption activeUserSortOption = null;
    private JLabel userQueryStatusLabel;
    private DefaultTableModel userSearchTableModel;
    private JTable userSearchTable;

    // Page 4: Global Platform Management
    private PlatformManagementPanel platformManagementPanel;

    // Footer
    private JLabel footerStatusLabel;

    public AdminDashboard(PostController controller, User adminUser) {
        super("Social Media Management System (SMMS) - Administration Console (@"
                + adminUser.getUsername() + ")");
        this.controller = controller;
        this.adminUser = adminUser;

        initializeUI();
        controller.addChangeListener(changeListener);
        refreshAllViews();

        String startupWarning = controller.consumeStartupWarning();
        if (startupWarning != null && !startupWarning.isEmpty()) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    this,
                    startupWarning,
                    "CSV Data Recovery Notice",
                    JOptionPane.WARNING_MESSAGE));
        }
    }

    private void initializeUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_CANVAS);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(UITheme.BG_CANVAS);

        contentCardLayout = new CardLayout();
        contentCardContainer = new JPanel(contentCardLayout);
        contentCardContainer.setBackground(UITheme.BG_CANVAS);

        contentCardContainer.add(buildAdminOverviewPage(), CARD_OVERVIEW);
        contentCardContainer.add(buildUserManagementCrudPage(), CARD_USERS);
        contentCardContainer.add(buildStandaloneUserSearchSortPage(), CARD_USER_SEARCH);
        platformManagementPanel = new PlatformManagementPanel(controller);
        contentCardContainer.add(platformManagementPanel, CARD_PLATFORMS);

        workspace.add(contentCardContainer, BorderLayout.CENTER);
        workspace.add(buildFooterStatusBar(), BorderLayout.SOUTH);

        root.add(workspace, BorderLayout.CENTER);
        setContentPane(root);

        switchActiveTab(CARD_OVERVIEW, navOverviewBtn);
    }

    // =========================================================================
    // ADMIN SIDEBAR (MIDNIGHT INDIGO + VIOLET ACTIVE PILL + FIFO BAR)
    // =========================================================================

}
