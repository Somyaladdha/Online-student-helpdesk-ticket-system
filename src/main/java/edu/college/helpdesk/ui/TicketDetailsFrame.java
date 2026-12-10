package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.service.StudentService;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Student Ticket Details View & Resolution Feedback Interface.
 * Strictly verifies ticket ownership through the service/DAO layer.
 * Displays comprehensive ticket details, resolution status, and enables
 * students to submit 1-5 star ratings and comments on RESOLVED or CLOSED tickets.
 */
public class TicketDetailsFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // UI Palette consistent with dashboard and ticket frames
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);       // Blue 600

    private final TicketDao ticketDao;
    private final StudentService studentService;
    private final JFrame parentFrame;
    private final Long ticketId;
    private final String ticketNumber;
    private Ticket ticket;

    // Feedback dynamic panel container
    private JPanel feedbackCardContainer;
    private CardLayout feedbackCardLayout;

    public TicketDetailsFrame(Long ticketId, JFrame parentFrame) {
        this(ticketId, null, parentFrame, new TicketDao(), new StudentService());
    }

    public TicketDetailsFrame(String ticketNumber, JFrame parentFrame) {
        this(null, ticketNumber, parentFrame, new TicketDao(), new StudentService());
    }

    public TicketDetailsFrame(Long ticketId, String ticketNumber, JFrame parentFrame, TicketDao ticketDao) {
        this(ticketId, ticketNumber, parentFrame, ticketDao, new StudentService());
    }

    public TicketDetailsFrame(Long ticketId, String ticketNumber, JFrame parentFrame,
                              TicketDao ticketDao, StudentService studentService) {
        this.ticketId = ticketId;
        this.ticketNumber = ticketNumber;
        this.parentFrame = parentFrame;
        this.ticketDao = ticketDao != null ? ticketDao : new TicketDao();
        this.studentService = studentService != null ? studentService : new StudentService();

        initFrame();
    }

    private void initFrame() {
        // Enforce strict student ownership check
        Long currentStudentId = SessionManager.getCurrentUserId();
        if (currentStudentId == null) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "No authenticated student session found. Please log in.",
                    "Authentication Required",
                    JOptionPane.WARNING_MESSAGE
            );
            dispose();
            return;
        }

        Optional<Ticket> ticketOpt;
        if (ticketId != null) {
            ticketOpt = ticketDao.findByIdAndStudentId(ticketId, currentStudentId);
        } else if (ticketNumber != null && !ticketNumber.isBlank()) {
            ticketOpt = ticketDao.findByTicketNumberAndStudentId(ticketNumber, currentStudentId);
        } else {
            ticketOpt = Optional.empty();
        }

        if (ticketOpt.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Access Denied: Ticket does not exist or you do not have permission to view it.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        this.ticket = ticketOpt.get();

        setTitle("Ticket Details: " + ticket.getTicketNumber() + " - Online Helpdesk");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(880, 740));
        setMinimumSize(new Dimension(760, 620));

        JPanel rootPane = new JPanel(new BorderLayout());
        rootPane.setBackground(BG_MAIN);

        rootPane.add(createHeaderPanel(), BorderLayout.NORTH);
        rootPane.add(createScrollableContentPanel(), BorderLayout.CENTER);
        rootPane.add(createBottomPanel(), BorderLayout.SOUTH);

        setContentPane(rootPane);
        pack();
        setLocationRelativeTo(parentFrame);
        setVisible(true);

        loadFeedbackState();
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

        JLabel titleLabel = new JLabel("Ticket: " + ticket.getTicketNumber());
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(TEXT_MAIN);

        String catName = ticket.getCategoryName() != null ? ticket.getCategoryName() : "General";
        JLabel subtitleLabel = new JLabel("Category: " + catName + "  |  Submitted by: " + ticket.getStudentName());
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitleLabel.setForeground(TEXT_MUTED);

        titleBox.add(titleLabel);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitleLabel);

        // Header right badges (Status & Priority)
        JPanel badgeBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        badgeBox.setOpaque(false);

        JLabel statusBadge = createStatusBadge(ticket.getStatus());
        JLabel priorityBadge = createPriorityBadge(ticket.getPriority());

        badgeBox.add(priorityBadge);
        badgeBox.add(statusBadge);

        header.add(titleBox, BorderLayout.WEST);
        header.add(badgeBox, BorderLayout.EAST);

        return header;
    }

    private JScrollPane createScrollableContentPanel() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);
        container.setBorder(new EmptyBorder(18, 24, 18, 24));

        // 1. Ticket Overview Card
        container.add(createTicketOverviewCard());
        container.add(Box.createVerticalStrut(18));

        // 2. Feedback Section (Form or Submitted Status or Pending Banner)
        feedbackCardLayout = new CardLayout();
        feedbackCardContainer = new JPanel(feedbackCardLayout);
        feedbackCardContainer.setOpaque(false);

        // Add placeholder loading card
        JPanel pnlLoading = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 20));
        pnlLoading.setBackground(BG_CARD);
        pnlLoading.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        JLabel lblLoading = new JLabel("Checking feedback status...");
        lblLoading.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblLoading.setForeground(TEXT_MUTED);
        pnlLoading.add(lblLoading);
        feedbackCardContainer.add(pnlLoading, "LOADING");

        container.add(feedbackCardContainer);

        JScrollPane scrollPane = new JScrollPane(container);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_MAIN);
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);

        return scrollPane;
    }

    private JPanel createTicketOverviewCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Row 0: Subject
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        JLabel lblSubject = new JLabel("Subject:");
        lblSubject.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSubject.setForeground(TEXT_MAIN);
        card.add(lblSubject, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField txtSubject = new JTextField(ticket.getSubject());
        txtSubject.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSubject.setEditable(false);
        txtSubject.setBackground(new Color(248, 250, 252));
        txtSubject.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(6, 10, 6, 10)));
        card.add(txtSubject, gbc);

        // Row 1: Timeline
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel lblDates = new JLabel("Timeline:");
        lblDates.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDates.setForeground(TEXT_MAIN);
        card.add(lblDates, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        String createdStr = ticket.getCreatedAt() != null ? ticket.getCreatedAt().format(DATE_FORMATTER) : "-";
        String updatedStr = ticket.getUpdatedAt() != null ? ticket.getUpdatedAt().format(DATE_FORMATTER) : "-";
        String resolvedStr = ticket.getResolvedAt() != null ? ticket.getResolvedAt().format(DATE_FORMATTER) : "Pending";
        String staffStr = ticket.getAssignedStaffName() != null ? ticket.getAssignedStaffName() : "Pending Assignment";

        JLabel lblDateValues = new JLabel(String.format("Created: %s   |   Updated: %s   |   Resolved: %s   |   Staff: %s",
                createdStr, updatedStr, resolvedStr, staffStr));
        lblDateValues.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDateValues.setForeground(TEXT_MUTED);
        card.add(lblDateValues, gbc);

        // Row 2: Description
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel lblDesc = new JLabel("Description:");
        lblDesc.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDesc.setForeground(TEXT_MAIN);
        card.add(lblDesc, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;

        JTextArea txtDesc = new JTextArea(ticket.getDescription(), 5, 20);
        txtDesc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtDesc.setEditable(false);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        txtDesc.setBackground(new Color(248, 250, 252));
        txtDesc.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane scrollDesc = new JScrollPane(txtDesc);
        scrollDesc.setBorder(new LineBorder(BORDER_COLOR, 1));
        card.add(scrollDesc, gbc);

        return card;
    }

    private void loadFeedbackState() {
        boolean canSubmit = (ticket.getStatus() == Status.RESOLVED || ticket.getStatus() == Status.CLOSED);

        if (!canSubmit) {
            JPanel lockedPanel = createFeedbackLockedPanel();
            feedbackCardContainer.add(lockedPanel, "LOCKED");
            feedbackCardLayout.show(feedbackCardContainer, "LOCKED");
            return;
        }

        SwingWorker<Optional<Feedback>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<Feedback> doInBackground() {
                return studentService.getFeedbackForTicket(ticket.getId());
            }

            @Override
            protected void done() {
                try {
                    Optional<Feedback> existingOpt = get();
                    if (existingOpt.isPresent()) {
                        JPanel submittedPanel = createFeedbackSubmittedPanel(existingOpt.get());
                        feedbackCardContainer.add(submittedPanel, "SUBMITTED");
                        feedbackCardLayout.show(feedbackCardContainer, "SUBMITTED");
                    } else {
                        JPanel formPanel = createFeedbackFormPanel();
                        feedbackCardContainer.add(formPanel, "FORM");
                        feedbackCardLayout.show(feedbackCardContainer, "FORM");
                    }
                } catch (Exception ex) {
                    JPanel errPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
                    errPanel.setBackground(BG_CARD);
                    errPanel.add(new JLabel("Failed to verify feedback status: " + ex.getMessage()));
                    feedbackCardContainer.add(errPanel, "ERROR");
                    feedbackCardLayout.show(feedbackCardContainer, "ERROR");
                }
            }
        };
        worker.execute();
    }

    private JPanel createFeedbackLockedPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(248, 250, 252)); // Slate 50
        panel.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(16, 20, 16, 20)
        ));

        JLabel title = new JLabel("Satisfaction Feedback: Locked");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(TEXT_MUTED);

        JLabel msg = new JLabel("<html>This ticket is currently in <b>" + ticket.getStatus().name() + "</b> status. " +
                "Once campus support staff marks your inquiry as <b>RESOLVED</b> or <b>CLOSED</b>, " +
                "a 5-star rating and feedback form will unlock here so you can review the service received.</html>");
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msg.setForeground(TEXT_MUTED);

        panel.add(title, BorderLayout.NORTH);
        panel.add(Box.createVerticalStrut(6), BorderLayout.CENTER);
        panel.add(msg, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createFeedbackSubmittedPanel(Feedback feedback) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_CARD);
        panel.setBorder(new CompoundBorder(
                new LineBorder(new Color(16, 185, 129), 1, true), // Emerald 500 border
                new EmptyBorder(18, 20, 18, 20)
        ));

        JLabel title = new JLabel("Your Feedback & Satisfaction Rating [Submitted]");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(new Color(4, 120, 87)); // Emerald 700

        String starStr = "★".repeat(feedback.getRating()) + "☆".repeat(5 - feedback.getRating()) + " (" + feedback.getRating() + " / 5 Stars)";
        JLabel lblRating = new JLabel("Rating: " + starStr);
        lblRating.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblRating.setForeground(new Color(217, 119, 6)); // Amber 600

        String dateStr = feedback.getCreatedAt() != null ? feedback.getCreatedAt().format(DATE_FORMATTER) : "-";
        JLabel lblDate = new JLabel("Submitted on: " + dateStr);
        lblDate.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDate.setForeground(TEXT_MUTED);

        JLabel lblCommentsTitle = new JLabel("Your Comments:");
        lblCommentsTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCommentsTitle.setForeground(TEXT_MAIN);

        String commentText = (feedback.getComments() != null && !feedback.getComments().isBlank())
                ? feedback.getComments() : "(No written comments provided)";
        JTextArea txtComment = new JTextArea(commentText);
        txtComment.setEditable(false);
        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);
        txtComment.setBackground(new Color(248, 250, 252));
        txtComment.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtComment.setBorder(new EmptyBorder(8, 8, 8, 8));

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblRating);
        panel.add(Box.createVerticalStrut(4));
        panel.add(lblDate);
        panel.add(Box.createVerticalStrut(10));
        panel.add(lblCommentsTitle);
        panel.add(Box.createVerticalStrut(4));
        panel.add(new JScrollPane(txtComment));

        return panel;
    }

    private JPanel createFeedbackFormPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG_CARD);
        panel.setBorder(new CompoundBorder(
                new LineBorder(new Color(59, 130, 246), 1, true), // Blue accent
                new EmptyBorder(18, 20, 18, 20)
        ));

        // Form header
        JPanel headerBox = new JPanel();
        headerBox.setLayout(new BoxLayout(headerBox, BoxLayout.Y_AXIS));
        headerBox.setOpaque(false);

        JLabel title = new JLabel("Rate Helpdesk Support for this Ticket");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("This ticket has been marked as " + ticket.getStatus().name() + ". Please let us know how satisfied you are with the assistance provided.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(TEXT_MUTED);

        headerBox.add(title);
        headerBox.add(Box.createVerticalStrut(3));
        headerBox.add(subtitle);

        panel.add(headerBox, BorderLayout.NORTH);

        // Rating Radio Buttons
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel lblRate = new JLabel("Select Rating (1 to 5 Stars) *:");
        lblRate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblRate.setForeground(TEXT_MAIN);

        JPanel starsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        starsPanel.setOpaque(false);

        ButtonGroup ratingGroup = new ButtonGroup();
        JRadioButton rb5 = new JRadioButton("5 - Excellent ★★★★★", true);
        JRadioButton rb4 = new JRadioButton("4 - Good ★★★★☆");
        JRadioButton rb3 = new JRadioButton("3 - Average ★★★☆☆");
        JRadioButton rb2 = new JRadioButton("2 - Poor ★★☆☆☆");
        JRadioButton rb1 = new JRadioButton("1 - Very Poor ★☆☆☆☆");

        JRadioButton[] rbs = {rb5, rb4, rb3, rb2, rb1};
        for (JRadioButton rb : rbs) {
            rb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            rb.setOpaque(false);
            ratingGroup.add(rb);
            starsPanel.add(rb);
        }

        body.add(lblRate);
        body.add(starsPanel);
        body.add(Box.createVerticalStrut(10));

        // Optional Comments Text Area with character counter
        JPanel commentHeader = new JPanel(new BorderLayout());
        commentHeader.setOpaque(false);

        JLabel lblComments = new JLabel("Optional Comments / Suggestions:");
        lblComments.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblComments.setForeground(TEXT_MAIN);

        JLabel lblCharCount = new JLabel("1000 characters remaining");
        lblCharCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCharCount.setForeground(TEXT_MUTED);

        commentHeader.add(lblComments, BorderLayout.WEST);
        commentHeader.add(lblCharCount, BorderLayout.EAST);

        JTextArea txtComment = new JTextArea(4, 20);
        txtComment.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);
        txtComment.setBorder(new EmptyBorder(6, 6, 6, 6));

        txtComment.getDocument().addDocumentListener(new DocumentListener() {
            private void updateCount() {
                int remaining = StudentService.MAX_COMMENT_LENGTH - txtComment.getText().length();
                if (remaining >= 0) {
                    lblCharCount.setText(remaining + " characters remaining");
                    lblCharCount.setForeground(TEXT_MUTED);
                } else {
                    lblCharCount.setText("Exceeded limit by " + Math.abs(remaining) + " characters");
                    lblCharCount.setForeground(new Color(220, 38, 38));
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { updateCount(); }
            @Override public void removeUpdate(DocumentEvent e) { updateCount(); }
            @Override public void changedUpdate(DocumentEvent e) { updateCount(); }
        });

        JScrollPane scrollComment = new JScrollPane(txtComment);
        scrollComment.setBorder(new LineBorder(BORDER_COLOR, 1));

        body.add(commentHeader);
        body.add(Box.createVerticalStrut(4));
        body.add(scrollComment);

        panel.add(body, BorderLayout.CENTER);

        // Submit Button Panel
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        actionPanel.setOpaque(false);

        JButton btnSubmit = new JButton("Submit Satisfaction Feedback");
        btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSubmit.setBackground(PRIMARY_BLUE);
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setFocusPainted(false);
        btnSubmit.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSubmit.setBorder(new CompoundBorder(
                new LineBorder(new Color(29, 78, 216), 1, true),
                new EmptyBorder(8, 20, 8, 20)
        ));

        btnSubmit.addActionListener(e -> {
            int selectedRating = 5;
            if (rb5.isSelected()) selectedRating = 5;
            else if (rb4.isSelected()) selectedRating = 4;
            else if (rb3.isSelected()) selectedRating = 3;
            else if (rb2.isSelected()) selectedRating = 2;
            else if (rb1.isSelected()) selectedRating = 1;

            String commentStr = txtComment.getText().trim();
            if (commentStr.length() > StudentService.MAX_COMMENT_LENGTH) {
                JOptionPane.showMessageDialog(this,
                        "Comments cannot exceed " + StudentService.MAX_COMMENT_LENGTH + " characters.",
                        "Character Limit Exceeded",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("Submitting...");

            final int finalRating = selectedRating;
            SwingWorker<Feedback, Void> submitWorker = new SwingWorker<>() {
                @Override
                protected Feedback doInBackground() {
                    return studentService.submitFeedback(ticket.getId(), finalRating, commentStr);
                }

                @Override
                protected void done() {
                    try {
                        Feedback created = get();
                        JOptionPane.showMessageDialog(TicketDetailsFrame.this,
                                "Thank you! Your feedback has been recorded successfully.",
                                "Feedback Submitted",
                                JOptionPane.INFORMATION_MESSAGE);
                        JPanel submittedPanel = createFeedbackSubmittedPanel(created);
                        feedbackCardContainer.add(submittedPanel, "SUBMITTED");
                        feedbackCardLayout.show(feedbackCardContainer, "SUBMITTED");
                    } catch (Exception ex) {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Satisfaction Feedback");
                        String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                        JOptionPane.showMessageDialog(TicketDetailsFrame.this,
                                msg,
                                "Submission Failed",
                                JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            submitWorker.execute();
        });

        actionPanel.add(btnSubmit);
        panel.add(actionPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 14));
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton btnClose = new JButton("Close / Back");
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnClose.setForeground(TEXT_MAIN);
        btnClose.setBackground(Color.WHITE);
        btnClose.setFocusPainted(false);
        btnClose.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClose.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 20, 8, 20)
        ));
        btnClose.addActionListener(e -> {
            if (parentFrame != null) {
                parentFrame.toFront();
            }
            dispose();
        });

        bottom.add(btnClose);
        return bottom;
    }

    private JLabel createStatusBadge(Status status) {
        String labelText = switch (status) {
            case OPEN -> "[OPEN] Open";
            case IN_PROGRESS -> "[IN PROGRESS] In Progress";
            case RESOLVED -> "[RESOLVED] Resolved";
            case CLOSED -> "[CLOSED] Closed";
        };

        Color fg = switch (status) {
            case OPEN -> new Color(180, 83, 9);         // Amber 700
            case IN_PROGRESS -> new Color(67, 56, 202); // Indigo 700
            case RESOLVED -> new Color(4, 120, 87);     // Emerald 700
            case CLOSED -> new Color(71, 85, 105);      // Slate 600
        };

        Color bg = switch (status) {
            case OPEN -> new Color(254, 243, 199);      // Amber 100
            case IN_PROGRESS -> new Color(224, 231, 255);// Indigo 100
            case RESOLVED -> new Color(209, 250, 229);  // Emerald 100
            case CLOSED -> new Color(241, 245, 249);   // Slate 100
        };

        JLabel badge = new JLabel(labelText);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(fg);
        badge.setOpaque(true);
        badge.setBackground(bg);
        badge.setBorder(new CompoundBorder(
                new LineBorder(fg, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return badge;
    }

    private JLabel createPriorityBadge(Priority priority) {
        String labelText = switch (priority) {
            case URGENT -> "[!] URGENT";
            case HIGH -> "[^] HIGH";
            case MEDIUM -> "[-] MEDIUM";
            case LOW -> "[v] LOW";
        };

        Color fg = switch (priority) {
            case URGENT -> new Color(185, 28, 28);   // Red 700
            case HIGH -> new Color(180, 83, 9);       // Amber 700
            case MEDIUM -> new Color(29, 78, 216);    // Blue 700
            case LOW -> new Color(71, 85, 105);       // Slate 600
        };

        Color bg = switch (priority) {
            case URGENT -> new Color(254, 226, 226); // Red 100
            case HIGH -> new Color(254, 243, 199);   // Amber 100
            case MEDIUM -> new Color(219, 234, 254); // Blue 100
            case LOW -> new Color(241, 245, 249);    // Slate 100
        };

        JLabel badge = new JLabel(labelText);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(fg);
        badge.setOpaque(true);
        badge.setBackground(bg);
        badge.setBorder(new CompoundBorder(
                new LineBorder(fg, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return badge;
    }
}
