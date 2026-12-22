package view;

import controller.PostController;
import controller.PostController.QueryResult;
import controller.PostController.SearchMode;
import controller.PostController.SortOption;
import controller.PostController.ValidationException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.Post;
import model.PostRepository.SortAlgorithm;

/**
 * Creator Screen 3: Standalone Search, Filter &amp; Sort Studio.
 *
 * <p>
 * Matches the clean white header + unified Search &amp; Filter / Sorting &amp;
 * Algorithm
 * card + clean light-header results JTable design.
 * </p>
 */
public class SearchSortPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PostController controller;

    private JComboBox<SearchMode> searchModeCombo;
    private JTextField searchQueryField;
    private JComboBox<String> platformFilterCombo;
    private JComboBox<String> statusFilterCombo;

    private JComboBox<SortAlgorithm> sortAlgorithmCombo;
    private JComboBox<SortOption> sortOptionCombo;
    private SortOption activeSortOption = null;

    private JLabel queryStatusLabel;
    private DefaultTableModel resultsTableModel;
    private JTable resultsTable;
    private boolean suppressFilterEvents = false;

    public SearchSortPanel(PostController controller) {
        this.controller = controller;
        initializeUI();
        executeQuery(false);
    }

    private void initializeUI() {
        setBackground(UITheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // 1. Clean White Top Header Bar
        add(buildHeaderBar(), BorderLayout.NORTH);

        // 2. Padded Body: Controls Card + Dedicated Results Table Card
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBackground(UITheme.BG_CANVAS);
        body.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        body.add(buildControlsCard(), BorderLayout.NORTH);
        body.add(buildResultsTableCard(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UITheme.CARD_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Search, Filter & Sort Studio");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);

        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(2));

        JButton inspectBtn = UITheme.createOutlineButton("View Details");
        inspectBtn.setPreferredSize(new Dimension(118, 36));
        inspectBtn.addActionListener(e -> inspectSelectedPost());

        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        rightWrap.setOpaque(false);
        rightWrap.add(inspectBtn);

        header.add(titleStack, BorderLayout.CENTER);
        header.add(rightWrap, BorderLayout.EAST);
        return header;
    }

    private JPanel buildControlsCard() {
        JPanel card = UITheme.createCardPanel(18, 20, 18, 20);
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Section 1 Heading: Search & Filter
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 5;
        gbc.insets = new Insets(0, 4, 10, 4);
        JLabel sec1 = new JLabel("Search & Filter");
        sec1.setFont(UITheme.FONT_SECTION);
        sec1.setForeground(UITheme.TEXT_PRIMARY);
        card.add(sec1, gbc);
        gbc.gridwidth = 1;

        // Labels Row for Search & Filter
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 4, 4, 6);
        gbc.gridx = 0;
        gbc.weightx = 0.24;
        card.add(createMutedLabel("Search Mode"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.28;
        card.add(createMutedLabel("Search Query"), gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.17;
        card.add(createMutedLabel("Platform"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.16;
        card.add(createMutedLabel("Status"), gbc);

        gbc.gridx = 4;
        gbc.weightx = 0.15;
        card.add(new JLabel(""), gbc);

        // Inputs Row for Search & Filter
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 4, 16, 6);

        searchModeCombo = new JComboBox<>(SearchMode.values());
        UITheme.styleComboBox(searchModeCombo);
        searchModeCombo.setPreferredSize(new Dimension(210, 36));
        searchModeCombo.addActionListener(e -> updateQueryPlaceholderHint());
        gbc.gridx = 0;
        gbc.weightx = 0.24;
        card.add(searchModeCombo, gbc);

        searchQueryField = new JTextField();
        UITheme.styleTextField(searchQueryField);
        searchQueryField.setPreferredSize(new Dimension(220, 36));
        searchQueryField.addActionListener(e -> executeQuery(true));
        gbc.gridx = 1;
        gbc.weightx = 0.28;
        card.add(searchQueryField, gbc);

        platformFilterCombo = new JComboBox<>();
        UITheme.styleComboBox(platformFilterCombo);
        platformFilterCombo.setPreferredSize(new Dimension(145, 36));
        refreshPlatformFilterItems();
        platformFilterCombo.addActionListener(e -> {
            if (!suppressFilterEvents) {
                executeQuery(false);
            }
        });
        gbc.gridx = 2;
        gbc.weightx = 0.17;
        card.add(platformFilterCombo, gbc);

        String[] statusOptions = new String[Post.STATUSES.length + 1];
        statusOptions[0] = "All Statuses";
        System.arraycopy(Post.STATUSES, 0, statusOptions, 1, Post.STATUSES.length);
        statusFilterCombo = new JComboBox<>(statusOptions);
        UITheme.styleComboBox(statusFilterCombo);
        statusFilterCombo.setPreferredSize(new Dimension(135, 36));
        statusFilterCombo.addActionListener(e -> {
            if (!suppressFilterEvents) {
                executeQuery(false);
            }
        });
        gbc.gridx = 3;
        gbc.weightx = 0.16;
        card.add(statusFilterCombo, gbc);

        JPanel searchBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        searchBtns.setOpaque(false);
        JButton searchBtn = UITheme.createPrimaryButton("Search");
        searchBtn.setPreferredSize(new Dimension(84, 36));
        searchBtn.addActionListener(e -> executeQuery(true));
        JButton clearBtn = UITheme.createOutlineButton("Reset");
        clearBtn.setPreferredSize(new Dimension(78, 36));
        clearBtn.addActionListener(e -> resetFiltersAndSort());
        searchBtns.add(searchBtn);
        searchBtns.add(clearBtn);
        gbc.gridx = 4;
        gbc.weightx = 0.15;
        card.add(searchBtns, gbc);

        // Section 2 Heading: Sorting & Algorithm
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 5;
        gbc.insets = new Insets(2, 4, 10, 4);
        JLabel sec2 = new JLabel("Sorting & Algorithm");
        sec2.setFont(UITheme.FONT_SECTION);
        sec2.setForeground(UITheme.TEXT_PRIMARY);
        card.add(sec2, gbc);
        gbc.gridwidth = 1;

        // Labels Row for Sorting
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 4, 4, 6);
        gbc.gridx = 0;
        gbc.weightx = 0.24;
        card.add(createMutedLabel("Algorithm"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.28;
        card.add(createMutedLabel("Sort By"), gbc);

        // Controls Row for Sorting
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 4, 2, 6);

        sortAlgorithmCombo = new JComboBox<>(SortAlgorithm.values());
        UITheme.styleComboBox(sortAlgorithmCombo);
        sortAlgorithmCombo.setPreferredSize(new Dimension(210, 36));
        gbc.gridx = 0;
        gbc.weightx = 0.24;
        card.add(sortAlgorithmCombo, gbc);

        sortOptionCombo = new JComboBox<>(SortOption.values());
        UITheme.styleComboBox(sortOptionCombo);
        sortOptionCombo.setPreferredSize(new Dimension(220, 36));
        gbc.gridx = 1;
        gbc.weightx = 0.28;
        card.add(sortOptionCombo, gbc);

        JButton applySortBtn = UITheme.createNavyButton("Apply Sort");
        applySortBtn.setPreferredSize(new Dimension(128, 36));
        applySortBtn.addActionListener(e -> {
            activeSortOption = (SortOption) sortOptionCombo.getSelectedItem();
            executeQuery(false);
        });
        gbc.gridx = 2;
        gbc.weightx = 0.17;
        card.add(applySortBtn, gbc);

        queryStatusLabel = new JLabel("● My Posts");
        queryStatusLabel.setFont(UITheme.FONT_SMALL);
        queryStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        queryStatusLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        gbc.gridx = 3;
        gbc.gridwidth = 2;
        gbc.weightx = 0.31;
        card.add(queryStatusLabel, gbc);
        gbc.gridwidth = 1;

        updateQueryPlaceholderHint();
        return card;
    }

    private JPanel buildResultsTableCard() {
        JPanel tableCard = UITheme.createCardPanel(6, 6, 6, 6);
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

        resultsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        resultsTable = new JTable(resultsTableModel);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UITheme.styleTable(resultsTable);

        resultsTable.getColumnModel().getColumn(0).setMinWidth(88);
        resultsTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        resultsTable.getColumnModel().getColumn(1).setPreferredWidth(170);
        resultsTable.getColumnModel().getColumn(2).setPreferredWidth(185);
        resultsTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        resultsTable.getColumnModel().getColumn(4).setPreferredWidth(128);
        resultsTable.getColumnModel().getColumn(5).setPreferredWidth(138);
        resultsTable.getColumnModel().getColumn(6).setPreferredWidth(105);
        resultsTable.getColumnModel().getColumn(7).setPreferredWidth(160);

        resultsTable.getColumnModel().getColumn(6).setCellRenderer(UITheme.createStatusBadgeRenderer(false));
        resultsTable.getColumnModel().getColumn(7).setCellRenderer(UITheme.createRightAlignedRenderer());

        resultsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && resultsTable.getSelectedRow() >= 0) {
                    inspectSelectedPost();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(resultsTable);
        scroll.setColumnHeaderView(resultsTable.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CARD_WHITE);

        tableCard.add(scroll, BorderLayout.CENTER);
        return tableCard;
    }

    private JLabel createMutedLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        return lbl;
    }

    private void updateQueryPlaceholderHint() {
        SearchMode selected = (SearchMode) searchModeCombo.getSelectedItem();
        if (selected == SearchMode.DATE_LINEAR || selected == SearchMode.DATE_BINARY) {
            searchQueryField.setToolTipText("Enter scheduled date in YYYY-MM-DD format (e.g., 2026-12-26)");
        } else if (selected == SearchMode.EXACT_TITLE_BINARY) {
            searchQueryField.setToolTipText("Enter exact full post title (case-insensitive Binary Search)");
        } else if (selected == SearchMode.CAPTION_LINEAR) {
            searchQueryField.setToolTipText("Enter keyword or phrase to search inside post captions");
        } else {
            searchQueryField.setToolTipText("Enter partial title keyword (case-insensitive Linear Search)");
        }
    }

    public void setQuickQueryAndRun(String query) {
        searchQueryField.setText(query != null ? query : "");
        searchModeCombo.setSelectedItem(SearchMode.PARTIAL_TITLE_LINEAR);
        executeQuery(false);
    }

    public void refreshPlatformFilterItems() {
        if (platformFilterCombo == null) {
            return;
        }
        suppressFilterEvents = true;
        try {
            String previousSelection = (String) platformFilterCombo.getSelectedItem();
            String[] names = controller.getPlatformNames();
            String[] items = new String[names.length + 1];
            items[0] = "All Platforms";
            System.arraycopy(names, 0, items, 1, names.length);

            platformFilterCombo.setModel(new DefaultComboBoxModel<>(items));
            if (previousSelection != null) {
                for (String item : items) {
                    if (item.equalsIgnoreCase(previousSelection)) {
                        platformFilterCombo.setSelectedItem(item);
                        return;
                    }
                }
            }
            platformFilterCombo.setSelectedIndex(0);
        } finally {
            suppressFilterEvents = false;
        }
    }

    public void focusSearchField() {
        searchQueryField.requestFocusInWindow();
        searchQueryField.selectAll();
    }

    public void resetFiltersAndSort() {
        suppressFilterEvents = true;
        try {
            searchQueryField.setText("");
            searchModeCombo.setSelectedIndex(0);
            if (platformFilterCombo.getItemCount() > 0) {
                platformFilterCombo.setSelectedIndex(0);
            }
            if (statusFilterCombo.getItemCount() > 0) {
                statusFilterCombo.setSelectedIndex(0);
            }
            activeSortOption = null;
        } finally {
            suppressFilterEvents = false;
        }
        executeQuery(false);
    }

    public final void executeQuery(boolean showUserDialogOnNotFoundOrError) {
        if (resultsTableModel == null) {
            return;
        }
        SearchMode mode = (SearchMode) searchModeCombo.getSelectedItem();
        String query = searchQueryField.getText();
        String platform = (String) platformFilterCombo.getSelectedItem();
        String status = (String) statusFilterCombo.getSelectedItem();
        SortAlgorithm algorithm = (SortAlgorithm) sortAlgorithmCombo.getSelectedItem();

        try {
            QueryResult result = controller.executeSearchFilterSort(
                    mode, query, platform, status, algorithm, activeSortOption);
            queryStatusLabel.setText("●  " + result.getSummaryMessage());
            queryStatusLabel.setForeground(new Color(161, 98, 7));
            populateResultsTable(result.getPosts());

            if (showUserDialogOnNotFoundOrError && result.isBinarySearchNotFound()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Binary Search completed in " + result.getElapsedMicros() + " µs:\n"
                                + "No exact match found for \"" + query.trim() + "\".\n\n"
                                + "Tip: Switch to 'Partial Title (Linear Search)' to match keywords.",
                        "Binary Search — No Exact Match",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (ValidationException ex) {
            if (showUserDialogOnNotFoundOrError) {
                JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Search Validation Error",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void populateResultsTable(ArrayList<Post> posts) {
        resultsTableModel.setRowCount(0);
        for (Post post : posts) {
            String singleLineCaption = post.getCaption() != null
                    ? post.getCaption().replace('\n', ' ').replace('\r', ' ')
                    : "";
            resultsTableModel.addRow(new Object[] {
                    post.getPostId(),
                    post.getTitle(),
                    singleLineCaption,
                    post.getPlatform(),
                    post.getContentType(),
                    post.getFormattedDate(),
                    post.getStatus(),
                    String.format("%,d", post.getEngagementScore())
            });
        }
    }

    private void inspectSelectedPost() {
        int row = resultsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a post row from the Search & Sort results table to view its full details.",
                    "No Result Selected",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String postId = resultsTableModel.getValueAt(row, 0).toString();
        Post post = controller.getPostById(postId);
        if (post != null) {
            Window owner = SwingUtilities.getWindowAncestor(this);
            PostFormDialog.showPostDetailsDialog(owner, post);
        }
    }
}
