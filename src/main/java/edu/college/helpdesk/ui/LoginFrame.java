package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AuthService;
import edu.college.helpdesk.util.AdminProvisioningUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Authentication Entry Frame.
 * Authenticates users against the database and routes based on role:
 * - ADMIN -> AdminDashboardFrame
 * - STUDENT -> StudentDashboardFrame
 */
public class LoginFrame extends JFrame {

    private static final Color BG_MAIN = new Color(248, 250, 252);
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_COLOR = new Color(226, 232, 240);
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);
    private static final Color PRIMARY_BLUE_HOVER = new Color(29, 78, 216);

    private final AuthService authService;

    private JTextField txtEmail;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private JButton btnRegister;
    private JLabel lblStatus;
    private JPanel setupBanner;

    public LoginFrame() {
        this(new AuthService());
    }

    public LoginFrame(AuthService authService) {
        this.authService = authService != null ? authService : new AuthService();
        initUI();
        checkAdminSetupAsync();
    }

    private void initUI() {
        setTitle("Sign In - Online Student Helpdesk");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(520, 580));
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);

        // Header
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(new Color(15, 23, 42)); // Slate 900
        header.setBorder(new EmptyBorder(26, 28, 24, 28));

        JLabel title = new JLabel("Online Student Helpdesk");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("College Service Desk & Administrative Portal");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(new Color(148, 163, 184)); // Slate 400

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        // Center Wrapper
        JPanel centerWrapper = new JPanel(new BorderLayout(0, 10));
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(new EmptyBorder(16, 24, 16, 24));

        // Setup notification banner (visible if no admin exists)
        setupBanner = createSetupBanner();
        setupBanner.setVisible(false);
        centerWrapper.add(setupBanner, BorderLayout.NORTH);

        // Form Card
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(24, 24, 20, 24)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Email field
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 1.0;
        JLabel lblEmail = new JLabel("Email Address:");
        lblEmail.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblEmail.setForeground(TEXT_MAIN);
        card.add(lblEmail, gbc);

        gbc.gridy = 1;
        txtEmail = new JTextField();
        txtEmail.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtEmail.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(8, 10, 8, 10)));
        txtEmail.addActionListener(e -> handleLogin());
        card.add(txtEmail, gbc);

        // Password field
        gbc.gridy = 2;
        JLabel lblPass = new JLabel("Password:");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblPass.setForeground(TEXT_MAIN);
        card.add(lblPass, gbc);

        gbc.gridy = 3;
        txtPassword = new JPasswordField();
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtPassword.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(8, 10, 8, 10)));
        txtPassword.addActionListener(e -> handleLogin());
        card.add(txtPassword, gbc);

        // Status label
        gbc.gridy = 4;
        lblStatus = new JLabel(" ");
        lblStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatus.setForeground(new Color(220, 38, 38));
        card.add(lblStatus, gbc);

        // Sign In Button
        gbc.gridy = 5;
        btnLogin = new JButton("Sign In");
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setBackground(PRIMARY_BLUE);
        btnLogin.setFocusPainted(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(10, 20, 10, 20)
        ));
        btnLogin.addActionListener(e -> handleLogin());
        card.add(btnLogin, gbc);

        centerWrapper.add(card, BorderLayout.CENTER);
        root.add(centerWrapper, BorderLayout.CENTER);

        // Footer Actions
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 14));
        footer.setBackground(BG_CARD);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JLabel lblNoAccount = new JLabel("Don't have a student account?");
        lblNoAccount.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblNoAccount.setForeground(TEXT_MUTED);

        btnRegister = new JButton("Register Now");
        btnRegister.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnRegister.setForeground(PRIMARY_BLUE);
        btnRegister.setContentAreaFilled(false);
        btnRegister.setBorderPainted(false);
        btnRegister.setFocusPainted(false);
        btnRegister.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRegister.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });

        footer.add(lblNoAccount);
        footer.add(btnRegister);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createSetupBanner() {
        JPanel banner = new JPanel(new BorderLayout(8, 0));
        banner.setBackground(new Color(254, 243, 199)); // Amber 100
        banner.setBorder(new CompoundBorder(
                new LineBorder(new Color(245, 158, 11), 1, true), // Amber 500
                new EmptyBorder(8, 12, 8, 12)
        ));

        JLabel bannerText = new JLabel("<html><b>Setup Notice:</b> No admin account found. Run Admin Setup Utility to initialize administrator.</html>");
        bannerText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bannerText.setForeground(new Color(146, 64, 14)); // Amber 800

        JButton btnSetup = new JButton("Setup Admin");
        btnSetup.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnSetup.setForeground(Color.WHITE);
        btnSetup.setBackground(new Color(217, 119, 6)); // Amber 600
        btnSetup.setFocusPainted(false);
        btnSetup.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSetup.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnSetup.addActionListener(e -> AdminProvisioningUtil.runGuiSetup());

        banner.add(bannerText, BorderLayout.CENTER);
        banner.add(btnSetup, BorderLayout.EAST);
        return banner;
    }

    private void checkAdminSetupAsync() {
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                try {
                    return authService.hasAdminUser();
                } catch (Exception ignored) {
                    return true; // Ignore if DB offline, banner won't confuse
                }
            }

            @Override
            protected void done() {
                try {
                    boolean hasAdmin = get();
                    setupBanner.setVisible(!hasAdmin);
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void handleLogin() {
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (email.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Please enter both email and password.");
            return;
        }

        btnLogin.setEnabled(false);
        lblStatus.setForeground(PRIMARY_BLUE);
        lblStatus.setText("Authenticating credentials...");

        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() {
                return authService.authenticate(email, password);
            }

            @Override
            protected void done() {
                try {
                    User user = get();
                    routeUser(user);
                } catch (Exception ex) {
                    btnLogin.setEnabled(true);
                    lblStatus.setForeground(new Color(220, 38, 38));
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    lblStatus.setText(msg != null ? msg : "Authentication failed.");
                }
            }
        };

        worker.execute();
    }

    /**
     * Routes the authenticated user based on role:
     * - ADMIN -> AdminDashboardFrame
     * - STUDENT -> StudentDashboardFrame
     */
    private void routeUser(User user) {
        if (user.getRole() == Role.ADMIN) {
            new AdminDashboardFrame().setVisible(true);
        } else {
            // Role.STUDENT or fallback
            new StudentDashboardFrame().setVisible(true);
        }
        dispose();
    }
}

