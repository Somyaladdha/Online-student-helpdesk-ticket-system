package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Administrative Category Management Console.
 * Allows administrators to add, edit, search, and activate/deactivate ticket categories.
 * Strictly prevents deletion when historical tickets reference a category, enforcing deactivation.
 */
public class ManageCategoriesFrame extends JFrame {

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
    private JTable categoryTable;
    private DefaultTableModel tableModel;
    private JLabel lblStatusCount;

    private CardLayout tableCardLayout;
    private JPanel tableContainerPanel;
    private JLabel errorDetailLabel;

    private final List<Category> currentCategories = new ArrayList<>();

    public ManageCategoriesFrame() {
        this(null, new AdminService());
    }

    public ManageCategoriesFrame(JFrame parentFrame) {
        this(parentFrame, new AdminService());
    }

    public ManageCategoriesFrame(JFrame parentFrame, AdminService adminService) {
        this.parentFrame = parentFrame;
        this.adminService = adminService != null ? adminService : new AdminService();

        // Enforce ADMIN role
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Access Denied: Administrator authority required to manage categories.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        initUI();
        loadCategories();
    }

    private void initUI() {
        setTitle("Category Management - Helpdesk Administration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1020, 680));
        setMinimumSize(new Dimension(860, 560));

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
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(18, 24, 18, 24)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("Ticket Category Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("Configure departmental ticket classification options, descriptions, and activation states.");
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

        JButton btnAdd = createStyledButton("+ Add Category", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnAdd.addActionListener(e -> showAddCategoryDialog());

        JButton btnRefresh = createStyledButton("Refresh", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnRefresh.addActionListener(e -> loadCategories());

        actionBox.add(btnBack);
        actionBox.add(btnRefresh);
        actionBox.add(btnAdd);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actionBox, BorderLayout.EAST);

        return header;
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
        txtSearch.addActionListener(e -> loadCategories());

        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStatus.setForeground(TEXT_MAIN);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Categories", "Active Only", "Inactive Only"});
        cmbStatusFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbStatusFilter.setBackground(Color.WHITE);
        cmbStatusFilter.addActionListener(e -> loadCategories());

        JButton btnFilter = createStyledButton("Search", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnFilter.addActionListener(e -> loadCategories());

        JButton btnClear = createStyledButton("Clear", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnClear.addActionListener(e -> {
            txtSearch.setText("");
            cmbStatusFilter.setSelectedIndex(0);
            loadCategories();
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

        String[] cols = {"ID", "Category Name", "Description", "Active Status", "Referencing Tickets"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        categoryTable = new JTable(tableModel);
        categoryTable.setRowHeight(34);
        categoryTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        categoryTable.setShowVerticalLines(false);
        categoryTable.setShowHorizontalLines(true);
        categoryTable.setGridColor(new Color(241, 245, 249));
        categoryTable.setFillsViewportHeight(true);

        JTableHeader th = categoryTable.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setBackground(new Color(248, 250, 252));
        th.setForeground(new Color(71, 85, 105));
        th.setPreferredSize(new Dimension(0, 36));

        categoryTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        categoryTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        categoryTable.getColumnModel().getColumn(2).setPreferredWidth(380);
        categoryTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        categoryTable.getColumnModel().getColumn(4).setPreferredWidth(140);

        categoryTable.setDefaultRenderer(Object.class, new CategoryCellRenderer());

        JScrollPane sp = new JScrollPane(categoryTable);
        sp.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(sp, BorderLayout.CENTER);

        // 2. Empty Panel
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setBackground(BG_CARD);
        emptyPanel.setBorder(new EmptyBorder(60, 20, 60, 20));

        JLabel lblEmptyTitle = new JLabel("No Categories Found");
        lblEmptyTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblEmptyTitle.setForeground(TEXT_MAIN);
        lblEmptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEmptyMsg = new JLabel("No ticket categories match your search filters.");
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

        JLabel lblErrTitle = new JLabel("Unable to Load Categories");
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
        JLabel lblLoading = new JLabel("Loading categories from MySQL database...");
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

        lblStatusCount = new JLabel("Loaded 0 categories");
        lblStatusCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatusCount.setForeground(TEXT_MUTED);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnEdit = createStyledButton("Edit Selected", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnEdit.addActionListener(e -> showEditCategoryDialog());

        JButton btnToggle = createStyledButton("Toggle Active Status", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnToggle.addActionListener(e -> handleToggleStatus());

        JButton btnDelete = createStyledButton("Delete Category", Color.WHITE, new Color(220, 38, 38), new Color(254, 202, 202));
        btnDelete.addActionListener(e -> handleDeleteCategory());

        actions.add(btnEdit);
        actions.add(btnToggle);
        actions.add(btnDelete);

        bottom.add(lblStatusCount, BorderLayout.WEST);
        bottom.add(actions, BorderLayout.EAST);

        return bottom;
    }

    private void loadCategories() {
        tableCardLayout.show(tableContainerPanel, "LOADING");

        String search = txtSearch.getText().trim();
        int filterIdx = cmbStatusFilter.getSelectedIndex();
        Boolean activeOnly = switch (filterIdx) {
            case 1 -> Boolean.TRUE;
            case 2 -> Boolean.FALSE;
            default -> null;
        };

        SwingWorker<List<Category>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Category> doInBackground() {
                return adminService.findFilteredCategories(search.isEmpty() ? null : search, activeOnly);
            }

            @Override
            protected void done() {
                try {
                    List<Category> list = get();
                    currentCategories.clear();
                    currentCategories.addAll(list);

                    tableModel.setRowCount(0);
                    for (Category c : list) {
                        tableModel.addRow(new Object[]{
                                c.getId(),
                                c.getName(),
                                c.getDescription() != null ? c.getDescription() : "-",
                                c.isActive() ? "[ACTIVE] Active" : "[INACTIVE] Inactive",
                                c.getTicketCount() + " ticket(s)"
                        });
                    }

                    lblStatusCount.setText("Showing " + list.size() + " category entries");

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

    private Category getSelectedCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0 || row >= currentCategories.size()) {
            return null;
        }
        return currentCategories.get(row);
    }

    private void showAddCategoryDialog() {
        JDialog dialog = new JDialog(this, "Add New Category", true);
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
        JLabel lblName = new JLabel("Category Name *:");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblName, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtName = new JTextField(20);
        txtName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtName, gbc);

        // Description
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblDesc = new JLabel("Description:");
        lblDesc.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblDesc, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextArea txtDesc = new JTextArea(3, 20);
        txtDesc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        form.add(new JScrollPane(txtDesc), gbc);

        // Active
        gbc.gridx = 1; gbc.gridy = 2;
        JCheckBox chkActive = new JCheckBox("Active (Visible to students for ticket creation)", true);
        chkActive.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkActive.setOpaque(false);
        form.add(chkActive, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(new Color(248, 250, 252));
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnCancel = createStyledButton("Cancel", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSave = createStyledButton("Save Category", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnSave.addActionListener(e -> {
            String name = txtName.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Category name cannot be empty.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                adminService.createCategory(name, txtDesc.getText().trim(), chkActive.isSelected());
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Category '" + name + "' created successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadCategories();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error Creating Category", JOptionPane.ERROR_MESSAGE);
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

    private void showEditCategoryDialog() {
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a category from the table to edit.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Edit Category #" + selected.getId(), true);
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
        JLabel lblName = new JLabel("Category Name *:");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblName, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtName = new JTextField(selected.getName(), 20);
        txtName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtName, gbc);

        // Description
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblDesc = new JLabel("Description:");
        lblDesc.setFont(new Font("Segoe UI", Font.BOLD, 12));
        form.add(lblDesc, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextArea txtDesc = new JTextArea(selected.getDescription() != null ? selected.getDescription() : "", 3, 20);
        txtDesc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        form.add(new JScrollPane(txtDesc), gbc);

        // Active
        gbc.gridx = 1; gbc.gridy = 2;
        JCheckBox chkActive = new JCheckBox("Active (Visible to students for ticket creation)", selected.isActive());
        chkActive.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkActive.setOpaque(false);
        form.add(chkActive, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(new Color(248, 250, 252));
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnCancel = createStyledButton("Cancel", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSave = createStyledButton("Update Category", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnSave.addActionListener(e -> {
            String name = txtName.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Category name cannot be empty.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                adminService.updateCategory(selected.getId(), name, txtDesc.getText().trim(), chkActive.isSelected());
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Category #" + selected.getId() + " updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadCategories();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error Updating Category", JOptionPane.ERROR_MESSAGE);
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
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a category to toggle its status.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean targetStatus = !selected.isActive();
        String actionName = targetStatus ? "activate" : "deactivate";

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to " + actionName + " the category '" + selected.getName() + "'?\n" +
                (targetStatus ? "Students will be able to create new tickets under this category."
                              : "New ticket creation under this category will be blocked. Existing tickets remain fully intact."),
                "Confirm " + (targetStatus ? "Activation" : "Deactivation"),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                adminService.toggleCategoryStatus(selected.getId(), targetStatus);
                JOptionPane.showMessageDialog(this, "Category '" + selected.getName() + "' is now " + (targetStatus ? "Active" : "Inactive") + ".", "Status Updated", JOptionPane.INFORMATION_MESSAGE);
                loadCategories();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Updating Status", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleDeleteCategory() {
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a category to delete.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (selected.getTicketCount() > 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Cannot delete category '" + selected.getName() + "' because " + selected.getTicketCount() +
                    " ticket(s) are referencing it in the system.\n\n" +
                    "To maintain complete audit integrity and prevent breaking historical ticket data,\n" +
                    "please deactivate this category instead using the 'Toggle Active Status' button.",
                    "Integrity Protection: Deletion Blocked",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to permanently delete category '" + selected.getName() + "'?\nThis action cannot be undone.",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                adminService.deleteCategory(selected.getId());
                JOptionPane.showMessageDialog(this, "Category '" + selected.getName() + "' has been deleted.", "Category Deleted", JOptionPane.INFORMATION_MESSAGE);
                loadCategories();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Deleting Category", JOptionPane.ERROR_MESSAGE);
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

    private static class CategoryCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);

            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            }

            if (col == 3 && value instanceof String str) {
                setFont(getFont().deriveFont(Font.BOLD));
                if (str.contains("ACTIVE")) {
                    setForeground(new Color(5, 150, 105)); // Green 600
                } else {
                    setForeground(new Color(156, 163, 175)); // Slate 400
                }
            } else if (col == 4) {
                setForeground(TEXT_MUTED);
                setFont(getFont().deriveFont(Font.PLAIN));
            } else {
                setForeground(TEXT_MAIN);
                setFont(getFont().deriveFont(Font.PLAIN));
            }

            return c;
        }
    }
}

