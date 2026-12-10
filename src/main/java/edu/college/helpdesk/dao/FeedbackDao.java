package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Feedback entries.
 */
public class FeedbackDao {

    private static final String SQL_INSERT =
            "INSERT INTO feedback (ticket_id, student_id, rating, comments) VALUES (?, ?, ?, ?)";

    private static final String SQL_FIND_BY_TICKET_ID =
            "SELECT id, ticket_id, student_id, rating, comments, created_at FROM feedback WHERE ticket_id = ?";

    private static final String SQL_FIND_BY_TICKET_AND_STUDENT =
            "SELECT id, ticket_id, student_id, rating, comments, created_at " +
            "FROM feedback WHERE ticket_id = ? AND student_id = ?";

    /**
     * Submits feedback for a ticket. Enforces one feedback entry per ticket per student.
     *
     * @param feedback feedback entity to persist
     * @return persisted Feedback with generated ID populated
     */
    public Feedback create(Feedback feedback) {
        if (feedback == null) {
            throw new IllegalArgumentException("Feedback entity cannot be null.");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, feedback.getTicketId());
            ps.setLong(2, feedback.getStudentId());
            ps.setInt(3, feedback.getRating());

            if (feedback.getComments() != null) {
                ps.setString(4, feedback.getComments().trim());
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Submitting feedback failed, no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    feedback.setId(generatedKeys.getLong(1));
                } else {
                    throw new DatabaseException("Submitting feedback failed, no ID obtained.");
                }
            }

            feedback.setCreatedAt(LocalDateTime.now());
            return feedback;
        } catch (SQLException e) {
            // Check for duplicate rating by student on the same ticket (MySQL error code 1062)
            if (e.getErrorCode() == 1062) {
                throw new DatabaseException("Feedback has already been submitted for this ticket.", e);
            }
            throw new DatabaseException("Failed to persist feedback.", e);
        }
    }

    /**
     * Finds feedback for a given ticket.
     *
     * @param ticketId primary key ID of the ticket
     * @return Optional containing Feedback if found, or empty Optional
     */
    public Optional<Feedback> findByTicketId(Long ticketId) {
        if (ticketId == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_ID)) {

            ps.setLong(1, ticketId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToFeedback(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query feedback by ticket ID.", e);
        }
    }

    /**
     * Finds feedback for a given ticket submitted by a specific student.
     *
     * @param ticketId primary key ID of the ticket
     * @param studentId primary key ID of the student
     * @return Optional containing Feedback if found, or empty Optional
     */
    public Optional<Feedback> findByTicketIdAndStudentId(Long ticketId, Long studentId) {
        if (ticketId == null || studentId == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_AND_STUDENT)) {

            ps.setLong(1, ticketId);
            ps.setLong(2, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToFeedback(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query feedback by ticket and student ID.", e);
        }
    }

    /**
     * Checks if a student has already submitted feedback for a specific ticket.
     *
     * @param ticketId ticket ID
     * @param studentId student user ID
     * @return true if feedback exists
     */
    public boolean existsByTicketIdAndStudentId(Long ticketId, Long studentId) {
        if (ticketId == null || studentId == null) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM feedback WHERE ticket_id = ? AND student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, ticketId);
            ps.setLong(2, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check feedback existence.", e);
        }
    }

    /**
     * Retrieves all feedback records joined with ticket number, subject, and student user details.
     * Supports search filtering by keyword and rating star count.
     *
     * @param search optional keyword matching ticket number, subject, student name or email
     * @param ratingFilter optional rating filter (1-5), or null for all
     * @return List of Feedback entities with transient display fields populated
     */
    public List<Feedback> findAllWithDetails(String search, Integer ratingFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT f.id, f.ticket_id, t.ticket_number, t.subject AS ticket_subject, " +
                "       f.student_id, u.full_name AS student_name, u.email AS student_email, " +
                "       f.rating, f.comments, f.created_at " +
                "FROM feedback f " +
                "JOIN tickets t ON f.ticket_id = t.id " +
                "JOIN users u ON f.student_id = u.id " +
                "WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(t.ticket_number) LIKE ? OR LOWER(t.subject) LIKE ? OR LOWER(u.full_name) LIKE ? OR LOWER(u.email) LIKE ?) ");
            String likeParam = "%" + search.trim().toLowerCase() + "%";
            params.add(likeParam);
            params.add(likeParam);
            params.add(likeParam);
            params.add(likeParam);
        }

        if (ratingFilter != null && ratingFilter >= 1 && ratingFilter <= 5) {
            sql.append("AND f.rating = ? ");
            params.add(ratingFilter);
        }

        sql.append("ORDER BY f.created_at DESC");

        List<Feedback> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else if (p instanceof Integer val) {
                    ps.setInt(i + 1, val);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Feedback fb = mapResultSetToFeedback(rs);
                    fb.setTicketNumber(rs.getString("ticket_number"));
                    fb.setTicketSubject(rs.getString("ticket_subject"));
                    fb.setStudentName(rs.getString("student_name"));
                    fb.setStudentEmail(rs.getString("student_email"));
                    list.add(fb);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query feedback with details.", e);
        }
    }

    private Feedback mapResultSetToFeedback(ResultSet rs) throws SQLException {
        Timestamp createdTimestamp = rs.getTimestamp("created_at");

        return new Feedback(
                rs.getLong("id"),
                rs.getLong("ticket_id"),
                rs.getLong("student_id"),
                rs.getInt("rating"),
                rs.getString("comments"),
                createdTimestamp != null ? createdTimestamp.toLocalDateTime() : null
        );
    }
}
