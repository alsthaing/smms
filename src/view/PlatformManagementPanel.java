package view;

import controller.PostController;
import controller.PostController.ValidationException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.IOException;
import java.util.LinkedList;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import model.Platform;

/**
 * Admin Global Platform Management page backed by {@code LinkedList<Platform>}.
 *
 * <p>
 * Styled in the modern Admin Violet theme with clean white header bar,
 * platform registration form card, and brand-icon platform directory table.
 * </p>
 */
public class PlatformManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PostController controller;

    private DefaultTableModel tableModel;
    private JTable platformTable;
    private JTextField nameField;
    private JTextField categoryField;
    private JTextField maxLengthField;
    private JLabel countSummaryBadge;

    public PlatformManagementPanel(PostController controller) {
        this.controller = controller;
        initializeUI();
        refreshPlatformTable();
    }

    private void initializeUI() {
        setBackground(UITheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // 1. Clean White Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UITheme.CARD_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Platform Management");
        heading.setFont(UITheme.FONT_TITLE);
        heading.setForeground(UITheme.TEXT_PRIMARY);

        titles.add(heading);

        countSummaryBadge = new JLabel("6 Active Platforms") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.ADMIN_VIOLET_SOFT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(UITheme.ADMIN_LAVENDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setFont(getFont());
                g2.setColor(UITheme.ADMIN_VIOLET_TEXT);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        countSummaryBadge.setFont(UITheme.FONT_BOLD);
        countSummaryBadge.setPreferredSize(new Dimension(150, 30));

        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        badgeWrap.setOpaque(false);
        badgeWrap.add(countSummaryBadge);

        topBar.add(titles, BorderLayout.CENTER);
        topBar.add(badgeWrap, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. Padded Body: Add-Platform Form Card + Table Card
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        body.add(buildAddPlatformFormCard(), BorderLayout.NORTH);
        body.add(buildPlatformTableCard(), BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private JPanel buildAddPlatformFormCard() {
        JPanel card = UITheme.createCardPanel(18, 20, 18, 20);
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.insets = new Insets(0, 4, 12, 4);
        JLabel formHeading = new JLabel("Register New Social Media Platform");
        formHeading.setFont(UITheme.FONT_SECTION);
        formHeading.setForeground(UITheme.TEXT_PRIMARY);
        card.add(formHeading, gbc);
        gbc.gridwidth = 1;

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 4, 4, 8);
        gbc.gridx = 0;
        gbc.weightx = 0.30;
        card.add(createMutedLabel("Platform Name *"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.34;
        card.add(createMutedLabel("Audience & Content Focus"), gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.18;
        card.add(createMutedLabel("Max Caption Chars"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.18;
        card.add(new JLabel(""), gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 4, 2, 8);

        nameField = new JTextField();
        UITheme.styleTextField(nameField);
        nameField.setToolTipText("e.g., Threads, Pinterest, Bluesky");
        gbc.gridx = 0;
        gbc.weightx = 0.30;
        card.add(nameField, gbc);

        categoryField = new JTextField("Social Network");
        UITheme.styleTextField(categoryField);
        gbc.gridx = 1;
        gbc.weightx = 0.34;
        card.add(categoryField, gbc);

        maxLengthField = new JTextField("2200");
        UITheme.styleTextField(maxLengthField);
        gbc.gridx = 2;
        gbc.weightx = 0.18;
        card.add(maxLengthField, gbc);

        JButton addBtn = UITheme.createAdminPrimaryButton("+ Add Platform");
        addBtn.setPreferredSize(new Dimension(142, 36));
        addBtn.addActionListener(e -> handleAddPlatform());
        gbc.gridx = 3;
        gbc.weightx = 0.18;
        card.add(addBtn, gbc);

        return card;
    }

}
