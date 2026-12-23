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

    private JPanel buildPlatformTableCard() {
        JPanel card = UITheme.createCardPanel(14, 16, 12, 16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel tblTitle = new JLabel("Registered Platforms");
        tblTitle.setFont(UITheme.FONT_SECTION);
        tblTitle.setForeground(UITheme.TEXT_PRIMARY);

        JButton removeBtn = UITheme.createDangerOutlineButton("Remove Selected Platform");
        removeBtn.setPreferredSize(new Dimension(205, 36));
        removeBtn.addActionListener(e -> handleRemoveSelectedPlatform());

        topBar.add(tblTitle, BorderLayout.WEST);
        topBar.add(removeBtn, BorderLayout.EAST);
        card.add(topBar, BorderLayout.NORTH);

        String[] columns = {
                "LinkedList Node #",
                "Platform Name",
                "Audience & Content Focus",
                "Max Caption Length",
                "System Posts"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        platformTable = new JTable(tableModel);
        platformTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UITheme.styleTable(platformTable);
        platformTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        platformTable.getColumnModel().getColumn(1).setPreferredWidth(190);
        platformTable.getColumnModel().getColumn(2).setPreferredWidth(250);
        platformTable.getColumnModel().getColumn(3).setPreferredWidth(155);
        platformTable.getColumnModel().getColumn(4).setPreferredWidth(130);
        platformTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createRightAlignedRenderer());
        platformTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createRightAlignedRenderer());

        JScrollPane scrollPane = new JScrollPane(platformTable);
        scrollPane.setColumnHeaderView(platformTable.getTableHeader());
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_WHITE);
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    private JLabel createMutedLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        return lbl;
    }

    public final void refreshPlatformTable() {
        tableModel.setRowCount(0);
        LinkedList<Platform> platforms = controller.getPlatforms();

        int nodeIdx = 0;
        for (Platform platform : platforms) {
            int postCount = controller.countPostsUsingPlatform(platform.getName());
            tableModel.addRow(new Object[] {
                    "Node [" + nodeIdx + "]",
                    platform.getName(),
                    platform.getCategory(),
                    String.format("%,d chars", platform.getMaxCaptionLength()),
                    postCount
            });
            nodeIdx++;
        }

        countSummaryBadge.setText(platforms.size() + " Active Platform" + (platforms.size() == 1 ? "" : "s"));
    }

    private void handleAddPlatform() {
        try {
            Platform created = controller.addPlatform(
                    nameField.getText(),
                    categoryField.getText(),
                    maxLengthField.getText());
            nameField.setText("");
            categoryField.setText("Social Network");
            maxLengthField.setText("2200");
            JOptionPane.showMessageDialog(
                    this,
                    "Platform '" + created.getName()
                            + "' added to LinkedList<Platform> and is now available across all workspaces.",
                    "Platform Added",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Platform Validation Error",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to save platforms CSV:\n" + ex.getMessage(),
                    "Storage Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRemoveSelectedPlatform() {
        int selectedRow = platformTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a platform row from the table first.",
                    "No Platform Selected",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String platformName = tableModel.getValueAt(selectedRow, 1).toString();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to remove platform '" + platformName + "' from the system?",
                "Confirm Platform Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            controller.removePlatform(platformName);
            JOptionPane.showMessageDialog(
                    this,
                    "Platform '" + platformName + "' was removed from LinkedList<Platform>.",
                    "Platform Removed",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Cannot Remove Platform",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to update platforms CSV:\n" + ex.getMessage(),
                    "Storage Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
