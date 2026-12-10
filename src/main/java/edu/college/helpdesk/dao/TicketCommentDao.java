package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.TicketComment;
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

/**
 * Data Access Object for TicketComment entries.
 */
public class TicketCommentDao {

    private static final String SQL_INSERT =
            "INSERT INTO ticket_comments (ticket_id, user_id, comment_text) VALUES (?, ?, ?)";

    private static final String SQL_FIND_BY_TICKET_ID =
            "SELECT c.id, c.ticket_id, c.user_id, c.comment_text, c.created_at, " +
            "       u.full_name AS user_name, u.role AS user_role " +
            "FROM ticket_comments c " +
            "JOIN users u ON c.user_id = u.id " +
            "WHERE c.ticket_id = ? " +
            "ORDER BY c.created_at ASC";

    /**
     * Appends a new comment to a ticket.
     *
     * @param comment comment entity to persist
     * @return persisted TicketComment with generated ID populated
     */
    public TicketComment create(TicketComment comment) {
        if (comment == null) {
            throw new IllegalArgumentException("TicketComment entity cannot be null.");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, comment.getTicketId());
            ps.setLong(2, comment.getUserId());
            ps.setString(3, comment.getCommentText().trim());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Adding comment failed, no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    comment.setId(generatedKeys.getLong(1));
                } else {
                    throw new DatabaseException("Adding comment failed, no ID obtained.");
                }
            }

            comment.setCreatedAt(LocalDateTime.now());
            return comment;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to add comment to ticket ID: " + comment.getTicketId(), e);
        }
    }

    /**
     * Retrieves all comments for a ticket in chronological order.
     *
     * @param ticketId primary key ID of the ticket
     * @return List of TicketComment objects
     */
    public List<TicketComment> findByTicketId(Long ticketId) {
        if (ticketId == null) {
            return List.of();
        }

        List<TicketComment> comments = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_ID)) {

            ps.setLong(1, ticketId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comments.add(mapResultSetToComment(rs));
                }
            }
            return comments;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve comments for ticket ID: " + ticketId, e);
        }
    }

    private TicketComment mapResultSetToComment(ResultSet rs) throws SQLException {
        Timestamp createdTimestamp = rs.getTimestamp("created_at");

        TicketComment comment = new TicketComment(
                rs.getLong("id"),
                rs.getLong("ticket_id"),
                rs.getLong("user_id"),
                rs.getString("comment_text"),
                createdTimestamp != null ? createdTimestamp.toLocalDateTime() : null
        );

        comment.setUserName(rs.getString("user_name"));
        comment.setUserRole(Role.fromString(rs.getString("user_role")));
        return comment;
    }
}
