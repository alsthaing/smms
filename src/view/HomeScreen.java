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

    private JPanel buildBottomSplitSection() {
        JPanel split = new JPanel(new GridLayout(1, 2, 18, 0));
        split.setOpaque(false);

        // Left Card: Recently Added Posts (FIFO Queue<Post>)
        JPanel recentCard = UITheme.createCardPanel(18, 20, 16, 20);
        recentCard.setLayout(new BorderLayout(0, 12));

        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);

        JLabel recentHeading = new JLabel("Recently Added Posts");
        recentHeading.setFont(UITheme.FONT_SECTION);
        recentHeading.setForeground(UITheme.TEXT_PRIMARY);

        JLabel viewAllLink = new JLabel("View All  →");
        viewAllLink.setFont(UITheme.FONT_BOLD);
        viewAllLink.setForeground(UITheme.TEXT_PRIMARY);
        viewAllLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        viewAllLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                navigate(NavTarget.POST_MANAGEMENT);
            }
        });

        recentHeader.add(recentHeading, BorderLayout.WEST);
        recentHeader.add(viewAllLink, BorderLayout.EAST);
        recentCard.add(recentHeader, BorderLayout.NORTH);

        recentQueueListContainer = new ViewportWidthPanel();
        recentQueueListContainer.setBackground(UITheme.CARD_WHITE);
        recentQueueListContainer.setLayout(new BoxLayout(recentQueueListContainer, BoxLayout.Y_AXIS));

        JScrollPane recentScroll = new JScrollPane(recentQueueListContainer);
        recentScroll.setBorder(BorderFactory.createEmptyBorder());
        recentScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        recentScroll.getViewport().setBackground(UITheme.CARD_WHITE);
        recentCard.add(recentScroll, BorderLayout.CENTER);

        // Right Card: Platform Distribution
        JPanel distCard = UITheme.createCardPanel(18, 20, 16, 20);
        distCard.setLayout(new BorderLayout(0, 14));

        JLabel distHeading = new JLabel("Platform Distribution");
        distHeading.setFont(UITheme.FONT_SECTION);
        distHeading.setForeground(UITheme.TEXT_PRIMARY);
        distCard.add(distHeading, BorderLayout.NORTH);

        platformBarsContainer = new ViewportWidthPanel();
        platformBarsContainer.setBackground(UITheme.CARD_WHITE);
        platformBarsContainer.setLayout(new BoxLayout(platformBarsContainer, BoxLayout.Y_AXIS));

        JScrollPane distScroll = new JScrollPane(platformBarsContainer);
        distScroll.setBorder(BorderFactory.createEmptyBorder());
        distScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        distScroll.getViewport().setBackground(UITheme.CARD_WHITE);
        distCard.add(distScroll, BorderLayout.CENTER);

        split.add(recentCard);
        split.add(distCard);
        return split;
    }

    public final void refreshDashboard() {
        int total = controller.getTotalPostsCount();
        int drafts = controller.getDraftPostsCount();
        int scheduled = controller.getScheduledPostsCount();
        int published = controller.getPublishedPostsCount();
        int thisWeek = controller.getScheduledThisWeekCount();
        long engagement = controller.getTotalEngagementScore();

        totalPostsValue.setText(String.valueOf(total));
        draftPostsValue.setText(String.valueOf(drafts));
        scheduledPostsValue.setText(String.valueOf(scheduled));
        publishedPostsValue.setText(String.valueOf(published));
        weeklyScheduledValue.setText(String.valueOf(thisWeek));
        String engFormatted = String.format("%,d", engagement);
        totalEngagementValue.setText(engFormatted);
        totalEngagementBadge.setText(engFormatted);

        rebuildRecentQueuePanel();
        rebuildPlatformDistributionPanel(total);

        revalidate();
        repaint();
    }

    private void rebuildRecentQueuePanel() {
        recentQueueListContainer.removeAll();
        ArrayList<Post> queueSnapshot = controller.getRecentlyAddedQueuePosts();

        if (queueSnapshot.isEmpty()) {
            JLabel emptyLbl = new JLabel("No posts in your workspace yet. Click '+ Create Post' to get started.");
            emptyLbl.setFont(UITheme.FONT_BODY);
            emptyLbl.setForeground(UITheme.TEXT_SECONDARY);
            emptyLbl.setBorder(BorderFactory.createEmptyBorder(24, 4, 24, 4));
            recentQueueListContainer.add(emptyLbl);
            return;
        }

        int size = queueSnapshot.size();
        for (int i = size - 1; i >= 0; i--) {
            Post post = queueSnapshot.get(i);
            recentQueueListContainer.add(createRecentPostRow(post, i > 0));
        }
    }

    private JPanel createRecentPostRow(Post post, boolean showBottomDivider) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(UITheme.CARD_WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                showBottomDivider ? BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249))
                        : BorderFactory.createEmptyBorder(),
                BorderFactory.createEmptyBorder(11, 2, 11, 4)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        // Center Title + Metadata
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(post.getTitle());
        title.setFont(UITheme.FONT_BOLD);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        JLabel meta = new JLabel(post.getPlatform() + " - " + post.getContentType() + " - "
                + post.getFormattedDate());
        meta.setFont(UITheme.FONT_SMALL);
        meta.setForeground(UITheme.TEXT_SECONDARY);
        meta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        center.add(title);
        center.add(Box.createVerticalStrut(3));
        center.add(meta);

        // Right Status Pill
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        right.setOpaque(false);
        right.add(createMiniStatusPill(post.getStatus()));

        row.add(center, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JLabel createMiniStatusPill(String status) {
        if ("Published".equalsIgnoreCase(status)) {
            return createSoftPillLabel(status, UITheme.STATUS_PUBLISHED_BG, UITheme.STATUS_PUBLISHED_FG);
        } else if ("Scheduled".equalsIgnoreCase(status)) {
            return createSoftPillLabel(status, UITheme.STATUS_SCHEDULED_BG, UITheme.STATUS_SCHEDULED_FG);
        }
        return createSoftPillLabel(status, UITheme.STATUS_DRAFT_BG, UITheme.STATUS_DRAFT_FG);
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
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        pill.setFont(UITheme.FONT_BADGE);
        pill.setOpaque(false);
        int w = Math.max(66, pill.getFontMetrics(UITheme.FONT_BADGE).stringWidth(text) + 22);
        pill.setPreferredSize(new Dimension(w, 24));
        return pill;
    }

    private void rebuildPlatformDistributionPanel(int totalPosts) {
        platformBarsContainer.removeAll();
        Map<String, Integer> dist = controller.getPlatformDistribution();

        int idx = 0;
        int totalEntries = dist.size();
        for (Map.Entry<String, Integer> entry : dist.entrySet()) {
            String platformName = entry.getKey();
            int count = entry.getValue();
            double ratio = totalPosts > 0 ? (double) count / totalPosts : 0.0;
            int percentage = (int) Math.round(ratio * 100.0);
            idx++;

            platformBarsContainer.add(createPlatformStatRow(platformName, count, percentage, idx < totalEntries));
        }
    }

    private JPanel createPlatformStatRow(String platform, int count, int pct, boolean showBottomDivider) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(UITheme.CARD_WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                showBottomDivider ? BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249))
                        : BorderFactory.createEmptyBorder(),
                BorderFactory.createEmptyBorder(13, 4, 13, 4)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        JLabel nameLbl = new JLabel(platform);
        nameLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 15));
        nameLbl.setForeground(UITheme.TEXT_PRIMARY);

        JLabel statLbl = new JLabel(count + (count == 1 ? " post" : " posts") + "  -  " + pct + "%");
        statLbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 15));
        statLbl.setForeground(UITheme.TEXT_PRIMARY);

        row.add(nameLbl, BorderLayout.WEST);
        row.add(statLbl, BorderLayout.EAST);
        return row;
    }

    private void navigate(NavTarget target) {
        if (navigationHandler != null) {
            navigationHandler.accept(target);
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
