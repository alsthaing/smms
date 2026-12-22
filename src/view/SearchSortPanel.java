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

}
