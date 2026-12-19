package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Centralized design system and reusable Swing component styling utility
 * implementing the Midnight Navy, Crisp White, and Gold Accent aesthetic
 * for the Social Media Management System (SMMS).
 */
public final class UITheme {

    // Core Palette: Midnight Navy, Crisp White & Gold Accents
    public static final Color NAVY_DARK = new Color(11, 17, 32); // #0B1120 Sidebar & dark hero
    public static final Color NAVY_SURFACE = new Color(20, 28, 47); // #141C2F Sidebar dark cards & buttons
    public static final Color NAVY_HOVER = new Color(30, 41, 59); // #1E293B Hover state
    public static final Color NAVY_BORDER = new Color(36, 48, 72); // #243048 Subtle dark border

    public static final Color GOLD_PRIMARY = new Color(250, 204, 21); // #FACC15 Bright Gold active pill / CTA
    public static final Color GOLD_BUTTON = new Color(234, 179, 8); // #EAB308 Rich Gold button fill
    public static final Color GOLD_HOVER = new Color(202, 138, 4); // #CA8A04 Gold hover
    public static final Color GOLD_SOFT_BG = new Color(255, 251, 235); // #FFFBEB Warm cream tint
    public static final Color GOLD_SOFT_BORDER = new Color(253, 230, 138); // #FDE68A Warm gold border
    public static final Color GOLD_BADGE_BG = new Color(254, 243, 199); // #FEF3C7 Badge fill
    public static final Color GOLD_BADGE_FG = new Color(146, 64, 14); // #92400E Badge text

    // Admin Governance Violet / Midnight Indigo Palette
    public static final Color ADMIN_SIDEBAR_BG = new Color(14, 16, 36); // #0E1024 Deep Indigo-Obsidian
    public static final Color ADMIN_SIDEBAR_CARD = new Color(22, 25, 54); // #161936 Admin dark surface
    public static final Color ADMIN_SIDEBAR_HOVER = new Color(33, 37, 74); // #21254A Admin dark hover
    public static final Color ADMIN_SIDEBAR_BORDER = new Color(46, 51, 94);// #2E335E Subtle indigo border
    public static final Color ADMIN_VIOLET = new Color(124, 58, 237); // #7C3AED Vibrant Admin Violet
    public static final Color ADMIN_VIOLET_HOVER = new Color(109, 40, 217);// #6D28D9 Violet hover
    public static final Color ADMIN_VIOLET_SOFT = new Color(245, 243, 255);// #F5F3FF Soft violet tint
    public static final Color ADMIN_VIOLET_TEXT = new Color(91, 33, 182); // #5B21B6 Deep violet text
    public static final Color ADMIN_LAVENDER = new Color(196, 181, 253); // #C4B5FD Bright lavender accent

    // Accent Purple (kept for Scheduled pills & charts)
    public static final Color PURPLE_PRIMARY = new Color(91, 79, 233); // #5B4FE9
    public static final Color PURPLE_HOVER = new Color(73, 61, 212);
    public static final Color PURPLE_SOFT = new Color(237, 233, 254); // #EDE9FE
    public static final Color PURPLE_TEXT = new Color(88, 28, 135);

    public static final Color BG_CANVAS = new Color(248, 250, 252); // #F8FAFC Clean light workspace
    public static final Color CARD_WHITE = Color.WHITE; // #FFFFFF Pure white cards
    public static final Color ROW_ALT = new Color(250, 251, 253); // #FAFBFD Very subtle row tint
    public static final Color TABLE_HEADER_BG = new Color(248, 250, 252); // #F8FAFC Clean light table header
    public static final Color BORDER_COLOR = new Color(226, 232, 240); // #E2E8F0 Crisp 1px border
    public static final Color INPUT_BORDER = new Color(203, 213, 225); // #CBD5E1 Input border

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42); // #0F172A Slate 900
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);// #64748B Slate 500

    public static final Color DANGER_RED = new Color(220, 38, 38); // #DC2626
    public static final Color DANGER_HOVER = new Color(185, 28, 28); // #B91C1C

    // Status Pill Colours
    public static final Color STATUS_PUBLISHED_BG = new Color(220, 252, 231);
    public static final Color STATUS_PUBLISHED_FG = new Color(22, 101, 52);
    public static final Color STATUS_PUBLISHED_SOLID = new Color(22, 163, 74);

    public static final Color STATUS_SCHEDULED_BG = new Color(237, 233, 254);
    public static final Color STATUS_SCHEDULED_FG = new Color(91, 33, 182);
    public static final Color STATUS_SCHEDULED_SOLID = new Color(91, 79, 233);

    public static final Color STATUS_DRAFT_BG = new Color(254, 243, 199);
    public static final Color STATUS_DRAFT_FG = new Color(146, 64, 14);
    public static final Color STATUS_DRAFT_SOLID = new Color(250, 204, 21);

    // Typography
    public static final String FONT_FAMILY = "Segoe UI";
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_SECTION = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_KPI_VALUE = new Font(FONT_FAMILY, Font.BOLD, 28);
    public static final Font FONT_KPI_LABEL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 11);

    private UITheme() {
        // Utility class
    }

    public static void setupLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fallback cleanly
        }
        UIManager.put("OptionPane.background", CARD_WHITE);
        UIManager.put("Panel.background", CARD_WHITE);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BOLD);
        UIManager.put("ToolTip.font", FONT_SMALL);
        UIManager.put("ComboBox.background", CARD_WHITE);
        UIManager.put("ComboBox.foreground", TEXT_PRIMARY);
        UIManager.put("ComboBox.selectionBackground", GOLD_SOFT_BG);
        UIManager.put("ComboBox.selectionForeground", TEXT_PRIMARY);
    }

    /**
     * Creates a crisp white rounded card panel with subtle 1px border.
     */
    public static JPanel createCardPanel(int top, int left, int bottom, int right) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return card;
    }

    /**
     * Creates a vibrant Admin Violet primary CTA button (crisp white bold text on
     * violet).
     */
    public static JButton createAdminPrimaryButton(String text) {
        return createRoundedButton(text, ADMIN_VIOLET, ADMIN_VIOLET_HOVER, Color.WHITE, null);
    }

    /**
     * Creates a bright Gold primary CTA button (dark navy bold text on gold).
     */
    public static JButton createPrimaryButton(String text) {
        return createRoundedButton(text, GOLD_PRIMARY, GOLD_BUTTON, TEXT_PRIMARY, null);
    }

    /**
     * Creates a deep Midnight Navy secondary action button.
     */
    public static JButton createNavyButton(String text) {
        return createRoundedButton(text, NAVY_DARK, NAVY_HOVER, Color.WHITE, null);
    }

    /**
     * Creates a clean danger button (outline with crimson text, soft red hover).
     */
    public static JButton createDangerOutlineButton(String text) {
        return createRoundedButton(text, CARD_WHITE, new Color(254, 242, 242), DANGER_RED, new Color(252, 165, 165));
    }

    /**
     * Creates a solid crimson danger button.
     */
    public static JButton createDangerButton(String text) {
        return createRoundedButton(text, DANGER_RED, DANGER_HOVER, Color.WHITE, null);
    }

    /**
     * Creates a clean white outline button with slate border and dark navy text.
     */
    public static JButton createOutlineButton(String text) {
        return createRoundedButton(text, CARD_WHITE, new Color(241, 245, 249), TEXT_PRIMARY, INPUT_BORDER);
    }

    /**
     * Creates a warm cream pill button (used for Quick Demo Fill on LoginScreen).
     */
    public static JButton createCreamPillButton(String text) {
        return createRoundedButton(text, new Color(254, 243, 199), new Color(253, 230, 138),
                new Color(120, 53, 15), new Color(245, 158, 11));
    }

    private static JButton createRoundedButton(String text,
            Color normalBg,
            Color hoverBg,
            Color fgColor,
            Color borderColor) {
        JButton button = new JButton(text) {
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

                if (!isEnabled()) {
                    g2.setColor(new Color(226, 232, 240));
                } else if (getModel().isPressed()) {
                    g2.setColor(hoverBg.darker());
                } else if (hovered) {
                    g2.setColor(hoverBg);
                } else {
                    g2.setColor(normalBg);
                }
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

                if (borderColor != null) {
                    g2.setColor(borderColor);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                }

                g2.setFont(getFont());
                g2.setColor(isEnabled() ? fgColor : TEXT_SECONDARY);
                FontMetrics fm = g2.getFontMetrics();
                int textX = (getWidth() - fm.stringWidth(getText())) / 2;
                int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), Math.max(8, textX), textY);
                g2.dispose();
            }
        };
        button.setFont(FONT_BOLD);
        button.setForeground(fgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(8, 16, 8, 16));
        int prefWidth = button.getFontMetrics(FONT_BOLD).stringWidth(text) + 34;
        button.setPreferredSize(new Dimension(Math.max(96, prefWidth), 36));
        return button;
    }

    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(CARD_WHITE);
        Border outer = BorderFactory.createLineBorder(INPUT_BORDER, 1);
        Border inner = BorderFactory.createEmptyBorder(6, 12, 6, 12);
        field.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        field.setPreferredSize(new Dimension(180, 36));
    }

    public static void styleComboBox(JComboBox<?> comboBox) {
        comboBox.setFont(FONT_BODY);
        comboBox.setForeground(TEXT_PRIMARY);
        comboBox.setBackground(CARD_WHITE);
        comboBox.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        comboBox.setPreferredSize(new Dimension(175, 36));
    }

    /**
     * Styles a JTable with the modern clean light header (#F8FAFC), generous 44px
     * rows,
     * crisp horizontal dividers, and soft cream/gold row selection highlight.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(CARD_WHITE);
        table.setRowHeight(44);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(241, 245, 249));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(GOLD_SOFT_BG);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 42));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus,
                    int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                lbl.setBackground(TABLE_HEADER_BG);
                lbl.setForeground(new Color(51, 65, 85));
                lbl.setFont(FONT_BOLD);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                return lbl;
            }
        });

        DefaultTableCellRenderer paddedRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus,
                    int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    lbl.setBackground(GOLD_SOFT_BG);
                    lbl.setForeground(TEXT_PRIMARY);
                } else {
                    lbl.setBackground(CARD_WHITE);
                    lbl.setForeground(column == 2 ? TEXT_SECONDARY : TEXT_PRIMARY);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (value != null) {
                    lbl.setToolTipText(value.toString());
                }
                return lbl;
            }
        };
        table.setDefaultRenderer(Object.class, paddedRenderer);
    }

    /**
     * Soft tinted status badge renderer (used on Search & Sort and Home).
     */
    public static DefaultTableCellRenderer createStatusBadgeRenderer() {
        return createStatusBadgeRenderer(false);
    }

    /**
     * Status pill renderer supporting either soft pastel pills or vibrant solid
     * pills (Post Management).
     */
    public static DefaultTableCellRenderer createStatusBadgeRenderer(boolean solidStyle) {
        return new DefaultTableCellRenderer() {
            private String currentStatus = "";
            private boolean rowSelected = false;

            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus,
                    int row, int column) {
                this.currentStatus = value != null ? value.toString() : "";
                this.rowSelected = isSelected;
                JComponent wrapper = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                        g2.setColor(rowSelected ? GOLD_SOFT_BG : CARD_WHITE);
                        g2.fillRect(0, 0, getWidth(), getHeight());

                        Color pillBg;
                        Color pillFg;
                        if (solidStyle) {
                            if ("Published".equalsIgnoreCase(currentStatus)) {
                                pillBg = STATUS_PUBLISHED_SOLID;
                                pillFg = Color.WHITE;
                            } else if ("Scheduled".equalsIgnoreCase(currentStatus)) {
                                pillBg = STATUS_SCHEDULED_SOLID;
                                pillFg = Color.WHITE;
                            } else {
                                pillBg = STATUS_DRAFT_SOLID;
                                pillFg = TEXT_PRIMARY;
                            }
                        } else {
                            if ("Published".equalsIgnoreCase(currentStatus)) {
                                pillBg = STATUS_PUBLISHED_BG;
                                pillFg = STATUS_PUBLISHED_FG;
                            } else if ("Scheduled".equalsIgnoreCase(currentStatus)) {
                                pillBg = STATUS_SCHEDULED_BG;
                                pillFg = STATUS_SCHEDULED_FG;
                            } else {
                                pillBg = STATUS_DRAFT_BG;
                                pillFg = STATUS_DRAFT_FG;
                            }
                        }

                        g2.setFont(FONT_BADGE);
                        FontMetrics fm = g2.getFontMetrics();
                        int pillW = Math.min(getWidth() - 10, Math.max(76, fm.stringWidth(currentStatus) + 22));
                        int pillH = 24;
                        int pillX = (getWidth() - pillW) / 2;
                        int pillY = (getHeight() - pillH) / 2;

                        g2.setColor(pillBg);
                        g2.fillRoundRect(pillX, pillY, pillW, pillH, 12, 12);

                        g2.setColor(pillFg);
                        int textX = pillX + (pillW - fm.stringWidth(currentStatus)) / 2;
                        int textY = pillY + (pillH - fm.getHeight()) / 2 + fm.getAscent();
                        g2.drawString(currentStatus, textX, textY);
                        g2.dispose();
                    }
                };
                wrapper.setOpaque(true);
                return wrapper;
            }
        };
    }

    public static DefaultTableCellRenderer createRightAlignedRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus,
                    int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                lbl.setFont(FONT_BOLD);
                lbl.setBackground(isSelected ? GOLD_SOFT_BG : CARD_WHITE);
                lbl.setForeground(TEXT_PRIMARY);
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 16));
                return lbl;
            }
        };
    }

    // =========================================================================
    // PLATFORM BRAND COLORS, VECTOR ICONS & USER AVATAR HELPERS
    // =========================================================================

    public static Color getPlatformBrandColor(String platformName) {
        if (platformName == null) {
            return PURPLE_PRIMARY;
        }
        String lower = platformName.toLowerCase();
        if (lower.contains("instagram")) {
            return new Color(225, 48, 108); // #E1306C
        }
        if (lower.contains("facebook")) {
            return new Color(24, 119, 242); // #1877F2
        }
        if (lower.contains("youtube")) {
            return new Color(239, 14, 14); // #EF0E0E
        }
        if (lower.contains("tiktok") || lower.contains("twitter") || lower.equals("x")) {
            return new Color(15, 17, 21); // #0F1115
        }
        if (lower.contains("linkedin")) {
            return new Color(10, 102, 194); // #0A66C2
        }
        return PURPLE_PRIMARY;
    }

    /**
     * Creates a circular user monogram avatar component with customizable ring
     * color.
     */
    public static JComponent createUserAvatar(String fullName, int size) {
        return createUserAvatar(fullName, size, GOLD_PRIMARY);
    }

    public static JComponent createUserAvatar(String fullName, int size, Color ringColor) {
        String initials = extractInitials(fullName);
        JComponent avatar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(NAVY_SURFACE);
                g2.fillOval(0, 0, size - 1, size - 1);
                g2.setColor(ringColor);
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawOval(1, 1, size - 3, size - 3);
                g2.setFont(new Font(FONT_FAMILY, Font.BOLD, Math.max(10, size / 3 + 1)));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Color.WHITE);
                g2.drawString(initials,
                        (size - fm.stringWidth(initials)) / 2,
                        (size - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(size, size));
        avatar.setMinimumSize(new Dimension(size, size));
        avatar.setMaximumSize(new Dimension(size, size));
        return avatar;
    }

    private static String extractInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /**
     * Paints a smooth mini sparkline curve with an accent dot at the endpoint (for
     * KPI cards).
     */
    public static void paintMiniSparkline(Graphics2D g2, int x, int y, int w, int h,
            double[] points, Color lineColor) {
        if (points == null || points.length < 2) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int n = points.length;
        float stepX = (float) w / (n - 1);

        Path2D.Float path = new Path2D.Float();
        float[] px = new float[n];
        float[] py = new float[n];
        for (int i = 0; i < n; i++) {
            px[i] = x + i * stepX;
            py[i] = y + (float) ((1.0 - points[i]) * h);
        }

        path.moveTo(px[0], py[0]);
        for (int i = 0; i < n - 1; i++) {
            float midX = (px[i] + px[i + 1]) / 2f;
            path.curveTo(midX, py[i], midX, py[i + 1], px[i + 1], py[i + 1]);
        }

        // Soft vertical gradient fill under curve
        Path2D.Float fill = (Path2D.Float) path.clone();
        fill.lineTo(px[n - 1], y + h);
        fill.lineTo(px[0], y + h);
        fill.closePath();
        g2.setPaint(
                new GradientPaint(x, y, new Color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), 45),
                        x, y + h, new Color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), 0)));
        g2.fill(fill);

        // Crisp curve stroke
        g2.setColor(lineColor);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        // Endpoint dot
        g2.fillOval((int) px[n - 1] - 3, (int) py[n - 1] - 3, 7, 7);
    }
}
