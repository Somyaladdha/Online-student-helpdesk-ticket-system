package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketComment;
import edu.college.helpdesk.model.TicketHistory;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;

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
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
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
import java.awt.BorderLayout;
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
import java.util.List;
import java.util.Optional;

/**
 * Admin Ticket Detail & Management View.
 * Displays ticket details, comments thread, and audit history.
 * Permits authorized administrators to update priority, status, and staff assignment.
 */
public class AdminTicketDetailDialog extends JDialog {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Color BG_MAIN = new Color(248, 250, 252);
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_COLOR = new Color(226, 232, 240);
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);
    private static final Color PRIMARY_BLUE_HOVER = new Color(29, 78, 216);

    private final AdminService adminService;
    private final Long ticketId;
    private final Runnable onUpdateCallback;

    private Ticket ticket;
    private List<User> staffList;

    // Controls
    private JComboBox<Priority> cmbPriority;
    private JComboBox<Status> cmbStatus;
    private JComboBox<StaffItem> cmbStaff;
    private JTextField txtAuditNote;
    private JButton btnSaveChanges;

    // Tabs
    private JTabbedPane tabbedPane;
    private JTextArea txtDescription;
    private JPanel commentsPanel;
    private JTextArea txtNewComment;
    private JButton btnAddComment;
    private DefaultTableModel historyTableModel;

    public AdminTicketDetailDialog(JFrame parent, Long ticketId, Runnable onUpdateCallback) {
        super(parent, "Ticket Management", true);
        this.ticketId = ticketId;
        this.onUpdateCallback = onUpdateCallback;
        this.adminService = new AdminService();

        // Enforce admin authorization
        AdminService.requireAdmin();

        initUI();
        loadTicketDataAsync();
    }

    private void initUI() {
        setPreferredSize(new Dimension(940, 720));
        setMinimumSize(new Dimension(840, 620));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);

        // Header Panel (Placeholder until data loads)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(16, 22, 16, 22)
        ));

        JLabel titleLabel = new JLabel("Ticket Management Console");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(TEXT_MAIN);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        root.add(headerPanel, BorderLayout.NORTH);

        // Center tabs
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabbedPane.setBackground(BG_CARD);

        // Tab 1: Overview & Management
        tabbedPane.addTab("Overview & Action", createOverviewPanel());

        // Tab 2: Comments Discussion Thread
        tabbedPane.addTab("Discussion Thread", createCommentsPanel());

        // Tab 3: Status History Audit Log
        tabbedPane.addTab("Status & Audit History", createHistoryPanel());

        root.add(tabbedPane, BorderLayout.CENTER);

        // Bottom Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnClose = new JButton("Close");
        btnClose.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnClose.setFocusPainted(false);
        btnClose.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClose.addActionListener(e -> dispose());
        footer.add(btnClose);

        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(getParent());
    }

    private JPanel createOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(BG_MAIN);
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        // 1. Management Action Card
        JPanel actionCard = new JPanel(new GridBagLayout());
        actionCard.setBackground(BG_CARD);
        actionCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new CompoundBorder(
                        BorderFactory.createMatteBorder(3, 0, 0, 0, PRIMARY_BLUE),
                        new EmptyBorder(14, 18, 14, 18)
                )
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: Action Title
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 4;
        JLabel lblActionTitle = new JLabel("Administrative Actions (Priority, Status & Staff Assignment)");
        lblActionTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblActionTitle.setForeground(TEXT_MAIN);
        actionCard.add(lblActionTitle, gbc);

        // Row 1: Priority & Status
        gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 0.25;
        JPanel pBox = new JPanel(new BorderLayout(4, 0));
        pBox.setOpaque(false);
        JLabel lblP = new JLabel("Priority:");
        lblP.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cmbPriority = new JComboBox<>(Priority.values());
        cmbPriority.setBackground(Color.WHITE);
        pBox.add(lblP, BorderLayout.WEST);
        pBox.add(cmbPriority, BorderLayout.CENTER);
        actionCard.add(pBox, gbc);

        gbc.gridx = 1;
        JPanel sBox = new JPanel(new BorderLayout(4, 0));
        sBox.setOpaque(false);
        JLabel lblS = new JLabel("Status:");
        lblS.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cmbStatus = new JComboBox<>(Status.values());
        cmbStatus.setBackground(Color.WHITE);
        sBox.add(lblS, BorderLayout.WEST);
        sBox.add(cmbStatus, BorderLayout.CENTER);
        actionCard.add(sBox, gbc);

        // Staff Assignment
        gbc.gridx = 2; gbc.gridwidth = 2; gbc.weightx = 0.50;
        JPanel staffBox = new JPanel(new BorderLayout(4, 0));
        staffBox.setOpaque(false);
        JLabel lblStaff = new JLabel("Assign Staff:");
        lblStaff.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cmbStaff = new JComboBox<>();
        cmbStaff.setBackground(Color.WHITE);
        staffBox.add(lblStaff, BorderLayout.WEST);
        staffBox.add(cmbStaff, BorderLayout.CENTER);
        actionCard.add(staffBox, gbc);

        // Row 2: Audit note & Save button
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3; gbc.weightx = 0.75;
        JPanel noteBox = new JPanel(new BorderLayout(6, 0));
        noteBox.setOpaque(false);
        JLabel lblNote = new JLabel("Audit Note:");
        lblNote.setFont(new Font("Segoe UI", Font.BOLD, 12));
        txtAuditNote = new JTextField();
        txtAuditNote.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtAuditNote.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(5, 8, 5, 8)));
        noteBox.add(lblNote, BorderLayout.WEST);
        noteBox.add(txtAuditNote, BorderLayout.CENTER);
        actionCard.add(noteBox, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1; gbc.weightx = 0.25;
        btnSaveChanges = new JButton("Save Changes");
        btnSaveChanges.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSaveChanges.setForeground(Color.WHITE);
        btnSaveChanges.setBackground(PRIMARY_BLUE);
        btnSaveChanges.setFocusPainted(false);
        btnSaveChanges.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSaveChanges.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(7, 16, 7, 16)
        ));
        btnSaveChanges.addActionListener(e -> handleSaveChanges());
        actionCard.add(btnSaveChanges, gbc);

        panel.add(actionCard, BorderLayout.NORTH);

        // 2. Ticket Description View
        JPanel descCard = new JPanel(new BorderLayout(0, 8));
        descCard.setBackground(BG_CARD);
        descCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JLabel lblDescTitle = new JLabel("Student Request Description");
        lblDescTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDescTitle.setForeground(TEXT_MAIN);

        txtDescription = new JTextArea();
        txtDescription.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtDescription.setEditable(false);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setBackground(new Color(248, 250, 252));
        txtDescription.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollDesc = new JScrollPane(txtDescription);
        scrollDesc.setBorder(new LineBorder(BORDER_COLOR, 1));

        descCard.add(lblDescTitle, BorderLayout.NORTH);
        descCard.add(scrollDesc, BorderLayout.CENTER);

        panel.add(descCard, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createCommentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG_MAIN);
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));

        // Thread container
        commentsPanel = new JPanel();
        commentsPanel.setLayout(new BoxLayout(commentsPanel, BoxLayout.Y_AXIS));
        commentsPanel.setBackground(BG_CARD);
        commentsPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scroll = new JScrollPane(commentsPanel);
        scroll.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        // Add Comment box
        JPanel replyBox = new JPanel(new BorderLayout(8, 0));
        replyBox.setBackground(BG_CARD);
        replyBox.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));

        txtNewComment = new JTextArea(2, 40);
        txtNewComment.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtNewComment.setLineWrap(true);
        txtNewComment.setWrapStyleWord(true);
        txtNewComment.setBorder(new LineBorder(BORDER_COLOR, 1));

        btnAddComment = new JButton("Post Admin Reply");
        btnAddComment.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAddComment.setForeground(Color.WHITE);
        btnAddComment.setBackground(PRIMARY_BLUE);
        btnAddComment.setFocusPainted(false);
        btnAddComment.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAddComment.addActionListener(e -> handleAddComment());

        replyBox.add(new JScrollPane(txtNewComment), BorderLayout.CENTER);
        replyBox.add(btnAddComment, BorderLayout.EAST);

        panel.add(replyBox, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_CARD);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        String[] cols = {"Timestamp", "Changed By", "Old Status", "New Status", "Audit Note"};
        historyTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(historyTableModel);
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(320);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(renderer);
        table.getColumnModel().getColumn(2).setCellRenderer(renderer);
        table.getColumnModel().getColumn(3).setCellRenderer(renderer);

        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void loadTicketDataAsync() {
        SwingWorker<TicketLoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected TicketLoadResult doInBackground() {
                Optional<Ticket> tOpt = adminService.getTicketById(ticketId);
                List<User> staff = adminService.getActiveSupportStaff();
                List<TicketComment> comments = adminService.getTicketComments(ticketId);
                List<TicketHistory> history = adminService.getTicketHistory(ticketId);
                return new TicketLoadResult(tOpt.orElse(null), staff, comments, history);
            }

            @Override
            protected void done() {
                try {
                    TicketLoadResult res = get();
                    if (res.ticket == null) {
                        JOptionPane.showMessageDialog(AdminTicketDetailDialog.this,
                                "Ticket not found.", "Error", JOptionPane.ERROR_MESSAGE);
                        dispose();
                        return;
                    }
                    populateData(res);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(AdminTicketDetailDialog.this,
                            "Failed to load ticket data: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                    dispose();
                }
            }
        };
        worker.execute();
    }

    private void populateData(TicketLoadResult res) {
        this.ticket = res.ticket;
        this.staffList = res.staff;

        setTitle("Ticket Details: " + ticket.getTicketNumber() + " - " + ticket.getSubject());

        txtDescription.setText(ticket.getDescription());
        cmbPriority.setSelectedItem(ticket.getPriority());
        cmbStatus.setSelectedItem(ticket.getStatus());

        // Populate staff combo box (strictly active SUPPORT_STAFF users)
        cmbStaff.removeAllItems();
        cmbStaff.addItem(new StaffItem(null, "Unassigned"));

        StaffItem selectedItem = null;
        for (User u : staffList) {
            StaffItem item = new StaffItem(u.getId(), u.getFullName() + " (" + u.getEmail() + ")");
            cmbStaff.addItem(item);
            if (ticket.getAssignedStaffId() != null && ticket.getAssignedStaffId().equals(u.getId())) {
                selectedItem = item;
            }
        }

        if (selectedItem != null) {
            cmbStaff.setSelectedItem(selectedItem);
        } else {
            cmbStaff.setSelectedIndex(0);
        }

        // Populate Comments
        populateComments(res.comments);

        // Populate History
        populateHistory(res.history);
    }

    private void populateComments(List<TicketComment> comments) {
        commentsPanel.removeAll();
        if (comments.isEmpty()) {
            JLabel lblEmpty = new JLabel("No comments or discussion on this ticket yet.");
            lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            lblEmpty.setForeground(TEXT_MUTED);
            commentsPanel.add(lblEmpty);
        } else {
            for (TicketComment c : comments) {
                JPanel item = new JPanel(new BorderLayout(4, 4));
                item.setBackground(new Color(248, 250, 252));
                item.setBorder(new CompoundBorder(
                        new LineBorder(BORDER_COLOR, 1, true),
                        new EmptyBorder(8, 12, 8, 12)
                ));

                String roleStr = c.getUserRole() != null ? "[" + c.getUserRole() + "] " : "";
                String headerStr = roleStr + c.getUserName() + "  -  " +
                        (c.getCreatedAt() != null ? c.getCreatedAt().format(DATE_FORMATTER) : "");
                JLabel lblHead = new JLabel(headerStr);
                lblHead.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lblHead.setForeground(c.getUserRole() == Role.ADMIN ? PRIMARY_BLUE : TEXT_MAIN);

                JTextArea txt = new JTextArea(c.getCommentText());
                txt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                txt.setEditable(false);
                txt.setOpaque(false);
                txt.setLineWrap(true);
                txt.setWrapStyleWord(true);

                item.add(lblHead, BorderLayout.NORTH);
                item.add(txt, BorderLayout.CENTER);

                commentsPanel.add(item);
                commentsPanel.add(Box.createVerticalStrut(8));
            }
        }
        commentsPanel.revalidate();
        commentsPanel.repaint();
    }

    private void populateHistory(List<TicketHistory> history) {
        historyTableModel.setRowCount(0);
        for (TicketHistory h : history) {
            String timeStr = h.getChangedAt() != null ? h.getChangedAt().format(DATE_FORMATTER) : "-";
            String oldStatusStr = h.getOldStatus() != null ? h.getOldStatus().name() : "Initial";
            historyTableModel.addRow(new Object[]{
                    timeStr,
                    h.getChangedByName() != null ? h.getChangedByName() : "System",
                    oldStatusStr,
                    h.getNewStatus().name(),
                    h.getNote() != null ? h.getNote() : "-"
            });
        }
    }

    private void handleSaveChanges() {
        Priority newPriority = (Priority) cmbPriority.getSelectedItem();
        Status newStatus = (Status) cmbStatus.getSelectedItem();
        StaffItem staffItem = (StaffItem) cmbStaff.getSelectedItem();
        Long newStaffId = staffItem != null ? staffItem.id() : null;
        String note = txtAuditNote.getText().trim();

        if (newPriority == null || newStatus == null) {
            JOptionPane.showMessageDialog(this, "Priority and status cannot be null.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btnSaveChanges.setEnabled(false);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                adminService.updateTicket(ticketId, newPriority, newStatus, newStaffId, note);
                return null;
            }

            @Override
            protected void done() {
                btnSaveChanges.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(AdminTicketDetailDialog.this,
                            "Ticket #" + ticket.getTicketNumber() + " successfully updated!",
                            "Update Successful", JOptionPane.INFORMATION_MESSAGE);
                    txtAuditNote.setText("");
                    if (onUpdateCallback != null) {
                        onUpdateCallback.run();
                    }
                    loadTicketDataAsync(); // Reload updated data
                } catch (Exception ex) {
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(AdminTicketDetailDialog.this,
                            "Update failed: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    private void handleAddComment() {
        String commentText = txtNewComment.getText().trim();
        if (commentText.isEmpty()) {
            return;
        }

        btnAddComment.setEnabled(false);

        SwingWorker<TicketComment, Void> worker = new SwingWorker<>() {
            @Override
            protected TicketComment doInBackground() {
                return adminService.addAdminComment(ticketId, commentText);
            }

            @Override
            protected void done() {
                btnAddComment.setEnabled(true);
                try {
                    get();
                    txtNewComment.setText("");
                    // Reload comments
                    List<TicketComment> comments = adminService.getTicketComments(ticketId);
                    populateComments(comments);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(AdminTicketDetailDialog.this,
                            "Failed to post comment: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    public record StaffItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record TicketLoadResult(Ticket ticket, List<User> staff, List<TicketComment> comments, List<TicketHistory> history) {
    }
}

