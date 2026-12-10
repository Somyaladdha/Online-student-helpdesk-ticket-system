package edu.college.helpdesk.service;

import edu.college.helpdesk.dao.FeedbackDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.util.SessionManager;

import java.util.Optional;

/**
 * Service encapsulating authenticated student domain actions:
 * - Student feedback submission and retrieval for resolved/closed tickets
 * - Strict student ticket ownership validation
 * - Rating and comment length validation
 */
public class StudentService {

    public static final int MAX_COMMENT_LENGTH = 1000;

    private final TicketDao ticketDao;
    private final FeedbackDao feedbackDao;

    public StudentService() {
        this(new TicketDao(), new FeedbackDao());
    }

    public StudentService(TicketDao ticketDao, FeedbackDao feedbackDao) {
        this.ticketDao = ticketDao != null ? ticketDao : new TicketDao();
        this.feedbackDao = feedbackDao != null ? feedbackDao : new FeedbackDao();
    }

    /**
     * Submits student feedback on a resolved or closed ticket.
     * Enforces that:
     * 1. User is authenticated and possesses the STUDENT role.
     * 2. The ticket exists and belongs to the authenticated student (never trusts caller-supplied student ID).
     * 3. The ticket status is either RESOLVED or CLOSED.
     * 4. Rating is between 1 and 5.
     * 5. Optional comments do not exceed 1000 characters.
     * 6. No duplicate feedback exists for the ticket.
     *
     * @param ticketId ticket ID
     * @param rating 1 to 5 star rating
     * @param comments optional student comments
     * @return persisted Feedback entity
     */
    public Feedback submitFeedback(Long ticketId, int rating, String comments) {
        if (!SessionManager.isLoggedIn() || !SessionManager.isStudent()) {
            throw new SecurityException("Authentication Required: Only authenticated students can submit ticket feedback.");
        }

        Long authenticatedStudentId = SessionManager.getCurrentUserId();
        if (authenticatedStudentId == null) {
            throw new SecurityException("No valid student session detected.");
        }

        if (ticketId == null) {
            throw new IllegalArgumentException("Ticket ID cannot be null.");
        }

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }

        if (comments != null && comments.trim().length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("Feedback comments cannot exceed " + MAX_COMMENT_LENGTH + " characters.");
        }

        // Enforce ticket existence and ownership
        Optional<Ticket> ticketOpt = ticketDao.findById(ticketId);
        if (ticketOpt.isEmpty()) {
            throw new IllegalArgumentException("Ticket #" + ticketId + " does not exist.");
        }

        Ticket ticket = ticketOpt.get();
        if (!authenticatedStudentId.equals(ticket.getStudentId())) {
            throw new SecurityException("Access Denied: You can only submit feedback for your own tickets.");
        }

        // Enforce ticket status rule (RESOLVED or CLOSED only)
        if (ticket.getStatus() != Status.RESOLVED && ticket.getStatus() != Status.CLOSED) {
            throw new IllegalStateException("Feedback can only be submitted for tickets that are RESOLVED or CLOSED (Current status: " + ticket.getStatus() + ").");
        }

        // Enforce duplicate check
        if (feedbackDao.existsByTicketIdAndStudentId(ticketId, authenticatedStudentId)) {
            throw new IllegalStateException("Feedback has already been submitted for this ticket.");
        }

        String sanitizedComment = (comments != null && !comments.trim().isEmpty()) ? comments.trim() : null;
        Feedback feedback = new Feedback(ticketId, authenticatedStudentId, rating, sanitizedComment);
        return feedbackDao.create(feedback);
    }

    /**
     * Retrieves existing feedback for a ticket if already submitted by the current student.
     *
     * @param ticketId ticket ID
     * @return Optional containing Feedback if submitted
     */
    public Optional<Feedback> getFeedbackForTicket(Long ticketId) {
        if (!SessionManager.isLoggedIn()) {
            return Optional.empty();
        }

        Long studentId = SessionManager.getCurrentUserId();
        if (studentId == null || ticketId == null) {
            return Optional.empty();
        }

        return feedbackDao.findByTicketIdAndStudentId(ticketId, studentId);
    }
}

