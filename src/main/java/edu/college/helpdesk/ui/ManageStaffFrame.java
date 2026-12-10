package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Support Staff Management Console.
 * Strictly restricted to authorized administrators.
 * Enables secure provisioning of SUPPORT_STAFF credentials (salted BCrypt hashing, strong password complexity),
 * profile maintenance, and active/inactive status toggling.
 */
public class ManageStaffFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);       // Blue 600

    private final AdminService adminService;
    private final JFrame parentFrame;

    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JTable staffTable;
    private DefaultTableModel tableModel;
    private JLabel lblStatusCount;

    private CardLayout tableCardLayout;
    private JPanel tableContainerPanel;
    private JLabel errorDetailLabel;

    private final List<User> currentStaff = new ArrayList<>();

    public ManageStaffFrame() {
        this(null, new AdminService());
    }

    public ManageStaffFrame(JFrame parentFrame) {
        this(parentFrame, new AdminService());
    }

    public ManageStaffFrame(JFrame parentFrame, AdminService adminService) {
        this.parentFrame = parentFrame;
        this.adminService = adminService != null ? adminService : new AdminService();

        // Enforce strict ADMIN authorization
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Access Denied: Administrator authority required to manage support staff.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        initUI();
        loadStaff();
    }

    private void initUI() {
        setTitle("Support Staff Management - Helpdesk Administration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1060, 700));
        setMinimumSize(new Dimension(880, 580));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createCenterPanel(), BorderLayout.CENTER);
        root.add(createBottomPanel(), BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(parentFrame);
    }

    private JPanel createHeaderPanel() {
        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);

        // Header bar
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(18, 24, 18, 24)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("Support Staff Accounts");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("Provision, configure, and maintain campus support staff profiles and service desk access.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBox.setOpaque(false);

        JButton btnBack = createStyledButton("<- Back to Dashboard", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnBack.addActionListener(e -> {
            if (parentFrame != null) {
                parentFrame.setVisible(true);
                parentFrame.toFront();
            }
            dispose();
        });

        JButton btnProvision = createStyledButton("+ Provision Staff Account", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnProvision.addActionListener(e -> showProvisionStaffDialog());

        JButton btnRefresh = createStyledButton("Refresh", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnRefresh.addActionListener(e -> loadStaff());

        actionBox.add(btnBack);
        actionBox.add(btnRefresh);
        actionBox.add(btnProvision);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actionBox, BorderLayout.EAST);

        // Security Notice Banner explaining the provisioning procedure
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(new Color(238, 242, 255)); // Indigo 50
        banner.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(199, 210, 254)),
                new EmptyBorder(10, 24, 10, 24)
        ));

        JLabel lblBanner = new JLabel("<html><b>Controlled Provisioning Procedure:</b> Support staff accounts cannot be registered publicly. " +
                "Only administrators can provision new staff accounts. Strong passwords are required and immediately encrypted using salted BCrypt. " +
                "Staff credentials and hashes are never displayed in cleartext.</html>");
        lblBanner.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblBanner.setForeground(new Color(67, 56, 202)); // Indigo 700

        banner.add(lblBanner, BorderLayout.CENTER);

        container.add(header, BorderLayout.NORTH);
        container.add(banner, BorderLayout.SOUTH);

        return container;
    }

    private JPanel createCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(16, 24, 12, 24));

        // Filter / Search Toolbar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        filterBar.setBackground(BG_CARD);
        filterBar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 12, 4, 12)
        ));

        JLabel lblSearch = new JLabel("Search:");
        lblSearch.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSearch.setForeground(TEXT_MAIN);

        txtSearch = new JTextField(18);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearch.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(5, 8, 5, 8)));
        txtSearch.addActionListener(e -> loadStaff());

        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStatus.setForeground(TEXT_MAIN);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Staff", "Active Only", "Inactive Only"});
        cmbStatusFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbStatusFilter.setBackground(Color.WHITE);
        cmbStatusFilter.addActionListener(e -> loadStaff());

        JButton btnFilter = createStyledButton("Search", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnFilter.addActionListener(e -> loadStaff());

        JButton btnClear = createStyledButton("Clear", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnClear.addActionListener(e -> {
            txtSearch.setText("");
            cmbStatusFilter.setSelectedIndex(0);
            loadStaff();
        });

        filterBar.add(lblSearch);
        filterBar.add(txtSearch);
        filterBar.add(lblStatus);
        filterBar.add(cmbStatusFilter);
        filterBar.add(btnFilter);
        filterBar.add(btnClear);

        center.add(filterBar, BorderLayout.NORTH);

        // Table / State Cards
        tableCardLayout = new CardLayout();
        tableContainerPanel = new JPanel(tableCardLayout);
        tableContainerPanel.setOpaque(false);

        // 1. Table Panel
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(BG_CARD);
        tablePanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        String[] cols = {"ID", "Full Name", "Email Address", "System Role", "Account Status", "Created Date"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        staffTable = new JTable(tableModel);
        staffTable.setRowHeight(34);
        staffTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        staffTable.setShowVerticalLines(false);
        staffTable.setShowHorizontalLines(true);
        staffTable.setGridColor(new Color(241, 245, 249));
        staffTable.setFillsViewportHeight(true);

        JTableHeader th = staffTable.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setBackground(new Color(248, 250, 252));
        th.setForeground(new Color(71, 85, 105));
        th.setPreferredSize(new Dimension(0, 36));

        staffTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        staffTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        staffTable.getColumnModel().getColumn(2).setPreferredWidth(280);
        staffTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        staffTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        staffTable.getColumnModel().getColumn(5).setPreferredWidth(160);

        staffTable.setDefaultRenderer(Object.class, new StaffCellRenderer());

        JScrollPane sp = new JScrollPane(staffTable);
        sp.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(sp, BorderLayout.CENTER);

        // 2. Empty Panel
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setBackground(BG_CARD);
        emptyPanel.setBorder(new EmptyBorder(60, 20, 60, 20));

        JLabel lblEmptyTitle = new JLabel("No Support Staff Found");
        lblEmptyTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblEmptyTitle.setForeground(TEXT_MAIN);
        lblEmptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEmptyMsg = new JLabel("Click '+ Provision Staff Account' above to onboard the first helpdesk staff member.");
        lblEmptyMsg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblEmptyMsg.setForeground(TEXT_MUTED);
        lblEmptyMsg.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyPanel.add(lblEmptyTitle);
        emptyPanel.add(Box.createVerticalStrut(6));
        emptyPanel.add(lblEmptyMsg);

        // 3. Error Panel
        JPanel errorPanel = new JPanel();
        errorPanel.setLayout(new BoxLayout(errorPanel, BoxLayout.Y_AXIS));
        errorPanel.setBackground(BG_CARD);
        errorPanel.setBorder(new EmptyBorder(50, 20, 50, 20));

        JLabel lblErrTitle = new JLabel("Unable to Load Staff Accounts");
        lblErrTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblErrTitle.setForeground(new Color(220, 38, 38));
        lblErrTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        errorDetailLabel = new JLabel("Database connection failed. Please retry.");
        errorDetailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        errorDetailLabel.setForeground(TEXT_MUTED);
        errorDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        errorPanel.add(lblErrTitle);
        errorPanel.add(Box.createVerticalStrut(6));
        errorPanel.add(errorDetailLabel);

        // 4. Loading Panel
        JPanel loadingPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 70));
        loadingPanel.setBackground(BG_CARD);
        JLabel lblLoading = new JLabel("Loading staff accounts from MySQL database...");
        lblLoading.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblLoading.setForeground(TEXT_MUTED);
        loadingPanel.add(lblLoading);

        tableContainerPanel.add(tablePanel, "TABLE");
        tableContainerPanel.add(emptyPanel, "EMPTY");
        tableContainerPanel.add(errorPanel, "ERROR");
        tableContainerPanel.add(loadingPanel, "LOADING");

        center.add(tableContainerPanel, BorderLayout.CENTER);

        return center;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(12, 24, 12, 24)
        ));

        lblStatusCount = new JLabel("Loaded 0 staff members");
        lblStatusCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatusCount.setForeground(TEXT_MUTED);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnEdit = createStyledButton("Edit Profile", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnEdit.addActionListener(e -> showEditProfileDialog());

        JButton btnResetPass = createStyledButton("Reset Password", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnResetPass.addActionListener(e -> showResetPasswordDialog());

        JButton btnToggle = createStyledButton("Toggle Active Status", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnToggle.addActionListener(e -> handleToggleStatus());

        actions.add(btnEdit);
        actions.add(btnResetPass);
        actions.add(btnToggle);

        bottom.add(lblStatusCount, BorderLayout.WEST);
        bottom.add(actions, BorderLayout.EAST);

        return bottom;
    }

    private void loadStaff() {
        tableCardLayout.show(tableContainerPanel, "LOADING");

        String search = txtSearch.getText().trim();
        int filterIdx = cmbStatusFilter.getSelectedIndex();
        Boolean activeOnly = switch (filterIdx) {
            case 1 -> Boolean.TRUE;
            case 2 -> Boolean.FALSE;
            default -> null;
        };

        SwingWorker<List<User>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<User> doInBackground() {
                return adminService.findFilteredStaff(search.isEmpty() ? null : search, activeOnly);
            }

            @Override
            protected void done() {
                try {
                    List<User> list = get();
                    currentStaff.clear();
                    currentStaff.addAll(list);

                    tableModel.setRowCount(0);
                    for (User u : list) {
                        String dateStr = u.getCreatedAt() != null ? u.getCreatedAt().format(DATE_FORMATTER) : "-";
                        tableModel.addRow(new Object[]{
                                u.getId(),
                                u.getFullName(),
                                u.getEmail(),
                                u.getRole().name(),
                                u.isActive() ? "[ACTIVE] Active" : "[INACTIVE] Inactive",
                                dateStr
                        });
                    }

                    lblStatusCount.setText("Showing " + list.size() + " support staff account(s)");

                    if (list.isEmpty()) {
                        tableCardLayout.show(tableContainerPanel, "EMPTY");
                    } else {
                        tableCardLayout.show(tableContainerPanel, "TABLE");
                    }
                } catch (Exception ex) {
                    tableCardLayout.show(tableContainerPanel, "ERROR");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    errorDetailLabel.setText("Database error: " + msg);
                }
            }
        };
        worker.execute();
    }

    private User getSelectedStaff() {
        int row = staffTable.getSelectedRow();
        if (row < 0 || row >= currentStaff.size()) {
            return null;
        }
        return currentStaff.get(row);
    }

    private void showProvisionStaffDialog() {
        JDialog dialog = new JDialog(this, "Provision Support Staff Account", true);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Full Name
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        JLabel lblName = new JLabel("Full Name *:");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblName, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtName = new JTextField(20);
        txtName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtName, gbc);

        // Email
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblEmail = new JLabel("Email Address *:");
        lblEmail.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblEmail, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtEmail = new JTextField(20);
        txtEmail.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtEmail, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        JLabel lblPass = new JLabel("Initial Password *:");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblPass, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JPasswordField txtPass = new JPasswordField(20);
        txtPass.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtPass, gbc);

        // Confirm Password
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        JLabel lblConfirm = new JLabel("Confirm Password *:");
        lblConfirm.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblConfirm, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JPasswordField txtConfirm = new JPasswordField(20);
        txtConfirm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtConfirm, gbc);

        // Requirements hint
        gbc.gridx = 1; gbc.gridy = 4;
        JLabel lblHint = new JLabel("<html><small style='color:#64748b;'>Minimum 8 characters with at least one uppercase, lowercase, number, and special character.</small></html>");
        form.add(lblHint, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(new Color(248, 250, 252));
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnCancel = createStyledButton("Cancel", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSave = createStyledButton("Provision Account", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnSave.addActionListener(e -> {
            String name = txtName.getText().trim();
            String email = txtEmail.getText().trim();
            String pass = new String(txtPass.getPassword());
            String confirm = new String(txtConfirm.getPassword());

            if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "All fields are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!pass.equals(confirm)) {
                JOptionPane.showMessageDialog(dialog, "Password and Confirm Password do not match.", "Password Mismatch", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                adminService.provisionStaff(name, email, pass);
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Support staff account provisioned successfully for " + email + ".", "Staff Provisioned", JOptionPane.INFORMATION_MESSAGE);
                loadStaff();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Provisioning Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        actions.add(btnCancel);
        actions.add(btnSave);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showEditProfileDialog() {
        User selected = getSelectedStaff();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a staff member to edit.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Edit Staff Profile #" + selected.getId(), true);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Name
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        JLabel lblName = new JLabel("Full Name *:");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblName, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtName = new JTextField(selected.getFullName(), 20);
        txtName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtName, gbc);

        // Email
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblEmail = new JLabel("Email Address *:");
        lblEmail.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblEmail, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtEmail = new JTextField(selected.getEmail(), 20);
        txtEmail.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtEmail, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(new Color(248, 250, 252));
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnCancel = createStyledButton("Cancel", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSave = createStyledButton("Save Changes", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnSave.addActionListener(e -> {
            String name = txtName.getText().trim();
            String email = txtEmail.getText().trim();

            if (name.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Name and Email are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                adminService.updateStaffProfile(selected.getId(), name, email);
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Profile updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadStaff();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error Updating Profile", JOptionPane.ERROR_MESSAGE);
            }
        });

        actions.add(btnCancel);
        actions.add(btnSave);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showResetPasswordDialog() {
        User selected = getSelectedStaff();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a staff member to reset their password.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Reset Password - " + selected.getFullName(), true);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // New Password
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        JLabel lblPass = new JLabel("New Password *:");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblPass, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JPasswordField txtPass = new JPasswordField(20);
        txtPass.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtPass, gbc);

        // Confirm Password
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblConfirm = new JLabel("Confirm Password *:");
        lblConfirm.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblConfirm, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JPasswordField txtConfirm = new JPasswordField(20);
        txtConfirm.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtConfirm, gbc);

        // Hint
        gbc.gridx = 1; gbc.gridy = 2;
        JLabel lblHint = new JLabel("<html><small style='color:#64748b;'>Minimum 8 characters with at least one uppercase, lowercase, number, and special character.</small></html>");
        form.add(lblHint, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(new Color(248, 250, 252));
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnCancel = createStyledButton("Cancel", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSave = createStyledButton("Update Password", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnSave.addActionListener(e -> {
            String pass = new String(txtPass.getPassword());
            String confirm = new String(txtConfirm.getPassword());

            if (pass.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Password cannot be empty.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!pass.equals(confirm)) {
                JOptionPane.showMessageDialog(dialog, "Passwords do not match.", "Mismatch", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                adminService.resetStaffPassword(selected.getId(), pass);
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Password updated securely with BCrypt hashing.", "Password Reset", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error Resetting Password", JOptionPane.ERROR_MESSAGE);
            }
        });

        actions.add(btnCancel);
        actions.add(btnSave);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void handleToggleStatus() {
        User selected = getSelectedStaff();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a staff member to toggle their account status.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean targetStatus = !selected.isActive();
        String actionName = targetStatus ? "activate" : "deactivate";

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to " + actionName + " the account for " + selected.getFullName() + " (" + selected.getEmail() + ")?\n" +
                (targetStatus ? "The user will be able to log in and receive ticket assignments."
                              : "The user will be blocked from logging in and cannot be assigned to new tickets."),
                "Confirm " + (targetStatus ? "Activation" : "Deactivation"),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                adminService.toggleUserStatus(selected.getId(), targetStatus);
                JOptionPane.showMessageDialog(this, "Account status updated to " + (targetStatus ? "Active" : "Inactive") + ".", "Status Updated", JOptionPane.INFORMATION_MESSAGE);
                loadStaff();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Updating Status", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private JButton createStyledButton(String text, Color bg, Color fg, Color border) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(new LineBorder(border, 1, true), new EmptyBorder(7, 14, 7, 14)));
        return btn;
    }

    private static class StaffCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);

            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            }

            if (col == 4 && value instanceof String str) {
                setFont(getFont().deriveFont(Font.BOLD));
                if (str.contains("ACTIVE")) {
                    setForeground(new Color(5, 150, 105)); // Green 600
                } else {
                    setForeground(new Color(220, 38, 38)); // Red 600
                }
            } else if (col == 3) {
                setFont(getFont().deriveFont(Font.BOLD));
                setForeground(new Color(79, 70, 229)); // Indigo 600
            } else {
                setForeground(TEXT_MAIN);
                setFont(getFont().deriveFont(Font.PLAIN));
            }

            return c;
        }
    }
}

