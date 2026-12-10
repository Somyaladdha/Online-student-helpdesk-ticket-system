package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.TicketHistory;
import edu.college.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for TicketHistory audit log records.
 */
public class TicketHistoryDao {

    private static final String SQL_INSERT =
            "INSERT INTO ticket_history (ticket_id, changed_by, old_status, new_status, note) VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_TICKET_ID =
            "SELECT h.id, h.ticket_id, h.changed_by, h.old_status, h.new_status, h.note, h.changed_at, " +
            "       u.full_name AS changed_by_name " +
            "FROM ticket_history h " +
            "JOIN users u ON h.changed_by = u.id " +
            "WHERE h.ticket_id = ? " +
            "ORDER BY h.changed_at ASC";

    /**
     * Persists an audit log entry using a standalone connection.
     *
     * @param history history entry to persist
     * @return persisted TicketHistory with generated ID populated
     */
    public TicketHistory create(TicketHistory history) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return create(conn, history);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to persist ticket history.", e);
        }
    }

    /**
     * Persists an audit log entry participating in an external database transaction.
     *
     * @param conn active transactional Connection
     * @param history history entry to persist
     * @return persisted TicketHistory with generated ID populated
     * @throws SQLException if a database error occurs during the transaction
     */
    public TicketHistory create(Connection conn, TicketHistory history) throws SQLException {
        if (history == null) {
            throw new IllegalArgumentException("TicketHistory entity cannot be null.");
        }

        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, history.getTicketId());
            ps.setLong(2, history.getChangedBy());

            if (history.getOldStatus() != null) {
                ps.setString(3, history.getOldStatus().name());
            } else {
                ps.setNull(3, java.sql.Types.VARCHAR);
            }

            ps.setString(4, history.getNewStatus().name());

            if (history.getNote() != null) {
                ps.setString(5, history.getNote());
            } else {
                ps.setNull(5, java.sql.Types.VARCHAR);
            }

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating ticket history failed, no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    history.setId(generatedKeys.getLong(1));
                } else {
                    throw new SQLException("Creating ticket history failed, no ID obtained.");
                }
            }

            history.setChangedAt(java.time.LocalDateTime.now());
            return history;
        }
    }

    /**
     * Retrieves the audit trail for a ticket ordered chronologically.
     *
     * @param ticketId primary key ID of the ticket
     * @return List of TicketHistory records
     */
    public List<TicketHistory> findByTicketId(Long ticketId) {
        if (ticketId == null) {
            return List.of();
        }

        List<TicketHistory> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_ID)) {

            ps.setLong(1, ticketId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToHistory(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve ticket history for ticket ID: " + ticketId, e);
        }
    }

    private TicketHistory mapResultSetToHistory(ResultSet rs) throws SQLException {
        String oldStatusStr = rs.getString("old_status");
        Timestamp changedTimestamp = rs.getTimestamp("changed_at");

        TicketHistory history = new TicketHistory(
                rs.getLong("id"),
                rs.getLong("ticket_id"),
                rs.getLong("changed_by"),
                oldStatusStr != null ? Status.fromString(oldStatusStr) : null,
                Status.fromString(rs.getString("new_status")),
                rs.getString("note"),
                changedTimestamp != null ? changedTimestamp.toLocalDateTime() : null
        );

        history.setChangedByName(rs.getString("changed_by_name"));
        return history;
    }
}
