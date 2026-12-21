package view;

import controller.PostController;
import controller.PostController.ValidationException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.IOException;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.Platform;
import model.Post;

/**
 * Screen 3: Add / Edit Post modal form dialog (plus read-only Post Details
 * view).
 *
 * <p>
 * Provides automatically generated Post IDs, dynamic Platform dropdown
 * populated
 * from {@code LinkedList<Platform>}, Content Type and Status selectors, quick
 * date
 * presets, live caption character counting, and comprehensive input validation.
 * </p>
 */
public class PostFormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final PostController controller;
    private final Post existingPost;
    private final boolean creatorMode;
    private Post savedPost = null;

    private JTextField postIdField;
    private JTextField titleField;
    private JComboBox<String> platformCombo;
    private JComboBox<String> contentTypeCombo;
    private JComboBox<String> statusCombo;
    private JTextField dateField;
    private JTextField engagementField;
    private JTextArea captionArea;
    private JLabel charCountLabel;
    private JLabel dateRuleHintLabel;

    /**
     * Constructs an Add or Edit Post modal dialog.
     *
     * @param owner        Parent window
     * @param controller   MVC PostController
     * @param existingPost {@code null} when creating a new post, or target Post
     *                     when editing
     */
    public PostFormDialog(Window owner, PostController controller, Post existingPost) {
        this(owner, controller, existingPost, false);
    }

    /**
     * Constructs an Add or Edit Post modal dialog with optional Non-Admin Creator
     * restrictions.
     *
     * @param owner        Parent window
     * @param controller   MVC PostController
     * @param existingPost {@code null} when creating a new post, or target Post
     *                     when editing
     * @param creatorMode  {@code true} when opened from Non-Admin
     *                     {@code UserDashboard}
     */
    public PostFormDialog(Window owner, PostController controller, Post existingPost, boolean creatorMode) {
        super(owner, existingPost == null
                ? (creatorMode ? "Submit Creator Draft / Scheduled Post" : "Create New Social Media Post")
                : "Edit Post — " + existingPost.getPostId(),
                ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.existingPost = existingPost;
        this.creatorMode = creatorMode;
        initializeUI();
        populateFields();
    }

    /**
     * @return Newly created or updated {@link Post}, or {@code null} if cancelled
     */
    public Post getSavedPost() {
        return savedPost;
    }

    private void initializeUI() {
        setSize(650, 620);
        setMinimumSize(new Dimension(590, 580));
        setLocationRelativeTo(getOwner());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_CANVAS);

        // Top Navy Header Banner
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.NAVY_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JLabel headerTitle = new JLabel(existingPost == null ? "Create New Post" : "Edit Existing Post");
        headerTitle.setFont(UITheme.FONT_TITLE);
        headerTitle.setForeground(Color.WHITE);

        JLabel headerSub = new JLabel(existingPost == null
                ? "Post ID is automatically generated. Fill in all required details below."
                : "Modify the post fields below. Previous state is saved to the Undo Stack.");
        headerSub.setFont(UITheme.FONT_SMALL);
        headerSub.setForeground(new Color(203, 213, 225));

        header.add(headerTitle, BorderLayout.NORTH);
        header.add(headerSub, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        // Main Form Card
        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.setBackground(UITheme.BG_CANVAS);
        formWrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));

        JPanel formCard = UITheme.createCardPanel(18, 22, 18, 22);
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: Post ID (Auto-generated) & Platform
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Post ID (Auto)"), gbc);

        postIdField = new JTextField();
        UITheme.styleTextField(postIdField);
        postIdField.setEditable(false);
        postIdField.setBackground(new Color(241, 245, 249));
        postIdField.setFont(UITheme.FONT_BOLD);
        gbc.gridx = 1;
        gbc.weightx = 0.45;
        formCard.add(postIdField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Platform *"), gbc);

        platformCombo = new JComboBox<>(controller.getPlatformNames());
        UITheme.styleComboBox(platformCombo);
        platformCombo.addActionListener(e -> updateCaptionCounter());
        gbc.gridx = 3;
        gbc.weightx = 0.55;
        formCard.add(platformCombo, gbc);

        // Row 1: Post Title (spans 3 columns)
        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Post Title *"), gbc);

        titleField = new JTextField();
        UITheme.styleTextField(titleField);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        formCard.add(titleField, gbc);
        gbc.gridwidth = 1;

        // Row 2: Content Type & Status
        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Content Type *"), gbc);

        contentTypeCombo = new JComboBox<>(Post.CONTENT_TYPES);
        UITheme.styleComboBox(contentTypeCombo);
        gbc.gridx = 1;
        gbc.weightx = 0.45;
        formCard.add(contentTypeCombo, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Status *"), gbc);

        String[] allowedStatuses = creatorMode ? new String[] { "Draft", "Scheduled" } : Post.STATUSES;
        statusCombo = new JComboBox<>(allowedStatuses);
        UITheme.styleComboBox(statusCombo);
        statusCombo.addActionListener(e -> updateDateRuleHint());
        gbc.gridx = 3;
        gbc.weightx = 0.55;
        formCard.add(statusCombo, gbc);

        // Row 3: Scheduled Date & Quick Date Presets
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Scheduled Date *"), gbc);

        dateField = new JTextField();
        UITheme.styleTextField(dateField);
        gbc.gridx = 1;
        gbc.weightx = 0.45;
        formCard.add(dateField, gbc);

        JPanel datePresets = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        datePresets.setOpaque(false);
        JButton todayBtn = createMiniChipButton("Today", 0);
        JButton tomorrowBtn = createMiniChipButton("+1 Day", 1);
        JButton nextWeekBtn = createMiniChipButton("+7 Days", 7);
        datePresets.add(todayBtn);
        datePresets.add(tomorrowBtn);
        datePresets.add(nextWeekBtn);

        gbc.gridx = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 0.55;
        formCard.add(datePresets, gbc);
        gbc.gridwidth = 1;

        // Row 4: Date Rule Hint & Engagement Score
        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Engagement Score *"), gbc);

        engagementField = new JTextField("0");
        UITheme.styleTextField(engagementField);
        gbc.gridx = 1;
        gbc.weightx = 0.45;
        formCard.add(engagementField, gbc);

        dateRuleHintLabel = new JLabel();
        dateRuleHintLabel.setFont(UITheme.FONT_SMALL);
        dateRuleHintLabel.setForeground(UITheme.PURPLE_TEXT);
        gbc.gridx = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 0.55;
        formCard.add(dateRuleHintLabel, gbc);
        gbc.gridwidth = 1;

        // Row 5: Caption header + Live character count
        gbc.gridy = 5;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        formCard.add(createFieldLabel("Caption *"), gbc);

        charCountLabel = new JLabel("0 / 2200 characters");
        charCountLabel.setFont(UITheme.FONT_SMALL);
        charCountLabel.setForeground(UITheme.TEXT_SECONDARY);
        JPanel captionMeta = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        captionMeta.setOpaque(false);
        captionMeta.add(charCountLabel);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        formCard.add(captionMeta, gbc);
        gbc.gridwidth = 1;

        // Row 6: Caption Multi-line TextArea
        captionArea = new JTextArea(6, 40);
        captionArea.setFont(UITheme.FONT_BODY);
        captionArea.setForeground(UITheme.TEXT_PRIMARY);
        captionArea.setLineWrap(true);
        captionArea.setWrapStyleWord(true);
        captionArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        captionArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCaptionCounter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCaptionCounter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCaptionCounter();
            }
        });

        JScrollPane captionScroll = new JScrollPane(captionArea);
        captionScroll.setBorder(BorderFactory.createLineBorder(UITheme.INPUT_BORDER, 1));
        captionScroll.setPreferredSize(new Dimension(480, 145));

        gbc.gridy = 6;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        formCard.add(captionScroll, gbc);

        formWrapper.add(formCard, BorderLayout.CENTER);
        root.add(formWrapper, BorderLayout.CENTER);

        // Footer Buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footer.setBackground(UITheme.CARD_WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createOutlineButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        JButton saveBtn = UITheme.createPrimaryButton(existingPost == null ? "Save Post" : "Update Post");
        saveBtn.setPreferredSize(new Dimension(140, 36));
        saveBtn.addActionListener(e -> handleSave());

        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

}
