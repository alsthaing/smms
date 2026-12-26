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

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.ADMIN_SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(238, 800));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        // Brand Header with Violet Emblem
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
                g2.setColor(UITheme.ADMIN_VIOLET);
                g2.fillRoundRect(0, 2, 30, 30, 8, 8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("A", (30 - fm.stringWidth("A")) / 2, 2 + (30 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        logoIcon.setPreferredSize(new Dimension(32, 34));

        JPanel brandTextStack = new JPanel();
        brandTextStack.setOpaque(false);
        brandTextStack.setLayout(new BoxLayout(brandTextStack, BoxLayout.Y_AXIS));
        JLabel brandTitle = new JLabel("SMMS Admin");
        brandTitle.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));
        brandTitle.setForeground(UITheme.ADMIN_LAVENDER);
        JLabel roleSub = new JLabel("USER & SYSTEM GOVERNANCE");
        roleSub.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 9));
        roleSub.setForeground(new Color(148, 163, 184));
        brandTextStack.add(brandTitle);
        brandTextStack.add(roleSub);

        brandHeader.add(logoIcon, BorderLayout.WEST);
        brandHeader.add(brandTextStack, BorderLayout.CENTER);

        JLabel navSectionLbl = new JLabel("ADMINISTRATION CONSOLE");
        navSectionLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        navSectionLbl.setForeground(new Color(100, 116, 139));
        navSectionLbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 10, 0));
        navSectionLbl.setAlignmentX(LEFT_ALIGNMENT);

        navOverviewBtn = new VioletSidebarNavButton("System Overview", VioletSidebarNavButton.IconType.OVERVIEW);
        navOverviewBtn.addActionListener(e -> switchActiveTab(CARD_OVERVIEW, navOverviewBtn));

        navUsersBtn = new VioletSidebarNavButton("User Management", VioletSidebarNavButton.IconType.USERS);
        navUsersBtn.addActionListener(e -> switchActiveTab(CARD_USERS, navUsersBtn));

        navUserSearchBtn = new VioletSidebarNavButton("User Search & Sort", VioletSidebarNavButton.IconType.SEARCH);
        navUserSearchBtn.addActionListener(e -> {
            switchActiveTab(CARD_USER_SEARCH, navUserSearchBtn);
            SwingUtilities.invokeLater(() -> userSearchQueryField.requestFocusInWindow());
        });

        navPlatformsBtn = new VioletSidebarNavButton("Platform Management", VioletSidebarNavButton.IconType.PLATFORMS);
        navPlatformsBtn.addActionListener(e -> switchActiveTab(CARD_PLATFORMS, navPlatformsBtn));

        topStack.add(brandHeader);
        topStack.add(navSectionLbl);
        topStack.add(navOverviewBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navUsersBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navUserSearchBtn);
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(navPlatformsBtn);

        sidebar.add(topStack, BorderLayout.NORTH);

        // Bottom: Profile + Sign Out
        JPanel bottomStack = new JPanel();
        bottomStack.setOpaque(false);
        bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));

        // Admin Profile Row
        JPanel userRow = new JPanel(new BorderLayout(10, 0));
        userRow.setOpaque(false);
        userRow.setAlignmentX(LEFT_ALIGNMENT);
        userRow.setBorder(BorderFactory.createEmptyBorder(14, 2, 12, 2));
        userRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel uName = new JLabel(adminUser.getFullName());
        uName.setFont(UITheme.FONT_BOLD);
        uName.setForeground(Color.WHITE);
        JLabel uHandle = new JLabel("(@" + adminUser.getUsername() + ")");
        uHandle.setFont(UITheme.FONT_SMALL);
        uHandle.setForeground(new Color(148, 163, 184));
        userText.add(uName);
        userText.add(uHandle);

        userRow.add(UITheme.createUserAvatar(adminUser.getFullName(), 34, UITheme.ADMIN_LAVENDER), BorderLayout.WEST);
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
                g2.setColor(hovered ? UITheme.ADMIN_SIDEBAR_HOVER : UITheme.ADMIN_SIDEBAR_CARD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(UITheme.ADMIN_SIDEBAR_BORDER);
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
    // PAGE 1: SYSTEM & USER OVERVIEW (MATCHING MODERN SPARKLINE DASHBOARD)
    // =========================================================================

    private JPanel buildAdminOverviewPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.BG_CANVAS);

        // Clean White Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JLabel title = new JLabel("System & User Overview (@" + adminUser.getUsername() + ")");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightGroup.setOpaque(false);

        JButton createUserBtn = UITheme.createAdminPrimaryButton("+ Create User");
        createUserBtn.setPreferredSize(new Dimension(134, 36));
        createUserBtn.addActionListener(e -> openUserFormDialog(null));

        rightGroup.add(createUserBtn);

        topBar.add(title, BorderLayout.WEST);
        topBar.add(rightGroup, BorderLayout.EAST);
        page.add(topBar, BorderLayout.NORTH);

        // Main Padded Content Area
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // 6 KPI Cards in a single horizontal row
        JPanel kpiGrid = new JPanel(new GridLayout(1, 6, 14, 0));
        kpiGrid.setOpaque(false);

        kpiTotalUsers = new JLabel("0");
        kpiCreatorUsers = new JLabel("0");
        kpiActiveUsers = new JLabel("0");
        kpiSuspendedUsers = new JLabel("0");
        kpiGlobalPlatforms = new JLabel("0");
        kpiSystemPosts = new JLabel("0");
        kpiSystemPostsBadge = createSoftPillLabel("0", UITheme.ADMIN_VIOLET_SOFT, UITheme.ADMIN_VIOLET_TEXT);

        kpiGrid.add(createKpiCard("Total Users", kpiTotalUsers, null));
        kpiGrid.add(createKpiCard("Creators", kpiCreatorUsers, null));
        kpiGrid.add(createKpiCard("Active Accounts", kpiActiveUsers, null));
        kpiGrid.add(createKpiCard("Suspended", kpiSuspendedUsers, null));
        kpiGrid.add(createKpiCard("Global Platforms", kpiGlobalPlatforms, null));
        kpiGrid.add(createKpiCard("Stored User Posts", kpiSystemPosts, kpiSystemPostsBadge));

        body.add(kpiGrid, BorderLayout.NORTH);

        // Bottom 2-Column Split
        JPanel bottomSplit = new JPanel(new GridLayout(1, 2, 18, 0));
        bottomSplit.setOpaque(false);

        // Left: Recently Registered Users (Queue<User>)
        JPanel recentUsersCard = UITheme.createCardPanel(18, 20, 16, 20);
        recentUsersCard.setLayout(new BorderLayout(0, 12));

        JPanel ruHeader = new JPanel(new BorderLayout());
        ruHeader.setOpaque(false);
        JLabel ruTitle = new JLabel("Recently Registered Users");
        ruTitle.setFont(UITheme.FONT_SECTION);
        ruTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel viewAllLink = new JLabel("View All  →");
        viewAllLink.setFont(UITheme.FONT_BOLD);
        viewAllLink.setForeground(UITheme.ADMIN_VIOLET);
        viewAllLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        viewAllLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                switchActiveTab(CARD_USERS, navUsersBtn);
            }
        });
        ruHeader.add(ruTitle, BorderLayout.WEST);
        ruHeader.add(viewAllLink, BorderLayout.EAST);
        recentUsersCard.add(ruHeader, BorderLayout.NORTH);

        recentUsersQueueContainer = new ViewportWidthPanel();
        recentUsersQueueContainer.setBackground(UITheme.CARD_WHITE);
        recentUsersQueueContainer.setLayout(new BoxLayout(recentUsersQueueContainer, BoxLayout.Y_AXIS));
        JScrollPane ruScroll = new JScrollPane(recentUsersQueueContainer);
        ruScroll.setBorder(BorderFactory.createEmptyBorder());
        ruScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        ruScroll.getViewport().setBackground(UITheme.CARD_WHITE);
        recentUsersCard.add(ruScroll, BorderLayout.CENTER);

        // Right: Per-User Isolated Workspace Post Counts
        JPanel isolationCard = UITheme.createCardPanel(18, 20, 16, 20);
        isolationCard.setLayout(new BorderLayout(0, 14));
        JLabel isoTitle = new JLabel("Per-User Isolated Workspace Post Counts");
        isoTitle.setFont(UITheme.FONT_SECTION);
        isoTitle.setForeground(UITheme.TEXT_PRIMARY);
        isolationCard.add(isoTitle, BorderLayout.NORTH);

        perUserIsolationBarsContainer = new ViewportWidthPanel();
        perUserIsolationBarsContainer.setBackground(UITheme.CARD_WHITE);
        perUserIsolationBarsContainer.setLayout(new BoxLayout(perUserIsolationBarsContainer, BoxLayout.Y_AXIS));
        JScrollPane isoScroll = new JScrollPane(perUserIsolationBarsContainer);
        isoScroll.setBorder(BorderFactory.createEmptyBorder());
        isoScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        isoScroll.getViewport().setBackground(UITheme.CARD_WHITE);
        isolationCard.add(isoScroll, BorderLayout.CENTER);

        bottomSplit.add(recentUsersCard);
        bottomSplit.add(isolationCard);
        body.add(bottomSplit, BorderLayout.CENTER);

        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, JLabel extraBadge) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(UITheme.ADMIN_VIOLET);
                g2.fillRoundRect(0, 4, 4, getHeight() - 9, 4, 4);
                g2.setColor(UITheme.BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 14));
        card.setPreferredSize(new Dimension(160, 96));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UITheme.FONT_KPI_LABEL);
        titleLbl.setForeground(UITheme.TEXT_SECONDARY);
        titleLbl.setAlignmentX(LEFT_ALIGNMENT);

        JPanel valRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        valRow.setOpaque(false);
        valRow.setAlignmentX(LEFT_ALIGNMENT);
        valueLabel.setFont(UITheme.FONT_KPI_VALUE);
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);
        valRow.add(valueLabel);
        if (extraBadge != null) {
            valRow.add(Box.createHorizontalStrut(8));
            valRow.add(extraBadge);
        }

        content.add(titleLbl);
        content.add(Box.createVerticalStrut(10));
        content.add(valRow);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    // =========================================================================
    // PAGE 2: USER MANAGEMENT CRUD (MATCHING MODERN CLEAN TABLE DESIGN)
    // =========================================================================

    private JPanel buildUserManagementCrudPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.BG_CANVAS);

        // Clean White Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        JLabel screenTitle = new JLabel("User Account Management");
        screenTitle.setFont(UITheme.FONT_TITLE);
        screenTitle.setForeground(UITheme.TEXT_PRIMARY);

        userDirectorySummaryLabel = new JLabel("Total: 0  •  Creators: 0  •  Active: 0  •  Suspended: 0");
        userDirectorySummaryLabel.setFont(UITheme.FONT_SMALL);
        userDirectorySummaryLabel.setForeground(UITheme.TEXT_SECONDARY);

        titleStack.add(screenTitle);
        titleStack.add(Box.createVerticalStrut(3));
        titleStack.add(userDirectorySummaryLabel);

        topBar.add(titleStack, BorderLayout.CENTER);
        page.add(topBar, BorderLayout.NORTH);

        // Main Padded Content
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        // Action Toolbar
        JPanel actionBar = new JPanel(new BorderLayout());
        actionBar.setOpaque(false);

        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftBtns.setOpaque(false);

        JButton addBtn = UITheme.createAdminPrimaryButton("+ Create User");
        addBtn.setPreferredSize(new Dimension(134, 36));
        addBtn.addActionListener(e -> openUserFormDialog(null));

        JButton editBtn = UITheme.createOutlineButton("Edit User");
        editBtn.setPreferredSize(new Dimension(102, 36));
        editBtn.addActionListener(e -> editSelectedUser());

        JButton toggleStatusBtn = UITheme.createOutlineButton("Suspend / Activate");
        toggleStatusBtn.setPreferredSize(new Dimension(156, 36));
        toggleStatusBtn.addActionListener(e -> toggleSelectedUserStatus());

        JButton deleteBtn = UITheme.createDangerOutlineButton("Delete User");
        deleteBtn.setPreferredSize(new Dimension(114, 36));
        deleteBtn.addActionListener(e -> deleteSelectedUser());

        leftBtns.add(addBtn);
        leftBtns.add(editBtn);
        leftBtns.add(toggleStatusBtn);
        leftBtns.add(deleteBtn);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightBtns.setOpaque(false);

        userUndoBtn = UITheme.createOutlineButton("Undo User Action");
        userUndoBtn.setPreferredSize(new Dimension(150, 36));
        userUndoBtn.addActionListener(e -> performUndoUserAction());

        JButton refreshBtn = UITheme.createOutlineButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(96, 36));
        refreshBtn.addActionListener(e -> performRefresh());

        rightBtns.add(userUndoBtn);
        rightBtns.add(refreshBtn);

        actionBar.add(leftBtns, BorderLayout.WEST);
        actionBar.add(rightBtns, BorderLayout.EAST);
        body.add(actionBar, BorderLayout.NORTH);

        // Crisp White Table Card
        JPanel tableCard = UITheme.createCardPanel(6, 6, 10, 6);
        tableCard.setLayout(new BorderLayout());

        String[] columns = {
                "User ID", "Username", "Full Name", "Email Address",
                "Role", "Joined Year", "Account Status", "Workspace Posts"
        };

        userTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        userTable = new JTable(userTableModel);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UITheme.styleTable(userTable);
        configureUserTableColumns(userTable, true);

        userTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && userTable.getSelectedRow() >= 0) {
                    editSelectedUser();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(userTable);
        scroll.setColumnHeaderView(userTable.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CARD_WHITE);

        JPanel tableFooter = new JPanel(new BorderLayout());
        tableFooter.setBackground(UITheme.CARD_WHITE);
        tableFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(241, 245, 249)),
                BorderFactory.createEmptyBorder(10, 14, 4, 14)));
        userShowingCountLabel = new JLabel("Showing 0 accounts");
        userShowingCountLabel.setFont(UITheme.FONT_SMALL);
        userShowingCountLabel.setForeground(UITheme.TEXT_SECONDARY);
        tableFooter.add(userShowingCountLabel, BorderLayout.WEST);

        tableCard.add(scroll, BorderLayout.CENTER);
        tableCard.add(tableFooter, BorderLayout.SOUTH);

        body.add(tableCard, BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    // =========================================================================
    // PAGE 3: STANDALONE USER DIRECTORY SEARCH & SORT STUDIO
    // =========================================================================

    private JPanel buildStandaloneUserSearchSortPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.BG_CANVAS);

        // Clean White Top Header Bar
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UITheme.CARD_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("User Directory Search, Filter & Sort");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);
        titleStack.add(title);
        header.add(titleStack, BorderLayout.CENTER);
        page.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        // Unified White Controls Card
        JPanel controlsCard = UITheme.createCardPanel(18, 20, 18, 20);
        controlsCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Section 1: Search & Filter
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 5;
        gbc.insets = new Insets(0, 4, 10, 4);
        JLabel sec1 = new JLabel("Search & Filter");
        sec1.setFont(UITheme.FONT_SECTION);
        sec1.setForeground(UITheme.TEXT_PRIMARY);
        controlsCard.add(sec1, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 4, 4, 6);
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        controlsCard.add(createMutedLabel("Search Mode"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.27;
        controlsCard.add(createMutedLabel("Search Query"), gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.16;
        controlsCard.add(createMutedLabel("Role"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.17;
        controlsCard.add(createMutedLabel("Account Status"), gbc);
        gbc.gridx = 4;
        gbc.weightx = 0.15;
        controlsCard.add(new JLabel(""), gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 4, 16, 6);

        userSearchModeCombo = new JComboBox<>(UserSearchMode.values());
        UITheme.styleComboBox(userSearchModeCombo);
        userSearchModeCombo.setPreferredSize(new Dimension(225, 36));
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        controlsCard.add(userSearchModeCombo, gbc);

        userSearchQueryField = new JTextField();
        UITheme.styleTextField(userSearchQueryField);
        userSearchQueryField.setPreferredSize(new Dimension(200, 36));
        userSearchQueryField.addActionListener(e -> executeUserSearch(true));
        gbc.gridx = 1;
        gbc.weightx = 0.27;
        controlsCard.add(userSearchQueryField, gbc);

        roleFilterCombo = new JComboBox<>(new String[] { "All Roles", User.ROLE_USER, User.ROLE_ADMIN });
        UITheme.styleComboBox(roleFilterCombo);
        roleFilterCombo.setPreferredSize(new Dimension(135, 36));
        roleFilterCombo.addActionListener(e -> executeUserSearch(false));
        gbc.gridx = 2;
        gbc.weightx = 0.16;
        controlsCard.add(roleFilterCombo, gbc);

        accountStatusFilterCombo = new JComboBox<>(
                new String[] { "All Statuses", User.STATUS_ACTIVE, User.STATUS_SUSPENDED });
        UITheme.styleComboBox(accountStatusFilterCombo);
        accountStatusFilterCombo.setPreferredSize(new Dimension(140, 36));
        accountStatusFilterCombo.addActionListener(e -> executeUserSearch(false));
        gbc.gridx = 3;
        gbc.weightx = 0.17;
        controlsCard.add(accountStatusFilterCombo, gbc);

        JPanel btnPair = new JPanel(new GridLayout(1, 2, 8, 0));
        btnPair.setOpaque(false);
        JButton searchBtn = UITheme.createAdminPrimaryButton("Search");
        searchBtn.setPreferredSize(new Dimension(84, 36));
        searchBtn.addActionListener(e -> executeUserSearch(true));
        JButton resetBtn = UITheme.createOutlineButton("Reset");
        resetBtn.setPreferredSize(new Dimension(78, 36));
        resetBtn.addActionListener(e -> resetUserSearchAndSort());
        btnPair.add(searchBtn);
        btnPair.add(resetBtn);
        gbc.gridx = 4;
        gbc.weightx = 0.15;
        controlsCard.add(btnPair, gbc);

        // Section 2: Sorting & Algorithm
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 5;
        gbc.insets = new Insets(2, 4, 10, 4);
        JLabel sec2 = new JLabel("Sorting & Algorithm");
        sec2.setFont(UITheme.FONT_SECTION);
        sec2.setForeground(UITheme.TEXT_PRIMARY);
        controlsCard.add(sec2, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 4, 4, 6);
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        controlsCard.add(createMutedLabel("Algorithm"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.27;
        controlsCard.add(createMutedLabel("Sort By"), gbc);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 4, 2, 6);

        userSortAlgoCombo = new JComboBox<>(SortAlgorithm.values());
        UITheme.styleComboBox(userSortAlgoCombo);
        userSortAlgoCombo.setPreferredSize(new Dimension(225, 36));
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        controlsCard.add(userSortAlgoCombo, gbc);

        userSortOptionCombo = new JComboBox<>(UserSortOption.values());
        UITheme.styleComboBox(userSortOptionCombo);
        userSortOptionCombo.setPreferredSize(new Dimension(200, 36));
        gbc.gridx = 1;
        gbc.weightx = 0.27;
        controlsCard.add(userSortOptionCombo, gbc);

        JButton applySortBtn = UITheme.createNavyButton("Apply Sort");
        applySortBtn.setPreferredSize(new Dimension(128, 36));
        applySortBtn.addActionListener(e -> {
            activeUserSortOption = (UserSortOption) userSortOptionCombo.getSelectedItem();
            executeUserSearch(false);
        });
        gbc.gridx = 2;
        gbc.weightx = 0.16;
        controlsCard.add(applySortBtn, gbc);

        userQueryStatusLabel = new JLabel("●  All Accounts");
        userQueryStatusLabel.setFont(UITheme.FONT_SMALL);
        userQueryStatusLabel.setForeground(UITheme.ADMIN_VIOLET_TEXT);
        userQueryStatusLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        gbc.gridx = 3;
        gbc.gridwidth = 2;
        gbc.weightx = 0.32;
        controlsCard.add(userQueryStatusLabel, gbc);
        gbc.gridwidth = 1;

        body.add(controlsCard, BorderLayout.NORTH);

        // Clean White Results Table Card
        JPanel tableCard = UITheme.createCardPanel(6, 6, 6, 6);
        tableCard.setLayout(new BorderLayout());
        String[] columns = {
                "User ID", "Username", "Full Name", "Email Address",
                "Role", "Joined Year", "Account Status", "Workspace Posts"
        };
        userSearchTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userSearchTable = new JTable(userSearchTableModel);
        userSearchTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UITheme.styleTable(userSearchTable);
        configureUserTableColumns(userSearchTable, false);

        JScrollPane scroll = new JScrollPane(userSearchTable);
        scroll.setColumnHeaderView(userSearchTable.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CARD_WHITE);
        tableCard.add(scroll, BorderLayout.CENTER);

        body.add(tableCard, BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JLabel createMutedLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        return lbl;
    }

    private void configureUserTableColumns(JTable tbl, boolean solidBadges) {
        tbl.getColumnModel().getColumn(0).setPreferredWidth(92);
        tbl.getColumnModel().getColumn(1).setPreferredWidth(130);
        tbl.getColumnModel().getColumn(2).setPreferredWidth(175);
        tbl.getColumnModel().getColumn(3).setPreferredWidth(190);
        tbl.getColumnModel().getColumn(4).setPreferredWidth(86);
        tbl.getColumnModel().getColumn(5).setPreferredWidth(105);
        tbl.getColumnModel().getColumn(6).setPreferredWidth(136);
        tbl.getColumnModel().getColumn(7).setPreferredWidth(145);

        tbl.getColumnModel().getColumn(6).setCellRenderer(createAccountStatusBadgeRenderer(solidBadges));
        tbl.getColumnModel().getColumn(7).setCellRenderer(UITheme.createRightAlignedRenderer());
    }

    private DefaultTableCellRenderer createAccountStatusBadgeRenderer(boolean solid) {
        return new DefaultTableCellRenderer() {
            private String statusText = "";
            private boolean selected = false;

            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus,
                    int row, int column) {
                this.statusText = value != null ? value.toString() : "";
                this.selected = isSelected;
                JComponent comp = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(selected ? UITheme.ADMIN_VIOLET_SOFT : UITheme.CARD_WHITE);
                        g2.fillRect(0, 0, getWidth(), getHeight());

                        boolean active = User.STATUS_ACTIVE.equalsIgnoreCase(statusText);
                        Color bg;
                        Color fg;
                        if (solid) {
                            bg = active ? UITheme.STATUS_PUBLISHED_SOLID : UITheme.DANGER_RED;
                            fg = Color.WHITE;
                        } else {
                            bg = active ? UITheme.STATUS_PUBLISHED_BG : new Color(254, 226, 226);
                            fg = active ? UITheme.STATUS_PUBLISHED_FG : new Color(153, 27, 27);
                        }

                        g2.setFont(UITheme.FONT_BADGE);
                        FontMetrics fm = g2.getFontMetrics();
                        int pw = Math.max(78, fm.stringWidth(statusText) + 22);
                        int ph = 24;
                        int px = (getWidth() - pw) / 2;
                        int py = (getHeight() - ph) / 2;
                        g2.setColor(bg);
                        g2.fillRoundRect(px, py, pw, ph, 12, 12);
                        g2.setColor(fg);
                        g2.drawString(statusText, px + (pw - fm.stringWidth(statusText)) / 2,
                                py + (ph - fm.getHeight()) / 2 + fm.getAscent());
                        g2.dispose();
                    }
                };
                comp.setOpaque(true);
                return comp;
            }
        };
    }

    private JLabel createSoftPillLabel(String text, Color bg, Color fg) {
        JLabel pill = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setFont(getFont());
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        pill.setFont(UITheme.FONT_BADGE);
        pill.setOpaque(false);
        int w = Math.max(66, pill.getFontMetrics(UITheme.FONT_BADGE).stringWidth(text) + 22);
        pill.setPreferredSize(new Dimension(w, 24));
        return pill;
    }

    private JPanel buildFooterStatusBar() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UITheme.CARD_WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)));

        footerStatusLabel = new JLabel("User & System Administration Console • Auto-saving to data/users.csv");
        footerStatusLabel.setFont(UITheme.FONT_SMALL);
        footerStatusLabel.setForeground(UITheme.TEXT_SECONDARY);

        footer.add(footerStatusLabel, BorderLayout.WEST);
        return footer;
    }

    // =========================================================================
    // LIVE VIEW REFRESH
    // =========================================================================

    private void refreshAllViews() {
        refreshAdminOverview();
        populateUserManagementTable();
        executeUserSearch(false);
        platformManagementPanel.refreshPlatformTable();
        updateSidebarDataStructures();
    }

    private void refreshAdminOverview() {
        int totalUsers = controller.getTotalUsersCount();
        int creators = controller.getNonAdminUsersCount();
        int active = controller.getActiveUsersCount();
        int suspended = controller.getSuspendedUsersCount();
        int platforms = controller.getPlatforms().size();
        int totalPosts = controller.getTotalSystemPostsCount();

        kpiTotalUsers.setText(String.valueOf(totalUsers));
        kpiCreatorUsers.setText(String.valueOf(creators));
        kpiActiveUsers.setText(String.valueOf(active));
        kpiSuspendedUsers.setText(String.valueOf(suspended));
        kpiGlobalPlatforms.setText(String.valueOf(platforms));
        kpiSystemPosts.setText(String.valueOf(totalPosts));
        kpiSystemPostsBadge.setText(totalPosts + " posts");

        // Rebuild Recent Users Queue
        recentUsersQueueContainer.removeAll();
        ArrayList<User> queue = controller.getRecentUsersQueue();
        int size = queue.size();
        for (int i = size - 1; i >= 0; i--) {
            User u = queue.get(i);
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setBackground(UITheme.CARD_WHITE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    i > 0 ? BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249))
                            : BorderFactory.createEmptyBorder(),
                    BorderFactory.createEmptyBorder(10, 2, 10, 4)));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

            JComponent avatar = UITheme.createUserAvatar(u.getFullName(), 34,
                    u.isAdmin() ? UITheme.ADMIN_VIOLET : new Color(99, 102, 241));

            JPanel center = new JPanel();
            center.setOpaque(false);
            center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(u.getFullName() + " (@" + u.getUsername() + ")");
            name.setFont(UITheme.FONT_BOLD);
            name.setForeground(UITheme.TEXT_PRIMARY);
            JLabel meta = new JLabel(
                    u.getUserId() + " • " + u.getRole() + " • Joined " + u.getJoinedYear());
            meta.setFont(UITheme.FONT_SMALL);
            meta.setForeground(UITheme.TEXT_SECONDARY);
            center.add(name);
            center.add(Box.createVerticalStrut(2));
            center.add(meta);

            JLabel pill = u.isActive()
                    ? createSoftPillLabel("Active", UITheme.STATUS_PUBLISHED_BG, UITheme.STATUS_PUBLISHED_FG)
                    : createSoftPillLabel("Suspended", new Color(254, 226, 226), new Color(153, 27, 27));
            JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
            rightWrap.setOpaque(false);
            rightWrap.add(pill);

            row.add(avatar, BorderLayout.WEST);
            row.add(center, BorderLayout.CENTER);
            row.add(rightWrap, BorderLayout.EAST);
            recentUsersQueueContainer.add(row);
        }

        // Rebuild Per-User Workspace Post Counts (clean bold text rows, no progress bar
        // graphics)
        perUserIsolationBarsContainer.removeAll();
        ArrayList<User> nonAdmins = new ArrayList<>();
        for (User u : controller.getAllUsers()) {
            if (!u.isAdmin()) {
                nonAdmins.add(u);
            }
        }
        for (int i = 0; i < nonAdmins.size(); i++) {
            User u = nonAdmins.get(i);
            int ownedCount = controller.countPostsByOwner(u.getUsername());
            int pct = totalPosts > 0 ? (int) Math.round(((double) ownedCount / totalPosts) * 100.0) : 0;

            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setBackground(UITheme.CARD_WHITE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    i < nonAdmins.size() - 1
                            ? BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249))
                            : BorderFactory.createEmptyBorder(),
                    BorderFactory.createEmptyBorder(13, 4, 13, 4)));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            JLabel uLbl = new JLabel(u.getFullName() + " (@" + u.getUsername() + ")");
            uLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 15));
            uLbl.setForeground(UITheme.TEXT_PRIMARY);

            JLabel cLbl = new JLabel(ownedCount + (ownedCount == 1 ? " post" : " posts") + "  •  " + pct + "%");
            cLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 15));
            cLbl.setForeground(UITheme.TEXT_PRIMARY);

            row.add(uLbl, BorderLayout.WEST);
            row.add(cLbl, BorderLayout.EAST);
            perUserIsolationBarsContainer.add(row);
        }

        recentUsersQueueContainer.revalidate();
        recentUsersQueueContainer.repaint();
        perUserIsolationBarsContainer.revalidate();
        perUserIsolationBarsContainer.repaint();
    }

    private void populateUserManagementTable() {
        String selectedId = getSelectedUserId();
        userTableModel.setRowCount(0);
        ArrayList<User> list = controller.getAllUsers();
        int selectRow = -1;
        int shown = 0;

        for (User u : list) {
            userTableModel.addRow(new Object[] {
                    u.getUserId(),
                    "@" + u.getUsername(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getRole(),
                    u.getJoinedYear(),
                    u.getStatus(),
                    controller.countPostsByOwner(u.getUsername())
            });
            if (selectedId != null && selectedId.equalsIgnoreCase(u.getUserId())) {
                selectRow = shown;
            }
            shown++;
        }
        if (selectRow >= 0) {
            userTable.setRowSelectionInterval(selectRow, selectRow);
        }

        userDirectorySummaryLabel.setText(String.format(
                "Total: %d  •  Creators: %d  •  Active: %d  •  Suspended: %d",
                controller.getTotalUsersCount(),
                controller.getNonAdminUsersCount(),
                controller.getActiveUsersCount(),
                controller.getSuspendedUsersCount()));
        userShowingCountLabel.setText(shown == 0
                ? "Showing 0 accounts"
                : "Showing 1–" + shown + " of " + list.size() + " accounts");
    }

    private void executeUserSearch(boolean showDialogOnMiss) {
        if (userSearchTableModel == null) {
            return;
        }
        UserSearchMode mode = (UserSearchMode) userSearchModeCombo.getSelectedItem();
        String query = userSearchQueryField.getText();
        String roleFilter = (String) roleFilterCombo.getSelectedItem();
        String statusFilter = (String) accountStatusFilterCombo.getSelectedItem();
        SortAlgorithm algo = (SortAlgorithm) userSortAlgoCombo.getSelectedItem();

        UserQueryResult res = controller.executeUserSearchFilterSort(
                mode, query, roleFilter, statusFilter, algo, activeUserSortOption);
        userQueryStatusLabel.setText("●  " + res.getSummaryMessage());

        userSearchTableModel.setRowCount(0);
        for (User u : res.getUsers()) {
            userSearchTableModel.addRow(new Object[] {
                    u.getUserId(),
                    "@" + u.getUsername(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getRole(),
                    u.getJoinedYear(),
                    u.getStatus(),
                    controller.countPostsByOwner(u.getUsername())
            });
        }

        if (showDialogOnMiss && res.isBinarySearchNotFound()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Binary Search completed in " + res.getElapsedMicros() + " µs:\n"
                            + "No user found with exact username \"" + query.trim() + "\".",
                    "User Binary Search — Not Found",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void resetUserSearchAndSort() {
        userSearchQueryField.setText("");
        userSearchModeCombo.setSelectedIndex(0);
        roleFilterCombo.setSelectedIndex(0);
        accountStatusFilterCombo.setSelectedIndex(0);
        activeUserSortOption = null;
        executeUserSearch(false);
    }

    private void updateSidebarDataStructures() {
        userUndoBtn.setToolTipText(controller.getUserUndoPreviewText());
    }

    // =========================================================================
    // ADMIN USER MANAGEMENT ACTIONS & MODAL FORM
    // =========================================================================

    private String getSelectedUserId() {
        int row = userTable.getSelectedRow();
        if (row < 0 || row >= userTableModel.getRowCount()) {
            return null;
        }
        return userTableModel.getValueAt(row, 0).toString();
    }

    private void openUserFormDialog(User existingUser) {
        JDialog dialog = new JDialog(this,
                existingUser == null ? "Create New User Account" : "Edit User Account — " + existingUser.getUserId(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(520, 495);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_CANVAS);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.ADMIN_SIDEBAR_BG);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JLabel hTitle = new JLabel(existingUser == null ? "Create User Account" : "Edit User Account");
        hTitle.setFont(UITheme.FONT_SECTION);
        hTitle.setForeground(UITheme.ADMIN_LAVENDER);
        JLabel hSub = new JLabel(existingUser == null
                ? "New non-admin users receive their own clean, empty social media workspace"
                : "Update account profile, role, access status, or reset login password");
        hSub.setFont(UITheme.FONT_SMALL);
        hSub.setForeground(new Color(203, 213, 225));
        header.add(hTitle, BorderLayout.NORTH);
        header.add(hSub, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        JPanel form = UITheme.createCardPanel(16, 20, 16, 20);
        form.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idField = new JTextField(
                existingUser == null ? controller.previewNextUserId() : existingUser.getUserId());
        UITheme.styleTextField(idField);
        idField.setEditable(false);
        idField.setBackground(new Color(241, 245, 249));

        JTextField fullNameField = new JTextField(existingUser != null ? existingUser.getFullName() : "");
        UITheme.styleTextField(fullNameField);

        JTextField usernameField = new JTextField(existingUser != null ? existingUser.getUsername() : "");
        UITheme.styleTextField(usernameField);

        JTextField emailField = new JTextField(existingUser != null ? existingUser.getEmail() : "");
        UITheme.styleTextField(emailField);

        JPasswordField passField = new JPasswordField(existingUser != null ? existingUser.getPassword() : "");
        UITheme.styleTextField(passField);

        JComboBox<String> roleCombo = new JComboBox<>(new String[] { User.ROLE_USER, User.ROLE_ADMIN });
        UITheme.styleComboBox(roleCombo);
        if (existingUser != null) {
            roleCombo.setSelectedItem(existingUser.getRole());
        }

        JComboBox<String> statusCombo = new JComboBox<>(new String[] { User.STATUS_ACTIVE, User.STATUS_SUSPENDED });
        UITheme.styleComboBox(statusCombo);
        if (existingUser != null) {
            statusCombo.setSelectedItem(existingUser.getStatus());
        }

        JTextField yearField = new JTextField(
                existingUser != null ? String.valueOf(existingUser.getJoinedYear()) : "2026");
        UITheme.styleTextField(yearField);

        addFormRow(form, gbc, 0, "User ID (Auto)", idField);
        addFormRow(form, gbc, 1, "Full Name *", fullNameField);
        addFormRow(form, gbc, 2, "Username *", usernameField);
        addFormRow(form, gbc, 3, "Email Address *", emailField);
        addFormRow(form, gbc, 4, "Password (min 6) *", passField);
        addFormRow(form, gbc, 5, "System Role *", roleCombo);
        addFormRow(form, gbc, 6, "Account Status *", statusCombo);
        addFormRow(form, gbc, 7, "Joining Year (YYYY) *", yearField);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UITheme.BG_CANVAS);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        wrap.add(form, BorderLayout.CENTER);
        root.add(wrap, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footer.setBackground(UITheme.CARD_WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createOutlineButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = UITheme.createAdminPrimaryButton(existingUser == null ? "Create Account" : "Save Changes");
        saveBtn.setPreferredSize(new Dimension(145, 36));
        saveBtn.addActionListener(e -> {
            try {
                if (existingUser == null) {
                    User created = controller.createUserByAdmin(
                            fullNameField.getText(),
                            usernameField.getText(),
                            emailField.getText(),
                            new String(passField.getPassword()),
                            (String) roleCombo.getSelectedItem(),
                            (String) statusCombo.getSelectedItem(),
                            yearField.getText());
                    footerStatusLabel
                            .setText("Created user @" + created.getUsername() + " (" + created.getRole() + ")");
                } else {
                    User updated = controller.updateUserByAdmin(
                            existingUser.getUserId(),
                            fullNameField.getText(),
                            usernameField.getText(),
                            emailField.getText(),
                            new String(passField.getPassword()),
                            (String) roleCombo.getSelectedItem(),
                            (String) statusCombo.getSelectedItem(),
                            yearField.getText(),
                            adminUser.getUsername());
                    footerStatusLabel.setText("Updated user @" + updated.getUsername());
                }
                dialog.dispose();
            } catch (ValidationException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Storage Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private static void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_BOLD);
        lbl.setForeground(UITheme.TEXT_PRIMARY);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void editSelectedUser() {
        String userId = getSelectedUserId();
        if (userId == null) {
            JOptionPane.showMessageDialog(this, "Please select a user row first.",
                    "No User Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        User target = controller.getUserById(userId);
        if (target != null) {
            openUserFormDialog(target);
        }
    }

    private void toggleSelectedUserStatus() {
        String userId = getSelectedUserId();
        if (userId == null) {
            JOptionPane.showMessageDialog(this, "Select a user account to Suspend or Activate.",
                    "No User Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            User updated = controller.toggleUserAccountStatus(userId, adminUser.getUsername());
            footerStatusLabel.setText("Account @" + updated.getUsername() + " is now " + updated.getStatus());
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Action Blocked", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Storage Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedUser() {
        String userId = getSelectedUserId();
        if (userId == null) {
            JOptionPane.showMessageDialog(this, "Select a user account to delete.",
                    "No User Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        User target = controller.getUserById(userId);
        if (target == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete user account @" + target.getUsername()
                        + " (" + target.getFullName() + ")?\n\n(You can restore the account via 'Undo User Action'.)",
                "Confirm User Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (controller.deleteUserByAdmin(userId, adminUser.getUsername())) {
                footerStatusLabel.setText("Deleted user account @" + target.getUsername());
            }
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Delete Account", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Storage Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void performUndoUserAction() {
        if (!controller.canUndoUserAction()) {
            JOptionPane.showMessageDialog(this, "No recent user account actions on Stack<User> to undo.",
                    "Undo Stack Empty", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            String msg = controller.undoLastUserAction();
            if (msg != null) {
                footerStatusLabel.setText("Undo Complete: " + msg);
                JOptionPane.showMessageDialog(this, msg, "Undo Successful", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Storage Warning", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void performRefresh() {
        try {
            controller.refreshFromStorage();
            footerStatusLabel.setText("Refreshed User Directory and Platform Registry from CSV storage.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Refresh Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void switchActiveTab(String cardName, VioletSidebarNavButton activeBtn) {
        contentCardLayout.show(contentCardContainer, cardName);
        navOverviewBtn.setActive(activeBtn == navOverviewBtn);
        navUsersBtn.setActive(activeBtn == navUsersBtn);
        navUserSearchBtn.setActive(activeBtn == navUserSearchBtn);
        navPlatformsBtn.setActive(activeBtn == navPlatformsBtn);
    }

    public void showOverviewView() {
        switchActiveTab(CARD_OVERVIEW, navOverviewBtn);
    }

    public void showUserManagementView() {
        switchActiveTab(CARD_USERS, navUsersBtn);
    }

    public void showUserSearchSortView() {
        switchActiveTab(CARD_USER_SEARCH, navUserSearchBtn);
    }

    public void showPlatformManagementView() {
        switchActiveTab(CARD_PLATFORMS, navPlatformsBtn);
    }

    private void handleSignOut() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Sign out of User & System Administration Console?",
                "Confirm Sign Out",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            controller.removeChangeListener(changeListener);
            LoginScreen login = new LoginScreen(controller);
            login.setVisible(true);
            dispose();
        }
    }

    @Override
    public void dispose() {
        controller.removeChangeListener(changeListener);
        super.dispose();
    }

    // =========================================================================
    // CUSTOM VIOLET-PILL SIDEBAR NAV BUTTON
    // =========================================================================

    private static class VioletSidebarNavButton extends JButton {
        private static final long serialVersionUID = 1L;

        enum IconType {
            OVERVIEW, USERS, SEARCH, PLATFORMS
        }

        private final IconType iconType;
        private boolean active = false;
        private boolean hovered = false;

        VioletSidebarNavButton(String label, IconType iconType) {
            super(label);
            this.iconType = iconType;
            setFont(UITheme.FONT_BOLD);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(210, 42));
            setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 12));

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

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (active) {
                g2.setColor(UITheme.ADMIN_VIOLET);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (hovered) {
                g2.setColor(UITheme.ADMIN_SIDEBAR_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }

            Color iconColor = active ? Color.WHITE : new Color(148, 163, 184);
            g2.setColor(iconColor);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ix = 14;
            int iy = (getHeight() - 14) / 2;
            switch (iconType) {
                case OVERVIEW:
                    g2.drawPolygon(new int[] { ix, ix + 7, ix + 14 }, new int[] { iy + 6, iy, iy + 6 }, 3);
                    g2.drawRect(ix + 3, iy + 6, 8, 8);
                    break;
                case USERS:
                    g2.drawOval(ix + 3, iy, 6, 6);
                    g2.drawArc(ix, iy + 7, 12, 10, 0, 180);
                    break;
                case SEARCH:
                    g2.drawOval(ix + 1, iy + 1, 10, 10);
                    g2.drawLine(ix + 10, iy + 10, ix + 14, iy + 14);
                    break;
                case PLATFORMS:
                    g2.drawRect(ix + 1, iy + 1, 5, 5);
                    g2.drawRect(ix + 8, iy + 1, 5, 5);
                    g2.drawRect(ix + 1, iy + 8, 5, 5);
                    g2.drawRect(ix + 8, iy + 8, 5, 5);
                    break;
                default:
                    break;
            }
            g2.dispose();

            setForeground(active ? Color.WHITE : new Color(203, 213, 225));
            super.paintComponent(g);
        }
    }

    private static class ViewportWidthPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
