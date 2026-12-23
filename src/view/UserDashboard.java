package view;

import controller.PostController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.Platform;
import model.Post;
import model.User;
import view.HomeScreen.NavTarget;

/**
 * Non-Admin User Social Media Management Workspace ({@code USER} role).
 *
 * <p>
 * Redesigned with the Midnight Navy sidebar, Gold active nav pill, FIFO
 * progress segments,
 * clean white header bars, vibrant Post Management table, standalone Search
 * &amp; Sort Studio,
 * and 3x2 brand-banner Platform Guide cards.
 * </p>
 */
public class UserDashboard extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String CARD_HOME = "HOME";
    private static final String CARD_POSTS = "POSTS";
    private static final String CARD_SEARCH_SORT = "SEARCH_SORT";
    private static final String CARD_PLATFORMS = "PLATFORMS";

    private final PostController controller;
    private final User loggedInUser;
    private final Runnable changeListener = this::refreshAllViews;

    private CardLayout cardLayout;
    private JPanel cardContainer;
    private GoldSidebarNavButton navHomeBtn;
    private GoldSidebarNavButton navPostsBtn;
    private GoldSidebarNavButton navSearchSortBtn;
    private GoldSidebarNavButton navPlatformsBtn;

    private HomeScreen homeScreen;
    private SearchSortPanel searchSortPanel;

    // Post Management Page
    private DefaultTableModel postTableModel;
    private JTable postTable;
    private JButton undoButton;
    private JLabel postInventorySummaryLabel;
    private JLabel postShowingCountLabel;

    // Platform Guide Cards Page
    private JPanel platformCardsGrid;

    // Footer
    private JLabel footerStatusLabel;

    public UserDashboard(PostController controller, User loggedInUser) {
        super("Social Media Management System (SMMS) - Social Media Workspace (@"
                + loggedInUser.getUsername() + ")");
        this.controller = controller;
        this.loggedInUser = loggedInUser;

        this.controller.activateUserWorkspace(loggedInUser.getUsername());

        initializeUI();
        this.controller.addChangeListener(changeListener);
        refreshAllViews();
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

        cardLayout = new CardLayout();
        cardContainer = new JPanel(cardLayout);
        cardContainer.setBackground(UITheme.BG_CANVAS);

        homeScreen = new HomeScreen(controller, this::handleHomeShortcut);

        JPanel postManagementPage = buildPersonalPostManagementPage();
        searchSortPanel = new SearchSortPanel(controller);
        JPanel platformsGuidePage = buildSupportedPlatformsCardPage();

        cardContainer.add(homeScreen, CARD_HOME);
        cardContainer.add(postManagementPage, CARD_POSTS);
        cardContainer.add(searchSortPanel, CARD_SEARCH_SORT);
        cardContainer.add(platformsGuidePage, CARD_PLATFORMS);

        workspace.add(cardContainer, BorderLayout.CENTER);
        workspace.add(buildFooterBar(), BorderLayout.SOUTH);

        root.add(workspace, BorderLayout.CENTER);
        setContentPane(root);

        switchTab(CARD_HOME, navHomeBtn);
    }

    // =========================================================================
    // SIDEBAR (MIDNIGHT NAVY + GOLD ACTIVE PILL + FIFO SEGMENTS + AVATAR)
    // =========================================================================

}
