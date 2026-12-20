package view;

import controller.PostController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import model.Post;

/**
 * Creator Screen 1: My Social Media Overview Dashboard.
 *
 * <p>
 * Matches the clean Midnight Navy &amp; Gold UI design:
 * </p>
 * <ul>
 * <li>Clean white top header bar with quick search, user avatar, and Gold "+
 * Create Post" CTA</li>
 * <li>6 KPI cards with gold left accent bar and smooth mini sparkline
 * curves</li>
 * <li>Recently Added Posts (FIFO {@code Queue<Post>}) with platform brand icons
 * and status pills</li>
 * <li>Platform Distribution with brand icons and brand-colored progress
 * bars</li>
 * </ul>
 */
public class HomeScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    public enum NavTarget {
        ADD_POST,
        POST_MANAGEMENT,
        SEARCH_SORT,
        PLATFORM_MANAGEMENT
    }

    private final PostController controller;
    private final Consumer<NavTarget> navigationHandler;

    private JLabel totalPostsValue;
    private JLabel draftPostsValue;
    private JLabel scheduledPostsValue;
    private JLabel publishedPostsValue;
    private JLabel weeklyScheduledValue;
    private JLabel totalEngagementValue;
    private JLabel totalEngagementBadge;

    private JPanel recentQueueListContainer;
    private JPanel platformBarsContainer;

    public HomeScreen(PostController controller, Consumer<NavTarget> navigationHandler) {
        this.controller = controller;
        this.navigationHandler = navigationHandler;
        initializeUI();
        refreshDashboard();
    }

    private void initializeUI() {
        setBackground(UITheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // 1. Clean White Top Header Bar
        add(buildTopHeaderBar(), BorderLayout.NORTH);

        // 2. Main Padded Canvas (6 Sparkline KPI Cards + 2-Column Bottom Split)
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        body.add(buildKpiGrid(), BorderLayout.NORTH);
        body.add(buildBottomSplitSection(), BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private JPanel buildTopHeaderBar() {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JLabel title = new JLabel("My Social Media Overview (@" + controller.getActiveWorkspaceUsername() + ")");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightGroup.setOpaque(false);

        JButton createPostBtn = UITheme.createPrimaryButton("+ Create Post");
        createPostBtn.setPreferredSize(new Dimension(134, 36));
        createPostBtn.addActionListener(e -> navigate(NavTarget.ADD_POST));

        rightGroup.add(createPostBtn);

        topBar.add(title, BorderLayout.WEST);
        topBar.add(rightGroup, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildKpiGrid() {
        JPanel grid = new JPanel(new GridLayout(1, 6, 14, 0));
        grid.setOpaque(false);

        totalPostsValue = new JLabel("0");
        draftPostsValue = new JLabel("0");
        scheduledPostsValue = new JLabel("0");
        publishedPostsValue = new JLabel("0");
        weeklyScheduledValue = new JLabel("0");
        totalEngagementValue = new JLabel("0");
        totalEngagementBadge = createSoftPillLabel("0", UITheme.GOLD_BADGE_BG, UITheme.GOLD_BADGE_FG);

        grid.add(createKpiCard("Total Posts", totalPostsValue, null));
        grid.add(createKpiCard("Draft Posts", draftPostsValue, null));
        grid.add(createKpiCard("Scheduled Posts", scheduledPostsValue, null));
        grid.add(createKpiCard("Published Posts", publishedPostsValue, null));
        grid.add(createKpiCard("Scheduled This Week", weeklyScheduledValue, null));
        grid.add(createKpiCard("Total Engagement", totalEngagementValue, totalEngagementBadge));

        return grid;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, JLabel extraBadge) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                // Gold left accent strip
                g2.setColor(UITheme.GOLD_PRIMARY);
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

}
