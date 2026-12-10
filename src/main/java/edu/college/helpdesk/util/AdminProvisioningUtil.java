package edu.college.helpdesk.util;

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
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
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
import java.io.Console;
import java.util.Scanner;

/**
 * Secure Administrator Provisioning Utility.
 * Allows administrators to be initialized via command-line interface or standalone Swing dialog.
 * Enforces enterprise password complexity and salted BCrypt hashing.
 * Contains no hardcoded backdoors, default passwords, or bypasses.
 */
public class AdminProvisioningUtil {

    private static final AuthService authService = new AuthService();

    public static void main(String[] args) {
        Console console = System.console();

        if (console != null) {
            runCliSetup(console);
        } else {
            // Run interactive console scanner or Swing dialog
            if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
                runScannerSetup();
            } else {
                runGuiSetup();
            }
        }
    }

    private static void runCliSetup(Console console) {
        console.printf("============================================================\n");
        console.printf(" Online Student Helpdesk: Secure Admin Provisioning Utility\n");
        console.printf("============================================================\n");

        if (authService.hasAdminUser()) {
            console.printf(" [INFO] An administrator account already exists in helpdesk_db.\n");
            console.printf(" You may provision additional administrators or press Ctrl+C to cancel.\n\n");
        } else {
            console.printf(" [SETUP] No administrator accounts currently detected.\n");
            console.printf(" Initializing primary system administrator...\n\n");
        }

        String fullName = console.readLine(" Enter Admin Full Name: ");
        if (fullName == null || fullName.trim().isEmpty()) {
            console.printf(" [ERROR] Admin name cannot be blank.\n");
            return;
        }

        String email = console.readLine(" Enter Admin College Email: ");
        if (email == null || email.trim().isEmpty()) {
            console.printf(" [ERROR] Email cannot be blank.\n");
            return;
        }

        char[] passChars = console.readPassword(" Enter Admin Password (min 8 chars, mixed case, number & symbol): ");
        char[] confirmChars = console.readPassword(" Confirm Admin Password: ");

        String password = new String(passChars);
        String confirm = new String(confirmChars);

        if (!password.equals(confirm)) {
            console.printf(" [ERROR] Passwords do not match.\n");
            return;
        }

        try {
            User admin = authService.provisionAdmin(fullName, email, password);
            console.printf("\n============================================================\n");
            console.printf(" [SUCCESS] Administrator successfully provisioned!\n");
            console.printf(" ID    : %d\n", admin.getId());
            console.printf(" Name  : %s\n", admin.getFullName());
            console.printf(" Email : %s\n", admin.getEmail());
            console.printf(" Role  : %s\n", admin.getRole());
            console.printf(" Password Hash: [Salted BCrypt Hash Stored]\n");
            console.printf("============================================================\n");
        } catch (Exception e) {
            console.printf(" [ERROR] Provisioning failed: %s\n", e.getMessage());
        }
    }

    private static void runScannerSetup() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("============================================================");
        System.out.println(" Online Student Helpdesk: Secure Admin Provisioning (Scanner)");
        System.out.println("============================================================");

        System.out.print("Enter Admin Full Name: ");
        String fullName = scanner.hasNextLine() ? scanner.nextLine() : "";

        System.out.print("Enter Admin Email: ");
        String email = scanner.hasNextLine() ? scanner.nextLine() : "";

        System.out.print("Enter Admin Password: ");
        String password = scanner.hasNextLine() ? scanner.nextLine() : "";

        System.out.print("Confirm Admin Password: ");
        String confirm = scanner.hasNextLine() ? scanner.nextLine() : "";

        if (!password.equals(confirm)) {
            System.err.println(" [ERROR] Passwords do not match.");
            return;
        }

        try {
            User admin = authService.provisionAdmin(fullName, email, password);
            System.out.println(" [SUCCESS] Administrator provisioned: " + admin.getEmail());
        } catch (Exception e) {
            System.err.println(" [ERROR] " + e.getMessage());
        }
    }

    public static void runGuiSetup() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            JFrame frame = new JFrame("Admin Account Setup Utility");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setPreferredSize(new Dimension(540, 480));
            frame.setResizable(false);

            JPanel root = new JPanel(new BorderLayout());
            root.setBackground(new Color(248, 250, 252));

            // Header
            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setBackground(new Color(15, 23, 42)); // Slate 900
            header.setBorder(new EmptyBorder(20, 24, 20, 24));

            JLabel title = new JLabel("Admin Provisioning Setup");
            title.setFont(new Font("Segoe UI", Font.BOLD, 18));
            title.setForeground(Color.WHITE);

            JLabel subtitle = new JLabel("Secure administrator account provisioning for helpdesk portal.");
            subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            subtitle.setForeground(new Color(148, 163, 184));

            header.add(title);
            header.add(Box.createVerticalStrut(4));
            header.add(subtitle);
            root.add(header, BorderLayout.NORTH);

            // Form
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(Color.WHITE);
            form.setBorder(new CompoundBorder(
                    new LineBorder(new Color(226, 232, 240), 1),
                    new EmptyBorder(20, 24, 20, 24)
            ));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(6, 6, 6, 6);
            gbc.fill = GridBagConstraints.HORIZONTAL;

            JTextField txtName = new JTextField();
            JTextField txtEmail = new JTextField();
            JPasswordField txtPass = new JPasswordField();
            JPasswordField txtConfirm = new JPasswordField();

            gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
            form.add(new JLabel("Full Name:"), gbc);
            gbc.gridx = 1; gbc.weightx = 0.7;
            form.add(txtName, gbc);

            gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
            form.add(new JLabel("Admin Email:"), gbc);
            gbc.gridx = 1; gbc.weightx = 0.7;
            form.add(txtEmail, gbc);

            gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.3;
            form.add(new JLabel("Password:"), gbc);
            gbc.gridx = 1; gbc.weightx = 0.7;
            form.add(txtPass, gbc);

            gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.3;
            form.add(new JLabel("Confirm Password:"), gbc);
            gbc.gridx = 1; gbc.weightx = 0.7;
            form.add(txtConfirm, gbc);

            gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
            JLabel lblHint = new JLabel("<html><small style='color:#64748B;'>Password must be >= 8 characters with uppercase, lowercase, number, and special character.</small></html>");
            form.add(lblHint, gbc);

            root.add(form, BorderLayout.CENTER);

            // Footer
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
            footer.setBackground(Color.WHITE);
            footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));

            JButton btnCancel = new JButton("Cancel");
            btnCancel.addActionListener(e -> frame.dispose());

            JButton btnCreate = new JButton("Create Administrator");
            btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnCreate.setForeground(Color.WHITE);
            btnCreate.setBackground(new Color(37, 99, 235));
            btnCreate.setFocusPainted(false);
            btnCreate.setCursor(new Cursor(Cursor.HAND_CURSOR));

            btnCreate.addActionListener(e -> {
                String name = txtName.getText().trim();
                String email = txtEmail.getText().trim();
                String pass = new String(txtPass.getPassword());
                String conf = new String(txtConfirm.getPassword());

                if (!pass.equals(conf)) {
                    JOptionPane.showMessageDialog(frame, "Passwords do not match.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                try {
                    User admin = authService.provisionAdmin(name, email, pass);
                    JOptionPane.showMessageDialog(frame,
                            "Administrator created successfully!\n\nName: " + admin.getFullName() +
                            "\nEmail: " + admin.getEmail() + "\nRole: " + admin.getRole(),
                            "Provisioning Successful", JOptionPane.INFORMATION_MESSAGE);
                    frame.dispose();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            });

            footer.add(btnCancel);
            footer.add(btnCreate);
            root.add(footer, BorderLayout.SOUTH);

            frame.setContentPane(root);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

