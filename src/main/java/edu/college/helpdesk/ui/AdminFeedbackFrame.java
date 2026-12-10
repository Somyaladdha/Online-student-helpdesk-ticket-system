package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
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
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin Student Feedback & Service Satisfaction Console.
 * Restricted to administrators. Displays student ratings, comments, and submission timestamps
 * for resolved and closed tickets.
 */
public class AdminFeedbackFrame extends JFrame {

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
    private JComboBox<String> cmbRatingFilter;
    private JTable feedbackTable;
    private DefaultTableModel tableModel;
    private JLabel lblStatusCount;

    // Stat metric chips
    private JLabel lblAvgRating;
    private JLabel lblTotalReviews;

    private CardLayout tableCardLayout;
    private JPanel tableContainerPanel;
    private JLabel errorDetailLabel;

    private final List<Feedback> currentFeedbacks = new ArrayList<>();

    public AdminFeedbackFrame() {
        this(null, new AdminService());
    }

    public AdminFeedbackFrame(JFrame parentFrame) {
        this(parentFrame, new AdminService());
    }

    public AdminFeedbackFrame(JFrame parentFrame, AdminService adminService) {
        this.parentFrame = parentFrame;
        this.adminService = adminService != null ? adminService : new AdminService();

        // Enforce ADMIN role
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Access Denied: Administrator authority required to view student feedback.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        initUI();
        loadFeedback();
    }

    private void initUI() {
        setTitle("Student Feedback & Satisfaction Ratings - Helpdesk Administration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1120, 720));
        setMinimumSize(new Dimension(920, 600));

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

        JLabel title = new JLabel("Student Feedback & Ratings");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("Review satisfaction ratings and comments submitted by students on resolved support tickets.");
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

        JButton btnRefresh = createStyledButton("Refresh", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnRefresh.addActionListener(e -> loadFeedback());

        actionBox.add(btnBack);
        actionBox.add(btnRefresh);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actionBox, BorderLayout.EAST);

        return header;
    }

    private JPanel createCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(16, 24, 12, 24));

        // Top summary metrics card + filter toolbar
        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);

        JPanel summaryCard = new JPanel(new GridLayout(1, 2, 16, 0));
        summaryCard.setOpaque(false);

        lblAvgRating = new JLabel("Average Rating: -");
        lblAvgRating.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblAvgRating.setForeground(new Color(217, 119, 6)); // Amber 600

        JPanel card1 = createSummaryChip("Average Satisfaction", lblAvgRating, new Color(254, 243, 199), new Color(245, 158, 11));

        lblTotalReviews = new JLabel("Total Feedback: 0");
        lblTotalReviews.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalReviews.setForeground(PRIMARY_BLUE);

        JPanel card2 = createSummaryChip("Submissions Received", lblTotalReviews, new Color(219, 234, 254), PRIMARY_BLUE);

        summaryCard.add(card1);
        summaryCard.add(card2);

        topPanel.add(summaryCard, BorderLayout.NORTH);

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
        txtSearch.addActionListener(e -> loadFeedback());

        JLabel lblRating = new JLabel("Rating:");
        lblRating.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRating.setForeground(TEXT_MAIN);

        cmbRatingFilter = new JComboBox<>(new String[]{
                "All Ratings",
                "[★★★★★] 5 Stars Only",
                "[★★★★☆] 4 Stars Only",
                "[★★★☆☆] 3 Stars Only",
                "[★★☆☆☆] 2 Stars Only",
                "[★☆☆☆☆] 1 Star Only"
        });
        cmbRatingFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbRatingFilter.setBackground(Color.WHITE);
        cmbRatingFilter.addActionListener(e -> loadFeedback());

        JButton btnFilter = createStyledButton("Search", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnFilter.addActionListener(e -> loadFeedback());

        JButton btnClear = createStyledButton("Clear", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnClear.addActionListener(e -> {
            txtSearch.setText("");
            cmbRatingFilter.setSelectedIndex(0);
            loadFeedback();
        });

        filterBar.add(lblSearch);
        filterBar.add(txtSearch);
        filterBar.add(lblRating);
        filterBar.add(cmbRatingFilter);
        filterBar.add(btnFilter);
        filterBar.add(btnClear);

        topPanel.add(filterBar, BorderLayout.SOUTH);

        center.add(topPanel, BorderLayout.NORTH);

        // Table / State Cards
        tableCardLayout = new CardLayout();
        tableContainerPanel = new JPanel(tableCardLayout);
        tableContainerPanel.setOpaque(false);

        // 1. Table Panel
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(BG_CARD);
        tablePanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        String[] cols = {"Ticket #", "Subject", "Student Name", "Rating", "Comments", "Submission Date"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        feedbackTable = new JTable(tableModel);
        feedbackTable.setRowHeight(36);
        feedbackTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        feedbackTable.setShowVerticalLines(false);
        feedbackTable.setShowHorizontalLines(true);
        feedbackTable.setGridColor(new Color(241, 245, 249));
        feedbackTable.setFillsViewportHeight(true);

        JTableHeader th = feedbackTable.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setBackground(new Color(248, 250, 252));
        th.setForeground(new Color(71, 85, 105));
        th.setPreferredSize(new Dimension(0, 36));

        feedbackTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        feedbackTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        feedbackTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        feedbackTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        feedbackTable.getColumnModel().getColumn(4).setPreferredWidth(300);
        feedbackTable.getColumnModel().getColumn(5).setPreferredWidth(140);

        feedbackTable.setDefaultRenderer(Object.class, new FeedbackCellRenderer());

        JScrollPane sp = new JScrollPane(feedbackTable);
        sp.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(sp, BorderLayout.CENTER);

        // 2. Empty Panel
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setBackground(BG_CARD);
        emptyPanel.setBorder(new EmptyBorder(60, 20, 60, 20));

        JLabel lblEmptyTitle = new JLabel("No Feedback Submissions Found");
        lblEmptyTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblEmptyTitle.setForeground(TEXT_MAIN);
        lblEmptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEmptyMsg = new JLabel("No student feedback records match the current search filters.");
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

        JLabel lblErrTitle = new JLabel("Unable to Load Student Feedback");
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
        JLabel lblLoading = new JLabel("Loading student feedback from MySQL database...");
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

    private JPanel createSummaryChip(String title, JLabel valueLabel, Color bg, Color accent) {
        JPanel chip = new JPanel(new BorderLayout());
        chip.setBackground(BG_CARD);
        chip.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTitle.setForeground(TEXT_MUTED);

        chip.add(lblTitle, BorderLayout.NORTH);
        chip.add(valueLabel, BorderLayout.CENTER);
        return chip;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(12, 24, 12, 24)
        ));

        lblStatusCount = new JLabel("Loaded 0 feedback records");
        lblStatusCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatusCount.setForeground(TEXT_MUTED);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnViewTicket = createStyledButton("View Associated Ticket", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnViewTicket.addActionListener(e -> handleViewTicket());

        actions.add(btnViewTicket);

        bottom.add(lblStatusCount, BorderLayout.WEST);
        bottom.add(actions, BorderLayout.EAST);

        return bottom;
    }

    private void loadFeedback() {
        tableCardLayout.show(tableContainerPanel, "LOADING");

        String search = txtSearch.getText().trim();
        int filterIdx = cmbRatingFilter.getSelectedIndex();
        Integer ratingFilter = switch (filterIdx) {
            case 1 -> 5;
            case 2 -> 4;
            case 3 -> 3;
            case 4 -> 2;
            case 5 -> 1;
            default -> null;
        };

        SwingWorker<List<Feedback>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Feedback> doInBackground() {
                return adminService.getAllFeedback(search.isEmpty() ? null : search, ratingFilter);
            }

            @Override
            protected void done() {
                try {
                    List<Feedback> list = get();
                    currentFeedbacks.clear();
                    currentFeedbacks.addAll(list);

                    tableModel.setRowCount(0);
                    double totalRatingSum = 0;
                    for (Feedback fb : list) {
                        totalRatingSum += fb.getRating();
                        String dateStr = fb.getCreatedAt() != null ? fb.getCreatedAt().format(DATE_FORMATTER) : "-";
                        String stars = "★".repeat(fb.getRating()) + "☆".repeat(5 - fb.getRating()) + " (" + fb.getRating() + "/5)";
                        String studentInfo = (fb.getStudentName() != null ? fb.getStudentName() : "Student #" + fb.getStudentId());

                        tableModel.addRow(new Object[]{
                                fb.getTicketNumber() != null ? fb.getTicketNumber() : "Ticket #" + fb.getTicketId(),
                                fb.getTicketSubject() != null ? fb.getTicketSubject() : "-",
                                studentInfo,
                                stars,
                                fb.getComments() != null ? fb.getComments() : "(No written comment)",
                                dateStr
                        });
                    }

                    if (!list.isEmpty()) {
                        double avg = totalRatingSum / list.size();
                        lblAvgRating.setText(String.format("Average Rating: %.2f / 5.00 ★", avg));
                    } else {
                        lblAvgRating.setText("Average Rating: -");
                    }
                    lblTotalReviews.setText("Total Feedback: " + list.size());
                    lblStatusCount.setText("Showing " + list.size() + " feedback submission(s)");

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

    private void handleViewTicket() {
        int row = feedbackTable.getSelectedRow();
        if (row < 0 || row >= currentFeedbacks.size()) {
            JOptionPane.showMessageDialog(this, "Please select a feedback record from the table to view the associated ticket.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Feedback fb = currentFeedbacks.get(row);
        new AdminTicketDetailDialog(this, fb.getTicketId(), this::loadFeedback).setVisible(true);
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

    private static class FeedbackCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);

            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            }

            if (col == 3 && value instanceof String str) {
                setFont(getFont().deriveFont(Font.BOLD));
                if (str.startsWith("★★★★★") || str.startsWith("★★★★")) {
                    setForeground(new Color(4, 120, 87)); // Emerald 700
                } else if (str.startsWith("★★★")) {
                    setForeground(new Color(217, 119, 6)); // Amber 600
                } else {
                    setForeground(new Color(220, 38, 38)); // Red 600
                }
            } else if (col == 0) {
                setFont(getFont().deriveFont(Font.BOLD));
                setForeground(PRIMARY_BLUE);
            } else {
                setForeground(TEXT_MAIN);
                setFont(getFont().deriveFont(Font.PLAIN));
            }

            return c;
        }
    }
}
