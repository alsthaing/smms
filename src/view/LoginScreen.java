package view;

import controller.PostController;
import controller.PostController.ValidationException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import model.User;

/**
 * Fixed-size split-panel Role-Based Sign-In and Registration screen for SMMS.
 *
 * <p>
 * Left panel renders the pre-rendered hero image
 * ({@code /assets/login_hero.png});
 * right panel provides Quick Demo Fill, credential inputs, Sign In, and
 * New Account Registration. Window resizing is disabled
 * ({@code setResizable(false)}).
 * </p>
 */
public class LoginScreen extends JFrame {

    private static final long serialVersionUID = 1L;

    private final PostController controller;
    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginScreen(PostController controller) {
        super("Social Media Management System (SMMS) — Sign In");
        this.controller = controller;
        initializeUI();
    }

    private void initializeUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 600);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(new BrandHeroImagePanel());
        root.add(buildFormPanel());

        setContentPane(root);
    }

    /**
     * Left Hero Panel rendering the bundled {@code /assets/login_hero.png} image.
     */
    private static class BrandHeroImagePanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final BufferedImage heroImage;

        BrandHeroImagePanel() {
            setBackground(UITheme.NAVY_DARK);
            this.heroImage = loadHeroImage();
        }

        private static BufferedImage loadHeroImage() {
            try (InputStream is = LoginScreen.class.getResourceAsStream("/assets/login_hero.png")) {
                if (is != null) {
                    return ImageIO.read(is);
                }
            } catch (IOException ignored) {
                // Fallback to disk path below
            }
            File fallback = new File("src/assets/login_hero.png");
            if (fallback.exists()) {
                try {
                    return ImageIO.read(fallback);
                } catch (IOException ignored) {
                    // Handled cleanly in paintComponent
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (heroImage != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.drawImage(heroImage, 0, 0, getWidth(), getHeight(), null);
                g2.dispose();
            }
        }
    }

    private JPanel buildFormPanel() {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(new Color(255, 253, 247));
        container.setBorder(BorderFactory.createEmptyBorder(34, 48, 22, 48));

        JPanel formBox = new JPanel(new GridBagLayout());
        formBox.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel heading = new JLabel("Sign In to SMMS");
        heading.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));
        heading.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formBox.add(heading, gbc);

        // Quick Demo Fill Warm Cream Card
        JPanel demoCard = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.GOLD_SOFT_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(UITheme.GOLD_SOFT_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        demoCard.setOpaque(false);
        demoCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));

        JLabel demoTitle = new JLabel("Quick Demo Fill");
        demoTitle.setFont(UITheme.FONT_BOLD);
        demoTitle.setForeground(UITheme.TEXT_PRIMARY);

        JPanel demoButtons = new JPanel(new GridLayout(1, 2, 10, 0));
        demoButtons.setOpaque(false);

        JButton demoUserBtn = UITheme.createCreamPillButton("Demo User (creator)");
        demoUserBtn.setPreferredSize(new Dimension(170, 34));
        demoUserBtn.addActionListener(e -> {
            usernameField.setText("creator");
            passwordField.setText("user123");
            attemptLogin();
        });

        JButton demoAdminBtn = UITheme.createCreamPillButton("Demo Admin (admin)");
        demoAdminBtn.setPreferredSize(new Dimension(170, 34));
        demoAdminBtn.addActionListener(e -> {
            usernameField.setText("admin");
            passwordField.setText("admin123");
            attemptLogin();
        });

        demoButtons.add(demoUserBtn);
        demoButtons.add(demoAdminBtn);
        demoCard.add(demoTitle, BorderLayout.NORTH);
        demoCard.add(demoButtons, BorderLayout.CENTER);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 20, 0);
        formBox.add(demoCard, gbc);

        // Username
        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(UITheme.FONT_BOLD);
        userLabel.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 6, 0);
        formBox.add(userLabel, gbc);

        usernameField = new JTextField("creator");
        UITheme.styleTextField(usernameField);
        usernameField.setPreferredSize(new Dimension(260, 40));
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 14, 0);
        formBox.add(usernameField, gbc);

        // Password
        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(UITheme.FONT_BOLD);
        passLabel.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 6, 0);
        formBox.add(passLabel, gbc);

        passwordField = new JPasswordField("user123");
        UITheme.styleTextField(passwordField);
        passwordField.setPreferredSize(new Dimension(260, 40));
        char defaultEcho = passwordField.getEchoChar();
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 8, 0);
        formBox.add(passwordField, gbc);

        // Show password + Forgot password? row
        JPanel optionsRow = new JPanel(new BorderLayout());
        optionsRow.setOpaque(false);

        JCheckBox showPasswordCheck = new JCheckBox("Show password");
        showPasswordCheck.setFont(UITheme.FONT_SMALL);
        showPasswordCheck.setForeground(UITheme.TEXT_SECONDARY);
        showPasswordCheck.setOpaque(false);
        showPasswordCheck.setFocusPainted(false);
        showPasswordCheck.addActionListener(
                e -> passwordField.setEchoChar(showPasswordCheck.isSelected() ? (char) 0 : defaultEcho));

        JLabel forgotLink = new JLabel("Forgot password?");
        forgotLink.setFont(UITheme.FONT_SMALL);
        forgotLink.setForeground(new Color(161, 98, 7));
        forgotLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JOptionPane.showMessageDialog(
                        LoginScreen.this,
                        "Demo Accounts:\n- Social Media User: creator / user123\n- Administrator: admin / admin123\n\n"
                                + "For custom accounts, ask an Administrator to reset your password in User Management.",
                        "Password Assistance",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });

        optionsRow.add(showPasswordCheck, BorderLayout.WEST);
        optionsRow.add(forgotLink, BorderLayout.EAST);

        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 18, 0);
        formBox.add(optionsRow, gbc);

        // Full-width Gold Sign In Button
        JButton signInBtn = UITheme.createPrimaryButton("Sign In  →");
        signInBtn.setPreferredSize(new Dimension(320, 42));
        signInBtn.addActionListener(e -> attemptLogin());
        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 10, 0);
        formBox.add(signInBtn, gbc);

        // Full-width White Outline Register New Account Button
        JButton registerBtn = UITheme.createOutlineButton("Register New Account");
        registerBtn.setPreferredSize(new Dimension(320, 42));
        registerBtn.addActionListener(e -> openRegisterUserDialog());
        gbc.gridy = 9;
        gbc.insets = new Insets(0, 0, 0, 0);
        formBox.add(registerBtn, gbc);

        getRootPane().setDefaultButton(signInBtn);

        container.add(formBox, BorderLayout.CENTER);

        return container;
    }

}
