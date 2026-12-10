package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AuthService;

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
 * Public Student Registration Form.
 * Security Rule: Exclusively registers STUDENT accounts. Never exposes Admin or Staff role options.
 */
public class RegisterFrame extends JFrame {

    private static final Color BG_MAIN = new Color(248, 250, 252);
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_COLOR = new Color(226, 232, 240);
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);
    private static final Color PRIMARY_BLUE_HOVER = new Color(29, 78, 216);

    private final AuthService authService;

    private JTextField txtFullName;
    private JTextField txtEmail;
    private JPasswordField txtPassword;
    private JPasswordField txtConfirmPassword;
    private JButton btnRegister;
    private JButton btnBackToLogin;
    private JLabel lblStatus;

    public RegisterFrame() {
        this(new AuthService());
    }

    public RegisterFrame(AuthService authService) {
        this.authService = authService != null ? authService : new AuthService();
        initUI();
    }

    private void initUI() {
        setTitle("Student Registration - Online Student Helpdesk");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(560, 580));
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);

        // Header Panel
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(new Color(15, 23, 42)); // Slate 900
        header.setBorder(new EmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Create Student Account");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Register to submit helpdesk tickets and track campus inquiries.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(148, 163, 184)); // Slate 400

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        // Form Card Panel
        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(BG_CARD);
        formCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(22, 26, 20, 26)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Role indicator (Fixed: STUDENT)
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        JLabel lblRoleLabel = new JLabel("Account Type:");
        lblRoleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        formCard.add(lblRoleLabel, gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        JLabel lblRoleBadge = new JLabel(" Student (Standard Access)");
        lblRoleBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRoleBadge.setForeground(new Color(3, 105, 161)); // Sky 700
        lblRoleBadge.setBackground(new Color(224, 242, 254)); // Sky 100
        lblRoleBadge.setOpaque(true);
        lblRoleBadge.setBorder(new CompoundBorder(
                new LineBorder(new Color(186, 230, 253), 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        formCard.add(lblRoleBadge, gbc);

        // Full Name
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        JLabel lblName = new JLabel("Full Name:");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        formCard.add(lblName, gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        txtFullName = new JTextField();
        txtFullName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtFullName.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(6, 10, 6, 10)));
        formCard.add(txtFullName, gbc);

        // Email
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.3;
        JLabel lblEmail = new JLabel("College Email:");
        lblEmail.setFont(new Font("Segoe UI", Font.BOLD, 12));
        formCard.add(lblEmail, gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        txtEmail = new JTextField();
        txtEmail.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtEmail.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(6, 10, 6, 10)));
        formCard.add(txtEmail, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.3;
        JLabel lblPass = new JLabel("Password:");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        formCard.add(lblPass, gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        txtPassword = new JPasswordField();
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtPassword.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(6, 10, 6, 10)));
        formCard.add(txtPassword, gbc);

        // Confirm Password
        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0.3;
        JLabel lblConfirm = new JLabel("Confirm Password:");
        lblConfirm.setFont(new Font("Segoe UI", Font.BOLD, 12));
        formCard.add(lblConfirm, gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        txtConfirmPassword = new JPasswordField();
        txtConfirmPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtConfirmPassword.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(6, 10, 6, 10)));
        formCard.add(txtConfirmPassword, gbc);

        // Status / error label
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        lblStatus = new JLabel(" ");
        lblStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatus.setForeground(new Color(220, 38, 38));
        formCard.add(lblStatus, gbc);

        root.add(formCard, BorderLayout.CENTER);

        // Footer Actions
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(BG_CARD);
        footer.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(14, 20, 16, 20)
        ));

        btnBackToLogin = new JButton("<- Back to Sign In");
        btnBackToLogin.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnBackToLogin.setForeground(TEXT_MUTED);
        btnBackToLogin.setContentAreaFilled(false);
        btnBackToLogin.setBorderPainted(false);
        btnBackToLogin.setFocusPainted(false);
        btnBackToLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBackToLogin.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        btnRegister = new JButton("Register Account");
        btnRegister.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnRegister.setForeground(Color.WHITE);
        btnRegister.setBackground(PRIMARY_BLUE);
        btnRegister.setFocusPainted(false);
        btnRegister.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(8, 20, 8, 20)
        ));
        btnRegister.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRegister.addActionListener(e -> handleRegister());

        footer.add(btnBackToLogin, BorderLayout.WEST);
        footer.add(btnRegister, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private void handleRegister() {
        String fullName = txtFullName.getText().trim();
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirmPassword.getPassword());

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Please fill out all required fields.");
            return;
        }

        if (!password.equals(confirm)) {
            lblStatus.setText("Passwords do not match.");
            return;
        }

        btnRegister.setEnabled(false);
        lblStatus.setForeground(PRIMARY_BLUE);
        lblStatus.setText("Creating student account...");

        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() {
                return authService.registerStudent(fullName, email, password);
            }

            @Override
            protected void done() {
                try {
                    User student = get();
                    JOptionPane.showMessageDialog(RegisterFrame.this,
                            "Registration successful!\n\nWelcome, " + student.getFullName() + "!\n" +
                            "You can now sign in with your email: " + student.getEmail(),
                            "Account Created",
                            JOptionPane.INFORMATION_MESSAGE);

                    new LoginFrame().setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    btnRegister.setEnabled(true);
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    lblStatus.setForeground(new Color(220, 38, 38));
                    lblStatus.setText(msg != null ? msg : "Registration failed.");
                }
            }
        };

        worker.execute();
    }
}

