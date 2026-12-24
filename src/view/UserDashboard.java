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

    private JPanel buildSupportedPlatformsCardPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.BG_CANVAS);

        // Clean White Header Bar
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Supported Social Media Platforms Guide");
        heading.setFont(UITheme.FONT_TITLE);
        heading.setForeground(UITheme.TEXT_PRIMARY);

        titles.add(heading);
        titles.add(Box.createVerticalStrut(3));

        topBar.add(titles, BorderLayout.CENTER);
        page.add(topBar, BorderLayout.NORTH);

        // 3-Column Brand Card Grid inside ScrollPane
        platformCardsGrid = new JPanel(new GridLayout(0, 3, 20, 20));
        platformCardsGrid.setBackground(UITheme.BG_CANVAS);

        JPanel gridPadding = new JPanel(new BorderLayout());
        gridPadding.setBackground(UITheme.BG_CANVAS);
        gridPadding.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        gridPadding.add(platformCardsGrid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(gridPadding);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(UITheme.BG_CANVAS);
        page.add(scroll, BorderLayout.CENTER);

        return page;
    }

    private void rebuildPlatformCards() {
        platformCardsGrid.removeAll();
        LinkedList<Platform> platforms = controller.getPlatforms();
        Map<String, Integer> myDist = controller.getPlatformDistribution();
        int index = 1;
        for (Platform platform : platforms) {
            int myCount = myDist.getOrDefault(platform.getName(), 0);
            platformCardsGrid.add(createBrandPlatformCard(platform, index, myCount));
            index++;
        }

        platformCardsGrid.revalidate();
        platformCardsGrid.repaint();
    }

    private JPanel createBrandPlatformCard(Platform platform, int numberIndex, int myPostCount) {
        Color brandColor = UITheme.getPlatformBrandColor(platform.getName());

        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(UITheme.BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(280, 290));

        // Top Brand-Colored Banner
        JPanel banner = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                if (platform.getName().toLowerCase().contains("instagram")) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(225, 48, 108),
                            w, h, new Color(214, 36, 118)));
                } else {
                    g2.setColor(brandColor);
                }
                // Rounded top corners, flat bottom edge
                g2.fillRoundRect(1, 1, w - 2, h + 14, 16, 16);
                g2.fillRect(1, h - 10, w - 2, 10);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setPreferredSize(new Dimension(280, 36));
        card.add(banner, BorderLayout.NORTH);

        // Card Body Content
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Name + #Index Row
        JPanel nameRow = new JPanel(new BorderLayout());
        nameRow.setOpaque(false);
        nameRow.setAlignmentX(LEFT_ALIGNMENT);
        nameRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel nameLbl = new JLabel(platform.getName());
        nameLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));
        nameLbl.setForeground(UITheme.TEXT_PRIMARY);
        JLabel idxLbl = new JLabel("#" + numberIndex);
        idxLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));
        idxLbl.setForeground(UITheme.TEXT_SECONDARY);
        nameRow.add(nameLbl, BorderLayout.WEST);
        nameRow.add(idxLbl, BorderLayout.EAST);

        JPanel divider = new JPanel();
        divider.setBackground(new Color(241, 245, 249));
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(100, 1));
        divider.setAlignmentX(LEFT_ALIGNMENT);

        JLabel focusKey = createCardMutedKey("Audience & Content Focus");
        JLabel focusVal = new JLabel(platform.getCategory());
        focusVal.setFont(UITheme.FONT_BODY);
        focusVal.setForeground(UITheme.TEXT_PRIMARY);
        focusVal.setAlignmentX(LEFT_ALIGNMENT);

        JLabel limitKey = createCardMutedKey("Max Caption Limit");
        JLabel limitVal = new JLabel(String.format("%,d chars", platform.getMaxCaptionLength()));
        limitVal.setFont(UITheme.FONT_BOLD);
        limitVal.setForeground(UITheme.TEXT_PRIMARY);
        limitVal.setAlignmentX(LEFT_ALIGNMENT);

        // Bottom Row: My Posts on Platform + Active Gold Badge
        JPanel bottomRow = new JPanel(new BorderLayout());
        bottomRow.setOpaque(false);
        bottomRow.setAlignmentX(LEFT_ALIGNMENT);
        bottomRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JPanel postsStack = new JPanel();
        postsStack.setOpaque(false);
        postsStack.setLayout(new BoxLayout(postsStack, BoxLayout.Y_AXIS));
        JLabel postsKey = createCardMutedKey("My Posts on Platform");
        JLabel postsVal = new JLabel(myPostCount + (myPostCount == 1 ? " post" : " posts"));
        postsVal.setFont(UITheme.FONT_BOLD);
        postsVal.setForeground(UITheme.TEXT_PRIMARY);
        postsStack.add(postsKey);
        postsStack.add(Box.createVerticalStrut(2));
        postsStack.add(postsVal);

        JLabel activePill = new JLabel("Active") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.GOLD_SOFT_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(UITheme.GOLD_SOFT_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setFont(getFont());
                g2.setColor(UITheme.GOLD_BADGE_FG);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        activePill.setFont(UITheme.FONT_BADGE);
        activePill.setPreferredSize(new Dimension(60, 24));

        JPanel pillWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        pillWrap.setOpaque(false);
        pillWrap.add(activePill);

        bottomRow.add(postsStack, BorderLayout.WEST);
        bottomRow.add(pillWrap, BorderLayout.EAST);

        content.add(nameRow);
        content.add(Box.createVerticalStrut(10));
        content.add(divider);
        content.add(Box.createVerticalStrut(12));
        content.add(focusKey);
        content.add(Box.createVerticalStrut(2));
        content.add(focusVal);
        content.add(Box.createVerticalStrut(12));
        content.add(limitKey);
        content.add(Box.createVerticalStrut(2));
        content.add(limitVal);
        content.add(Box.createVerticalGlue());
        content.add(bottomRow);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JLabel createCardMutedKey(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font(UITheme.FONT_FAMILY, Font.PLAIN, 11));
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        return lbl;
    }

    // =========================================================================
    // FOOTER & LIVE DATA UPDATES
    // =========================================================================

    private JPanel buildFooterBar() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UITheme.CARD_WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)));

        footerStatusLabel = new JLabel(
                "Private Social Media Workspace (@" + loggedInUser.getUsername() + ") - Auto-save enabled");
        footerStatusLabel.setFont(UITheme.FONT_SMALL);
        footerStatusLabel.setForeground(UITheme.TEXT_SECONDARY);

        footer.add(footerStatusLabel, BorderLayout.WEST);
        return footer;
    }

    private void refreshAllViews() {
        homeScreen.refreshDashboard();
        populatePostTable();
        searchSortPanel.refreshPlatformFilterItems();
        searchSortPanel.executeQuery(false);
        rebuildPlatformCards();
        updateSidebarDataStructures();
    }

    private void populatePostTable() {
        String selectedId = getSelectedPostId();
        postTableModel.setRowCount(0);
        ArrayList<Post> myPosts = controller.getAllPosts();
        int rowToSelect = -1;
        int displayedCount = 0;

        for (Post post : myPosts) {
            String singleLineCaption = post.getCaption() != null
                    ? post.getCaption().replace('\n', ' ').replace('\r', ' ')
                    : "";
            postTableModel.addRow(new Object[] {
                    post.getPostId(),
                    post.getTitle(),
                    singleLineCaption,
                    post.getPlatform(),
                    post.getContentType(),
                    post.getFormattedDate(),
                    post.getStatus(),
                    String.format("%,d", post.getEngagementScore())
            });
            if (selectedId != null && selectedId.equalsIgnoreCase(post.getPostId())) {
                rowToSelect = displayedCount;
            }
            displayedCount++;
        }

        if (rowToSelect >= 0) {
            postTable.setRowSelectionInterval(rowToSelect, rowToSelect);
        }

        postInventorySummaryLabel.setText(String.format(
                "Total: %d  -  Draft: %d  -  Scheduled: %d  -  Published: %d  -  This Month: %d",
                controller.getTotalPostsCount(),
                controller.getDraftPostsCount(),
                controller.getScheduledPostsCount(),
                controller.getPublishedPostsCount(),
                controller.getPostsThisMonthCount()));

        if (displayedCount == 0) {
            postShowingCountLabel.setText("Showing 0 items");
        } else {
            postShowingCountLabel.setText("Showing 1–" + displayedCount + " of " + myPosts.size() + " items");
        }
    }

    private void updateSidebarDataStructures() {
        undoButton.setToolTipText(controller.getUndoPreviewText());
    }

    private String getSelectedPostId() {
        int row = postTable.getSelectedRow();
        if (row < 0 || row >= postTableModel.getRowCount()) {
            return null;
        }
        Object val = postTableModel.getValueAt(row, 0);
        return val != null ? val.toString() : null;
    }

    private void handleHomeShortcut(NavTarget target) {
        switch (target) {
            case ADD_POST:
                openAddPostDialog();
                break;
            case POST_MANAGEMENT:
                switchTab(CARD_POSTS, navPostsBtn);
                break;
            case SEARCH_SORT:
                switchTab(CARD_SEARCH_SORT, navSearchSortBtn);
                SwingUtilities.invokeLater(() -> searchSortPanel.focusSearchField());
                break;
            case PLATFORM_MANAGEMENT:
                switchTab(CARD_PLATFORMS, navPlatformsBtn);
                break;
            default:
                break;
        }
    }

    private void switchTab(String card, GoldSidebarNavButton activeBtn) {
        cardLayout.show(cardContainer, card);
        navHomeBtn.setActive(activeBtn == navHomeBtn);
        navPostsBtn.setActive(activeBtn == navPostsBtn);
        navSearchSortBtn.setActive(activeBtn == navSearchSortBtn);
        navPlatformsBtn.setActive(activeBtn == navPlatformsBtn);
    }

    public void showHomeView() {
        switchTab(CARD_HOME, navHomeBtn);
    }

    public void showPostManagementView() {
        switchTab(CARD_POSTS, navPostsBtn);
    }

    public void showSearchSortView() {
        switchTab(CARD_SEARCH_SORT, navSearchSortBtn);
    }

    public void showPlatformsGuideView() {
        switchTab(CARD_PLATFORMS, navPlatformsBtn);
    }

    private void openAddPostDialog() {
        PostFormDialog dialog = new PostFormDialog(this, controller, null, false);
        dialog.setVisible(true);
        Post created = dialog.getSavedPost();
        if (created != null) {
            footerStatusLabel.setText("Created post " + created.getPostId()
                    + " (\"" + created.getTitle() + "\") - Auto-saved");
        }
    }

    private void openEditSelectedPostDialog() {
        String selectedId = getSelectedPostId();
        if (selectedId == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select one of your posts in the table before clicking 'Edit'.",
                    "No Post Selected",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Post target = controller.getPostById(selectedId);
        if (target == null) {
            return;
        }

        PostFormDialog dialog = new PostFormDialog(this, controller, target, false);
        dialog.setVisible(true);
        Post updated = dialog.getSavedPost();
        if (updated != null) {
            footerStatusLabel.setText("Updated post " + updated.getPostId()
                    + " - Previous state pushed onto Undo Stack<Post>");
        }
    }

    private void deleteSelectedPost() {
        String selectedId = getSelectedPostId();
        if (selectedId == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select one of your posts in the table before clicking 'Delete'.",
                    "No Post Selected",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Post target = controller.getPostById(selectedId);
        String displayTitle = target != null ? target.getTitle() : selectedId;

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete post " + selectedId + ":\n\"" + displayTitle + "\"?\n\n"
                        + "(You can restore it afterwards using 'Undo Last Action'.)",
                "Confirm Post Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller.deletePost(selectedId)) {
                footerStatusLabel.setText("Deleted post " + selectedId + " - Snapshot saved to Undo Stack<Post>");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Storage Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void viewSelectedPostDetails() {
        String selectedId = getSelectedPostId();
        if (selectedId == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a post row in the table to view its full details.",
                    "No Post Selected",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Post post = controller.getPostById(selectedId);
        if (post != null) {
            PostFormDialog.showPostDetailsDialog(this, post);
        }
    }

    private void performUndoLastAction() {
        if (!controller.canUndo()) {
            JOptionPane.showMessageDialog(
                    this,
                    "There are no recent additions, edits, or deletions in your workspace to undo.",
                    "Undo Stack Empty",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            String summary = controller.undoLastAction();
            if (summary != null) {
                footerStatusLabel.setText("Undo Complete: " + summary);
                JOptionPane.showMessageDialog(this, summary, "Undo Successful", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Storage Warning", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void performRefresh() {
        try {
            controller.refreshFromStorage();
            footerStatusLabel
                    .setText("Private Social Media Workspace (@" + loggedInUser.getUsername() + ") - Refreshed");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Refresh Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSignOut() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Sign out of @" + loggedInUser.getUsername() + "'s workspace and return to Sign In?",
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
    // CUSTOM GOLD-PILL SIDEBAR NAV BUTTON
    // =========================================================================

    private static class GoldSidebarNavButton extends JButton {
        private static final long serialVersionUID = 1L;

        enum IconType {
            HOME, POSTS, SEARCH, PLATFORMS
        }

        private final IconType iconType;
        private boolean active = false;
        private boolean hovered = false;

        GoldSidebarNavButton(String label, IconType iconType) {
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
                g2.setColor(UITheme.GOLD_PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (hovered) {
                g2.setColor(UITheme.NAVY_SURFACE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }

            // Crisp vector icon on left
            Color iconColor = active ? UITheme.NAVY_DARK : new Color(148, 163, 184);
            g2.setColor(iconColor);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ix = 14;
            int iy = (getHeight() - 14) / 2;
            switch (iconType) {
                case HOME:
                    g2.drawPolygon(new int[] { ix, ix + 7, ix + 14 }, new int[] { iy + 6, iy, iy + 6 }, 3);
                    g2.drawRect(ix + 3, iy + 6, 8, 8);
                    break;
                case POSTS:
                    g2.drawRoundRect(ix + 1, iy + 1, 12, 12, 3, 3);
                    g2.drawLine(ix + 4, iy + 5, ix + 10, iy + 5);
                    g2.drawLine(ix + 4, iy + 9, ix + 8, iy + 9);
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

            setForeground(active ? UITheme.NAVY_DARK : new Color(203, 213, 225));
            super.paintComponent(g);
        }
    }
}
