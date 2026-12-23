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

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY_DARK);
        sidebar.setPreferredSize(new Dimension(238, 800));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        // Top Brand + Navigation
        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        JPanel brandHeader = new JPanel(new BorderLayout(10, 0));
        brandHeader.setOpaque(false);
        brandHeader.setAlignmentX(LEFT_ALIGNMENT);
        brandHeader.setBorder(BorderFactory.createEmptyBorder(0, 6, 18, 4));
        brandHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

        JComponent logoIcon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.GOLD_PRIMARY);
                g2.fillRoundRect(0, 2, 30, 30, 8, 8);
                g2.setColor(UITheme.NAVY_DARK);
                g2.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("S", (30 - fm.stringWidth("S")) / 2, 2 + (30 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        logoIcon.setPreferredSize(new Dimension(32, 34));

        JPanel brandTextStack = new JPanel();
        brandTextStack.setOpaque(false);
        brandTextStack.setLayout(new BoxLayout(brandTextStack, BoxLayout.Y_AXIS));
        JLabel brandTitle = new JLabel("SMMS");
        brandTitle.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));
        brandTitle.setForeground(UITheme.GOLD_PRIMARY);
        JLabel roleSub = new JLabel("SOCIAL MEDIA MANAGER - USER");
        roleSub.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 9));
        roleSub.setForeground(new Color(148, 163, 184));
        brandTextStack.add(brandTitle);
        brandTextStack.add(roleSub);

        brandHeader.add(logoIcon, BorderLayout.WEST);
        brandHeader.add(brandTextStack, BorderLayout.CENTER);

        JLabel navSectionLbl = new JLabel("MY WORKSPACE (@" + loggedInUser.getUsername() + ")");
        navSectionLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        navSectionLbl.setForeground(new Color(100, 116, 139));
        navSectionLbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 10, 0));
        navSectionLbl.setAlignmentX(LEFT_ALIGNMENT);

        navHomeBtn = new GoldSidebarNavButton("Home Dashboard", GoldSidebarNavButton.IconType.HOME);
        navHomeBtn.addActionListener(e -> switchTab(CARD_HOME, navHomeBtn));

        navPostsBtn = new GoldSidebarNavButton("Post Management", GoldSidebarNavButton.IconType.POSTS);
        navPostsBtn.addActionListener(e -> switchTab(CARD_POSTS, navPostsBtn));

        navSearchSortBtn = new GoldSidebarNavButton("Search & Sort", GoldSidebarNavButton.IconType.SEARCH);
        navSearchSortBtn.addActionListener(e -> {
            switchTab(CARD_SEARCH_SORT, navSearchSortBtn);
            SwingUtilities.invokeLater(() -> searchSortPanel.focusSearchField());
        });

        navPlatformsBtn = new GoldSidebarNavButton("Platforms Guide", GoldSidebarNavButton.IconType.PLATFORMS);
        navPlatformsBtn.addActionListener(e -> switchTab(CARD_PLATFORMS, navPlatformsBtn));

        topStack.add(brandHeader);
        topStack.add(navSectionLbl);
        topStack.add(navHomeBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navPostsBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navSearchSortBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navPlatformsBtn);

        sidebar.add(topStack, BorderLayout.NORTH);

        // Bottom: User Profile + Sign Out
        JPanel bottomStack = new JPanel();
        bottomStack.setOpaque(false);
        bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));

        // User Profile Row
        JPanel userRow = new JPanel(new BorderLayout(10, 0));
        userRow.setOpaque(false);
        userRow.setAlignmentX(LEFT_ALIGNMENT);
        userRow.setBorder(BorderFactory.createEmptyBorder(14, 2, 12, 2));
        userRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel uName = new JLabel(loggedInUser.getFullName());
        uName.setFont(UITheme.FONT_BOLD);
        uName.setForeground(Color.WHITE);
        JLabel uHandle = new JLabel("(@" + loggedInUser.getUsername() + ")");
        uHandle.setFont(UITheme.FONT_SMALL);
        uHandle.setForeground(new Color(148, 163, 184));
        userText.add(uName);
        userText.add(uHandle);

        userRow.add(UITheme.createUserAvatar(loggedInUser.getFullName(), 34), BorderLayout.WEST);
        userRow.add(userText, BorderLayout.CENTER);

        // Dark Outline Sign Out Button
        JButton signOutBtn = new JButton("Sign Out") {
            private boolean hovered = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hovered ? UITheme.NAVY_HOVER : UITheme.NAVY_SURFACE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(UITheme.NAVY_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setFont(getFont());
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        signOutBtn.setFont(UITheme.FONT_BOLD);
        signOutBtn.setFocusPainted(false);
        signOutBtn.setBorderPainted(false);
        signOutBtn.setContentAreaFilled(false);
        signOutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        signOutBtn.setAlignmentX(LEFT_ALIGNMENT);
        signOutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        signOutBtn.setPreferredSize(new Dimension(210, 36));
        signOutBtn.addActionListener(e -> handleSignOut());

        bottomStack.add(userRow);
        bottomStack.add(signOutBtn);

        sidebar.add(bottomStack, BorderLayout.SOUTH);
        return sidebar;
    }

    // =========================================================================
    // PAGE 2: MY POST MANAGEMENT (IMAGE 4 DESIGN)
    // =========================================================================

    private JPanel buildPersonalPostManagementPage() {
        JPanel screen = new JPanel(new BorderLayout());
        screen.setBackground(UITheme.BG_CANVAS);

        // Clean White Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        JLabel screenTitle = new JLabel("My Post Management (@" + loggedInUser.getUsername() + ")");
        screenTitle.setFont(UITheme.FONT_TITLE);
        screenTitle.setForeground(UITheme.TEXT_PRIMARY);

        postInventorySummaryLabel = new JLabel(
                "Total: 0  -  Draft: 0  -  Scheduled: 0  -  Published: 0  -  This Month: 0");
        postInventorySummaryLabel.setFont(UITheme.FONT_SMALL);
        postInventorySummaryLabel.setForeground(UITheme.TEXT_SECONDARY);

        titleStack.add(screenTitle);
        titleStack.add(Box.createVerticalStrut(3));
        titleStack.add(postInventorySummaryLabel);

        topBar.add(titleStack, BorderLayout.CENTER);
        screen.add(topBar, BorderLayout.NORTH);

        // Main Padded Content Area
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        // Toolbar Row (Left CRUD Buttons | Right Undo & Refresh)
        JPanel actionBar = new JPanel(new BorderLayout());
        actionBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftActions.setOpaque(false);

        JButton addBtn = UITheme.createPrimaryButton("+ Add New Post");
        addBtn.setPreferredSize(new Dimension(142, 36));
        addBtn.addActionListener(e -> openAddPostDialog());

        JButton editBtn = UITheme.createOutlineButton("Edit");
        editBtn.setPreferredSize(new Dimension(84, 36));
        editBtn.addActionListener(e -> openEditSelectedPostDialog());

        JButton deleteBtn = UITheme.createDangerOutlineButton("Delete");
        deleteBtn.setPreferredSize(new Dimension(92, 36));
        deleteBtn.addActionListener(e -> deleteSelectedPost());

        JButton detailsBtn = UITheme.createOutlineButton("View Details");
        detailsBtn.setPreferredSize(new Dimension(118, 36));
        detailsBtn.addActionListener(e -> viewSelectedPostDetails());

        leftActions.add(addBtn);
        leftActions.add(editBtn);
        leftActions.add(deleteBtn);
        leftActions.add(detailsBtn);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        undoButton = UITheme.createOutlineButton("Undo Last Action");
        undoButton.setPreferredSize(new Dimension(148, 36));
        undoButton.addActionListener(e -> performUndoLastAction());

        JButton refreshBtn = UITheme.createOutlineButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(96, 36));
        refreshBtn.addActionListener(e -> performRefresh());

        rightActions.add(undoButton);
        rightActions.add(refreshBtn);

        actionBar.add(leftActions, BorderLayout.WEST);
        actionBar.add(rightActions, BorderLayout.EAST);
        body.add(actionBar, BorderLayout.NORTH);

        // Crisp White Table Card
        JPanel tableCard = UITheme.createCardPanel(6, 6, 10, 6);
        tableCard.setLayout(new BorderLayout());

        String[] columns = {
                "Post ID",
                "Post Title",
                "Caption",
                "Platform",
                "Content Type",
                "Scheduled Date",
                "Status",
                "Engagement Score"
        };

        postTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        postTable = new JTable(postTableModel);
        postTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UITheme.styleTable(postTable);

        postTable.getColumnModel().getColumn(0).setMinWidth(88);
        postTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        postTable.getColumnModel().getColumn(1).setPreferredWidth(170);
        postTable.getColumnModel().getColumn(2).setPreferredWidth(185);
        postTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        postTable.getColumnModel().getColumn(4).setPreferredWidth(128);
        postTable.getColumnModel().getColumn(5).setPreferredWidth(138);
        postTable.getColumnModel().getColumn(6).setPreferredWidth(105);
        postTable.getColumnModel().getColumn(7).setPreferredWidth(160);

        // Vibrant solid pills matching Image 4
        postTable.getColumnModel().getColumn(6).setCellRenderer(UITheme.createStatusBadgeRenderer(true));
        postTable.getColumnModel().getColumn(7).setCellRenderer(UITheme.createRightAlignedRenderer());

        postTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && postTable.getSelectedRow() >= 0) {
                    viewSelectedPostDetails();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(postTable);
        scroll.setColumnHeaderView(postTable.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CARD_WHITE);

        JPanel tableFooter = new JPanel(new BorderLayout());
        tableFooter.setBackground(UITheme.CARD_WHITE);
        tableFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(241, 245, 249)),
                BorderFactory.createEmptyBorder(10, 14, 4, 14)));
        postShowingCountLabel = new JLabel("Showing 0 items");
        postShowingCountLabel.setFont(UITheme.FONT_SMALL);
        postShowingCountLabel.setForeground(UITheme.TEXT_SECONDARY);
        tableFooter.add(postShowingCountLabel, BorderLayout.WEST);

        tableCard.add(scroll, BorderLayout.CENTER);
        tableCard.add(tableFooter, BorderLayout.SOUTH);

        body.add(tableCard, BorderLayout.CENTER);
        screen.add(body, BorderLayout.CENTER);
        return screen;
    }

    // =========================================================================
    // PAGE 4: SUPPORTED SOCIAL MEDIA PLATFORMS GUIDE (IMAGE 5 CARD GRID DESIGN)
    // =========================================================================

}
