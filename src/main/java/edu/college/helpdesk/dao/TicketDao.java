package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.ReportData;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketHistory;
import edu.college.helpdesk.model.TicketStatistics;
import edu.college.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for Ticket operations.
 */
public class TicketDao {

    private final TicketHistoryDao ticketHistoryDao;

    public TicketDao() {
        this.ticketHistoryDao = new TicketHistoryDao();
    }

    public TicketDao(TicketHistoryDao ticketHistoryDao) {
        this.ticketHistoryDao = ticketHistoryDao;
    }

    private static final String SQL_SELECT_JOINED =
            "SELECT t.id, t.ticket_number, t.student_id, t.category_id, t.subject, t.description, " +
            "       t.priority, t.status, t.assigned_staff_id, t.created_at, t.updated_at, t.resolved_at, " +
            "       u.full_name AS student_name, u.email AS student_email, c.name AS category_name, s.full_name AS assigned_staff_name " +
            "FROM tickets t " +
            "JOIN users u ON t.student_id = u.id " +
            "JOIN categories c ON t.category_id = c.id " +
            "LEFT JOIN users s ON t.assigned_staff_id = s.id ";

    private static final String SQL_INSERT =
            "INSERT INTO tickets (ticket_number, student_id, category_id, subject, description, priority, status, assigned_staff_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_STUDENT_ID =
            SQL_SELECT_JOINED + "WHERE t.student_id = ? ORDER BY t.created_at DESC";

    private static final String SQL_FIND_RECENT_BY_STUDENT_ID =
            SQL_SELECT_JOINED + "WHERE t.student_id = ? ORDER BY t.created_at DESC LIMIT ?";

    private static final String SQL_COUNT_STATISTICS_BY_STUDENT_ID =
            "SELECT COUNT(*) AS total_count, " +
            "       COUNT(CASE WHEN status = 'OPEN' THEN 1 END) AS open_count, " +
            "       COUNT(CASE WHEN status = 'IN_PROGRESS' THEN 1 END) AS in_progress_count, " +
            "       COUNT(CASE WHEN status = 'RESOLVED' THEN 1 END) AS resolved_count, " +
            "       COUNT(CASE WHEN status = 'CLOSED' THEN 1 END) AS closed_count " +
            "FROM tickets " +
            "WHERE student_id = ?";

    private static final String SQL_COUNT_GLOBAL_STATISTICS =
            "SELECT COUNT(*) AS total_count, " +
            "       COUNT(CASE WHEN status = 'OPEN' THEN 1 END) AS open_count, " +
            "       COUNT(CASE WHEN status = 'IN_PROGRESS' THEN 1 END) AS in_progress_count, " +
            "       COUNT(CASE WHEN status = 'RESOLVED' THEN 1 END) AS resolved_count, " +
            "       COUNT(CASE WHEN status = 'CLOSED' THEN 1 END) AS closed_count " +
            "FROM tickets";

    private static final String SQL_FIND_RECENT_GLOBAL =
            SQL_SELECT_JOINED + "ORDER BY t.created_at DESC LIMIT ?";

    private static final String SQL_FIND_BY_TICKET_NUMBER =
            SQL_SELECT_JOINED + "WHERE t.ticket_number = ?";

    private static final String SQL_FIND_BY_TICKET_NUMBER_AND_STUDENT_ID =
            SQL_SELECT_JOINED + "WHERE t.ticket_number = ? AND t.student_id = ?";

    private static final String SQL_FIND_BY_ID =
            SQL_SELECT_JOINED + "WHERE t.id = ?";

    private static final String SQL_FIND_BY_ID_AND_STUDENT_ID =
            SQL_SELECT_JOINED + "WHERE t.id = ? AND t.student_id = ?";

    private static final String SQL_UPDATE_STATUS =
            "UPDATE tickets SET status = ?, resolved_at = ? WHERE id = ?";

    /**
     * Persists a new ticket and creates an initial audit log record inside an ACID transaction.
     *
     * @param ticket ticket entity to create
     * @return persisted Ticket with generated ID populated
     */
    public Ticket create(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("Ticket entity cannot be null.");
        }

        boolean autoGenerate = (ticket.getTicketNumber() == null || ticket.getTicketNumber().isBlank());
        int maxAttempts = 5;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Connection conn = null;
            try {
                conn = DatabaseConnection.getConnection();
                conn.setAutoCommit(false); // Begin transaction

                // Generate collision-safe ticket number on server/database side if needed
                if (autoGenerate) {
                    ticket.setTicketNumber(generateNextTicketNumber(conn, attempt));
                }

                try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, ticket.getTicketNumber().trim());
                    ps.setLong(2, ticket.getStudentId());
                    ps.setInt(3, ticket.getCategoryId());
                    ps.setString(4, ticket.getSubject().trim());
                    ps.setString(5, ticket.getDescription().trim());
                    ps.setString(6, ticket.getPriority().name());
                    ps.setString(7, ticket.getStatus().name());

                    if (ticket.getAssignedStaffId() != null) {
                        ps.setLong(8, ticket.getAssignedStaffId());
                    } else {
                        ps.setNull(8, java.sql.Types.BIGINT);
                    }

                    int affectedRows = ps.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating ticket failed, no rows affected.");
                    }

                    try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            ticket.setId(generatedKeys.getLong(1));
                        } else {
                            throw new SQLException("Creating ticket failed, no ID obtained.");
                        }
                    }

                    // Record initial status entry in ticket_history within the same transaction
                    TicketHistory initialHistory = new TicketHistory(
                            ticket.getId(),
                            ticket.getStudentId(),
                            null,
                            ticket.getStatus(),
                            "Ticket created and opened by student."
                    );
                    ticketHistoryDao.create(conn, initialHistory);

                    conn.commit(); // Commit transaction
                    ticket.setCreatedAt(LocalDateTime.now());
                    ticket.setUpdatedAt(LocalDateTime.now());
                    return ticket;
                } catch (SQLException e) {
                    conn.rollback(); // Roll back on error
                    // If duplicate ticket_number was detected and we are auto-generating, retry with higher sequence
                    if (e.getErrorCode() == 1062 && autoGenerate && attempt < maxAttempts) {
                        continue;
                    }
                    if (e.getErrorCode() == 1062) {
                        throw new DatabaseException("Ticket number collision detected. Please try submitting again.", e);
                    }
                    throw new DatabaseException("Failed to create ticket: " + e.getMessage(), e);
                }
            } catch (SQLException e) {
                throw new DatabaseException("Database transaction failed during ticket creation.", e);
            } finally {
                if (conn != null) {
                    try {
                        conn.setAutoCommit(true);
                        conn.close();
                    } catch (SQLException ignored) {
                    }
                }
            }
        }
        throw new DatabaseException("Failed to generate a unique ticket number after " + maxAttempts + " attempts.");
    }

    /**
     * Generates a collision-safe ticket number using the database sequence for the current date.
     * Format: HD-YYYYMMDD-XXXX (e.g. HD-20261028-0001)
     *
     * @param conn active database connection
     * @param attemptOffset sequence offset to bypass collisions during concurrent submissions
     * @return unique ticket number string matching VARCHAR(30) schema
     * @throws SQLException if a query error occurs
     */
    public String generateNextTicketNumber(Connection conn, int attemptOffset) throws SQLException {
        String dateStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "HD-" + dateStr + "-";
        String sql = "SELECT COUNT(*) FROM tickets WHERE ticket_number LIKE ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int count = 0;
                if (rs.next()) {
                    count = rs.getInt(1);
                }
                int sequence = count + attemptOffset;
                return String.format("%s%04d", prefix, sequence);
            }
        }
    }

    /**
     * Lists all tickets submitted by a specific student, enforcing data isolation.
     *
     * @param studentId ID of the authenticated student
     * @return List of tickets submitted by the student, ordered newest first
     */
    public List<Ticket> findByStudentId(Long studentId) {
        if (studentId == null) {
            return List.of();
        }

        List<Ticket> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_STUDENT_ID)) {

            ps.setLong(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToTicket(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch tickets for student ID: " + studentId, e);
        }
    }

    /**
     * Finds a ticket by its unique public ticket number (e.g. HD-20261028-0001).
     *
     * @param ticketNumber unique ticket number
     * @return Optional containing Ticket if found, or empty Optional
     */
    public Optional<Ticket> findByTicketNumber(String ticketNumber) {
        if (ticketNumber == null || ticketNumber.isBlank()) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_NUMBER)) {

            ps.setString(1, ticketNumber.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToTicket(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query ticket by ticket number.", e);
        }
    }

    /**
     * Finds a ticket by primary key ID.
     *
     * @param id ticket ID
     * @return Optional containing Ticket if found, or empty Optional
     */
    public Optional<Ticket> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToTicket(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query ticket by ID.", e);
        }
    }

    /**
     * Finds a ticket by ID and verifies that it belongs to the given student.
     * Enforces strict data ownership isolation at the DAO level.
     *
     * @param id ticket ID
     * @param studentId authenticated student ID
     * @return Optional containing Ticket if found and owned by student, or empty Optional
     */
    public Optional<Ticket> findByIdAndStudentId(Long id, Long studentId) {
        if (id == null || studentId == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID_AND_STUDENT_ID)) {

            ps.setLong(1, id);
            ps.setLong(2, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToTicket(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query ticket by ID and student ID.", e);
        }
    }

    /**
     * Finds a ticket by ticket number and verifies that it belongs to the given student.
     * Enforces strict data ownership isolation at the DAO level.
     *
     * @param ticketNumber unique ticket number
     * @param studentId authenticated student ID
     * @return Optional containing Ticket if found and owned by student, or empty Optional
     */
    public Optional<Ticket> findByTicketNumberAndStudentId(String ticketNumber, Long studentId) {
        if (ticketNumber == null || ticketNumber.isBlank() || studentId == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TICKET_NUMBER_AND_STUDENT_ID)) {

            ps.setString(1, ticketNumber.trim());
            ps.setLong(2, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToTicket(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query ticket by ticket number and student ID.", e);
        }
    }

    /**
     * Retrieves a paginated and filtered list of tickets submitted by the authenticated student.
     * Enforces student ownership in the SQL query.
     *
     * @param studentId ID of the authenticated student
     * @param search optional keyword to match against ticket number or subject (null/blank to ignore)
     * @param status optional status filter (null to ignore)
     * @param categoryId optional category filter (null or <= 0 to ignore)
     * @param priority optional priority filter (null to ignore)
     * @param offset pagination offset (0-based)
     * @param limit maximum tickets to return (must be > 0)
     * @return List of matching tickets ordered newest first
     */
    public List<Ticket> findFilteredByStudent(Long studentId, String search, Status status,
                                             Integer categoryId, Priority priority, int offset, int limit) {
        if (studentId == null) {
            return List.of();
        }

        StringBuilder sql = new StringBuilder(SQL_SELECT_JOINED);
        sql.append("WHERE t.student_id = ? ");

        List<Object> params = new ArrayList<>();
        params.add(studentId);

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(t.ticket_number) LIKE ? OR LOWER(t.subject) LIKE ?) ");
            String searchPattern = "%" + search.trim().toLowerCase() + "%";
            params.add(searchPattern);
            params.add(searchPattern);
        }

        if (status != null) {
            sql.append("AND t.status = ? ");
            params.add(status.name());
        }

        if (categoryId != null && categoryId > 0) {
            sql.append("AND t.category_id = ? ");
            params.add(categoryId);
        }

        if (priority != null) {
            sql.append("AND t.priority = ? ");
            params.add(priority.name());
        }

        sql.append("ORDER BY t.created_at DESC LIMIT ? OFFSET ?");
        params.add(Math.max(1, limit));
        params.add(Math.max(0, offset));

        List<Ticket> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long l) {
                    ps.setLong(i + 1, l);
                } else if (p instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else {
                    ps.setObject(i + 1, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToTicket(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch filtered tickets for student ID: " + studentId, e);
        }
    }

    /**
     * Counts the total number of tickets matching the student filter criteria.
     * Used for calculating pagination total pages and displaying record counts.
     *
     * @param studentId ID of the authenticated student
     * @param search optional keyword to match against ticket number or subject
     * @param status optional status filter
     * @param categoryId optional category filter
     * @param priority optional priority filter
     * @return total matching ticket count
     */
    public int countFilteredByStudent(Long studentId, String search, Status status,
                                      Integer categoryId, Priority priority) {
        if (studentId == null) {
            return 0;
        }

        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM tickets t WHERE t.student_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(studentId);

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(t.ticket_number) LIKE ? OR LOWER(t.subject) LIKE ?) ");
            String searchPattern = "%" + search.trim().toLowerCase() + "%";
            params.add(searchPattern);
            params.add(searchPattern);
        }

        if (status != null) {
            sql.append("AND t.status = ? ");
            params.add(status.name());
        }

        if (categoryId != null && categoryId > 0) {
            sql.append("AND t.category_id = ? ");
            params.add(categoryId);
        }

        if (priority != null) {
            sql.append("AND t.priority = ? ");
            params.add(priority.name());
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long l) {
                    ps.setLong(i + 1, l);
                } else if (p instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else {
                    ps.setObject(i + 1, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count filtered tickets for student ID: " + studentId, e);
        }
    }

    /**
     * Retrieves a paginated and filtered list of all system tickets for the Admin Management Console.
     * Supports search across ticket number, subject, student email, and student full name.
     *
     * @param search keyword to match ticket number, subject, or student email/name
     * @param status status filter (null for all)
     * @param categoryId category filter (null or <= 0 for all)
     * @param priority priority filter (null for all)
     * @param assignedStaffId assigned staff ID (null for all, or ignored if unassignedOnly is true)
     * @param unassignedOnly if true, filters strictly for tickets with assigned_staff_id IS NULL
     * @param offset pagination offset
     * @param limit maximum tickets to return
     * @return List of matching tickets ordered newest first
     */
    public List<Ticket> findFilteredAdmin(String search, Status status, Integer categoryId,
                                          Priority priority, Long assignedStaffId,
                                          Boolean unassignedOnly, int offset, int limit) {
        StringBuilder sql = new StringBuilder(SQL_SELECT_JOINED);
        sql.append("WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(t.ticket_number) LIKE ? OR LOWER(t.subject) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(u.full_name) LIKE ?) ");
            String searchPattern = "%" + search.trim().toLowerCase() + "%";
            params.add(searchPattern);
            params.add(searchPattern);
            params.add(searchPattern);
            params.add(searchPattern);
        }

        if (status != null) {
            sql.append("AND t.status = ? ");
            params.add(status.name());
        }

        if (categoryId != null && categoryId > 0) {
            sql.append("AND t.category_id = ? ");
            params.add(categoryId);
        }

        if (priority != null) {
            sql.append("AND t.priority = ? ");
            params.add(priority.name());
        }

        if (Boolean.TRUE.equals(unassignedOnly)) {
            sql.append("AND t.assigned_staff_id IS NULL ");
        } else if (assignedStaffId != null && assignedStaffId > 0) {
            sql.append("AND t.assigned_staff_id = ? ");
            params.add(assignedStaffId);
        }

        sql.append("ORDER BY t.created_at DESC LIMIT ? OFFSET ?");
        params.add(Math.max(1, limit));
        params.add(Math.max(0, offset));

        List<Ticket> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long l) {
                    ps.setLong(i + 1, l);
                } else if (p instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else {
                    ps.setObject(i + 1, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToTicket(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch admin filtered tickets.", e);
        }
    }

    /**
     * Counts the total number of system tickets matching the administrative filter criteria.
     *
     * @param search keyword to match ticket number, subject, or student email/name
     * @param status status filter
     * @param categoryId category filter
     * @param priority priority filter
     * @param assignedStaffId assigned staff ID
     * @param unassignedOnly if true, filters strictly for unassigned tickets
     * @return total matching ticket count
     */
    public int countFilteredAdmin(String search, Status status, Integer categoryId,
                                  Priority priority, Long assignedStaffId, Boolean unassignedOnly) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM tickets t JOIN users u ON t.student_id = u.id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(t.ticket_number) LIKE ? OR LOWER(t.subject) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(u.full_name) LIKE ?) ");
            String searchPattern = "%" + search.trim().toLowerCase() + "%";
            params.add(searchPattern);
            params.add(searchPattern);
            params.add(searchPattern);
            params.add(searchPattern);
        }

        if (status != null) {
            sql.append("AND t.status = ? ");
            params.add(status.name());
        }

        if (categoryId != null && categoryId > 0) {
            sql.append("AND t.category_id = ? ");
            params.add(categoryId);
        }

        if (priority != null) {
            sql.append("AND t.priority = ? ");
            params.add(priority.name());
        }

        if (Boolean.TRUE.equals(unassignedOnly)) {
            sql.append("AND t.assigned_staff_id IS NULL ");
        } else if (assignedStaffId != null && assignedStaffId > 0) {
            sql.append("AND t.assigned_staff_id = ? ");
            params.add(assignedStaffId);
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long l) {
                    ps.setLong(i + 1, l);
                } else if (p instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else {
                    ps.setObject(i + 1, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count admin filtered tickets.", e);
        }
    }

    /**
     * Atomically updates a ticket's priority, status, and assigned staff member,
     * and persists an audit entry in ticket_history inside an ACID transaction.
     *
     * @param ticketId primary key ID of the ticket
     * @param newPriority updated priority
     * @param newStatus updated status
     * @param newStaffId assigned support staff ID (null to unassign)
     * @param changedBy administrator user ID performing the update
     * @param auditNote administrative note explaining the modification
     */
    public void updateTicketByAdmin(Long ticketId, Priority newPriority, Status newStatus,
                                    Long newStaffId, Long changedBy, String auditNote) {
        if (ticketId == null || newPriority == null || newStatus == null || changedBy == null) {
            throw new IllegalArgumentException("Ticket ID, priority, status, and changedBy are mandatory.");
        }

        Optional<Ticket> currentTicketOpt = findById(ticketId);
        if (currentTicketOpt.isEmpty()) {
            throw new DatabaseException("Ticket not found for ID: " + ticketId);
        }

        Ticket current = currentTicketOpt.get();
        Status oldStatus = current.getStatus();
        Priority oldPriority = current.getPriority();
        Long oldStaffId = current.getAssignedStaffId();

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Begin ACID transaction

            String sqlUpdate = "UPDATE tickets SET priority = ?, status = ?, assigned_staff_id = ?, " +
                               "resolved_at = ? WHERE id = ?";

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setString(1, newPriority.name());
                ps.setString(2, newStatus.name());

                if (newStaffId != null && newStaffId > 0) {
                    ps.setLong(3, newStaffId);
                } else {
                    ps.setNull(3, java.sql.Types.BIGINT);
                }

                if (newStatus == Status.RESOLVED || newStatus == Status.CLOSED) {
                    if (current.getResolvedAt() != null) {
                        ps.setTimestamp(4, Timestamp.valueOf(current.getResolvedAt()));
                    } else {
                        ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                    }
                } else {
                    ps.setNull(4, java.sql.Types.TIMESTAMP);
                }

                ps.setLong(5, ticketId);

                int rows = ps.executeUpdate();
                if (rows == 0) {
                    throw new SQLException("Updating ticket failed, no rows affected.");
                }

                // Compile audit description
                StringBuilder noteBuilder = new StringBuilder();
                if (auditNote != null && !auditNote.trim().isEmpty()) {
                    noteBuilder.append(auditNote.trim());
                } else {
                    noteBuilder.append("Admin update:");
                    if (oldStatus != newStatus) {
                        noteBuilder.append(" Status: ").append(oldStatus).append(" -> ").append(newStatus).append(".");
                    }
                    if (oldPriority != newPriority) {
                        noteBuilder.append(" Priority: ").append(oldPriority).append(" -> ").append(newPriority).append(".");
                    }
                    if (!Objects.equals(oldStaffId, newStaffId)) {
                        noteBuilder.append(newStaffId != null && newStaffId > 0 ? " Staff assigned." : " Staff unassigned.");
                    }
                }

                String finalNote = noteBuilder.toString();
                if (finalNote.length() > 250) {
                    finalNote = finalNote.substring(0, 247) + "...";
                }

                TicketHistory history = new TicketHistory(
                        ticketId,
                        changedBy,
                        oldStatus,
                        newStatus,
                        finalNote
                );
                ticketHistoryDao.create(conn, history);

                conn.commit(); // Commit transaction atomically
            } catch (SQLException e) {
                conn.rollback();
                throw new DatabaseException("Failed to update ticket: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Database transaction failed during ticket update.", e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Updates ticket status and logs the transition in ticket_history inside an ACID transaction.
     *
     * @param ticketId ticket ID
     * @param newStatus new status
     * @param changedBy user ID making the change
     * @param note administrative note
     */
    public void updateStatus(Long ticketId, Status newStatus, Long changedBy, String note) {
        if (ticketId == null || newStatus == null || changedBy == null) {
            throw new IllegalArgumentException("Ticket ID, status, and changedBy are mandatory.");
        }

        Optional<Ticket> currentTicketOpt = findById(ticketId);
        if (currentTicketOpt.isEmpty()) {
            throw new DatabaseException("Ticket not found for ID: " + ticketId);
        }
        Ticket currentTicket = currentTicketOpt.get();
        Status oldStatus = currentTicket.getStatus();

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
                ps.setString(1, newStatus.name());

                if (newStatus == Status.RESOLVED || newStatus == Status.CLOSED) {
                    ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                } else {
                    ps.setNull(2, java.sql.Types.TIMESTAMP);
                }

                ps.setLong(3, ticketId);
                ps.executeUpdate();

                // Record status change in ticket_history within transaction
                TicketHistory history = new TicketHistory(ticketId, changedBy, oldStatus, newStatus, note);
                ticketHistoryDao.create(conn, history);

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw new DatabaseException("Failed to update ticket status.", e);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Database transaction failed during status update.", e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Retrieves recent tickets submitted by a student up to a specified limit.
     *
     * @param studentId ID of the authenticated student
     * @param limit maximum number of recent tickets to fetch
     * @return List of recent tickets, newest first
     */
    public List<Ticket> findRecentByStudentId(Long studentId, int limit) {
        if (studentId == null || limit <= 0) {
            return List.of();
        }

        List<Ticket> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_RECENT_BY_STUDENT_ID)) {

            ps.setLong(1, studentId);
            ps.setInt(2, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToTicket(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch recent tickets for student ID: " + studentId, e);
        }
    }

    /**
     * Calculates aggregated ticket counts (total, open, in progress, resolved, closed) for a student
     * in a single efficient query.
     *
     * @param studentId ID of the authenticated student
     * @return TicketStatistics containing counts for all statuses
     */
    public TicketStatistics getStatisticsByStudentId(Long studentId) {
        if (studentId == null) {
            return TicketStatistics.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_STATISTICS_BY_STUDENT_ID)) {

            ps.setLong(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TicketStatistics(
                            rs.getInt("total_count"),
                            rs.getInt("open_count"),
                            rs.getInt("in_progress_count"),
                            rs.getInt("resolved_count"),
                            rs.getInt("closed_count")
                    );
                }
            }
            return TicketStatistics.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve ticket statistics for student ID: " + studentId, e);
        }
    }

    private Ticket mapResultSetToTicket(ResultSet rs) throws SQLException {
        long staffId = rs.getLong("assigned_staff_id");
        Long assignedStaffId = rs.wasNull() ? null : staffId;

        Timestamp createdTimestamp = rs.getTimestamp("created_at");
        Timestamp updatedTimestamp = rs.getTimestamp("updated_at");
        Timestamp resolvedTimestamp = rs.getTimestamp("resolved_at");

        Ticket ticket = new Ticket(
                rs.getLong("id"),
                rs.getString("ticket_number"),
                rs.getLong("student_id"),
                rs.getInt("category_id"),
                rs.getString("subject"),
                rs.getString("description"),
                Priority.fromString(rs.getString("priority")),
                Status.fromString(rs.getString("status")),
                assignedStaffId,
                createdTimestamp != null ? createdTimestamp.toLocalDateTime() : null,
                updatedTimestamp != null ? updatedTimestamp.toLocalDateTime() : null,
                resolvedTimestamp != null ? resolvedTimestamp.toLocalDateTime() : null
        );

        ticket.setStudentName(rs.getString("student_name"));
        try {
            ticket.setStudentEmail(rs.getString("student_email"));
        } catch (SQLException ignored) {
        }
        ticket.setCategoryName(rs.getString("category_name"));
        ticket.setAssignedStaffName(rs.getString("assigned_staff_name"));
        return ticket;
    }

    /**
     * Calculates aggregated ticket counts across all users globally for Admin Dashboard.
     *
     * @return TicketStatistics containing counts for all statuses
     */
    public TicketStatistics getGlobalStatistics() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_GLOBAL_STATISTICS);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return new TicketStatistics(
                        rs.getInt("total_count"),
                        rs.getInt("open_count"),
                        rs.getInt("in_progress_count"),
                        rs.getInt("resolved_count"),
                        rs.getInt("closed_count")
                );
            }
            return TicketStatistics.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve global ticket statistics.", e);
        }
    }

    /**
     * Retrieves recent tickets submitted across the entire system up to a specified limit.
     *
     * @param limit maximum number of recent tickets to fetch
     * @return List of recent tickets, newest first
     */
    public List<Ticket> findRecentGlobal(int limit) {
        if (limit <= 0) {
            return List.of();
        }

        List<Ticket> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_RECENT_GLOBAL)) {

            ps.setInt(1, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToTicket(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch recent tickets globally.", e);
        }
    }

    /**
     * Aggregates real-time reporting metrics over a selectable date window.
     * Computes status counts, category distribution, priority breakdown, detailed ticket records,
     * and statistically calculates the average resolution time in seconds for resolved/closed tickets.
     *
     * @param startDateTime optional inclusive lower creation timestamp bound
     * @param endDateTime optional inclusive upper creation timestamp bound
     * @return populated ReportData model
     */
    public ReportData generateReportData(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        ReportData data = new ReportData();
        data.setStartDate(startDateTime);
        data.setEndDate(endDateTime);

        Timestamp startTs = startDateTime != null ? Timestamp.valueOf(startDateTime) : null;
        Timestamp endTs = endDateTime != null ? Timestamp.valueOf(endDateTime) : null;

        // 1. Status Volumes and Average Resolution Seconds
        String sqlStats = "SELECT COUNT(*) AS total_cnt, " +
                "       COUNT(CASE WHEN status = 'OPEN' THEN 1 END) AS open_cnt, " +
                "       COUNT(CASE WHEN status = 'IN_PROGRESS' THEN 1 END) AS in_progress_cnt, " +
                "       COUNT(CASE WHEN status = 'RESOLVED' THEN 1 END) AS resolved_cnt, " +
                "       COUNT(CASE WHEN status = 'CLOSED' THEN 1 END) AS closed_cnt, " +
                "       AVG(CASE WHEN status IN ('RESOLVED', 'CLOSED') AND resolved_at IS NOT NULL " +
                "                THEN TIMESTAMPDIFF(SECOND, created_at, resolved_at) END) AS avg_res_sec " +
                "FROM tickets " +
                "WHERE (? IS NULL OR created_at >= ?) " +
                "  AND (? IS NULL OR created_at <= ?)";

        // 2. Category Distribution
        String sqlCategories = "SELECT c.name, COUNT(t.id) AS cnt " +
                "FROM categories c " +
                "LEFT JOIN tickets t ON c.id = t.category_id " +
                "    AND (? IS NULL OR t.created_at >= ?) " +
                "    AND (? IS NULL OR t.created_at <= ?) " +
                "GROUP BY c.id, c.name " +
                "ORDER BY cnt DESC, c.name ASC";

        // 3. Priority Distribution
        String sqlPriority = "SELECT priority, COUNT(*) AS cnt " +
                "FROM tickets " +
                "WHERE (? IS NULL OR created_at >= ?) " +
                "  AND (? IS NULL OR created_at <= ?) " +
                "GROUP BY priority";

        // 4. Detailed Ticket Log
        String sqlTickets = SQL_SELECT_JOINED +
                "WHERE (? IS NULL OR t.created_at >= ?) " +
                "  AND (? IS NULL OR t.created_at <= ?) " +
                "ORDER BY t.created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Volumes & Resolution Duration
            try (PreparedStatement ps = conn.prepareStatement(sqlStats)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, startTs);
                ps.setTimestamp(3, endTs);
                ps.setTimestamp(4, endTs);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        data.setTotalCount(rs.getInt("total_cnt"));
                        data.setOpenCount(rs.getInt("open_cnt"));
                        data.setInProgressCount(rs.getInt("in_progress_cnt"));
                        data.setResolvedCount(rs.getInt("resolved_cnt"));
                        data.setClosedCount(rs.getInt("closed_cnt"));
                        double avgSec = rs.getDouble("avg_res_sec");
                        if (!rs.wasNull()) {
                            data.setAvgResolutionSeconds(avgSec);
                        }
                    }
                }
            }

            // Categories
            try (PreparedStatement ps = conn.prepareStatement(sqlCategories)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, startTs);
                ps.setTimestamp(3, endTs);
                ps.setTimestamp(4, endTs);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        data.getCategoryDistribution().put(rs.getString("name"), rs.getInt("cnt"));
                    }
                }
            }

            // Priorities
            for (Priority p : Priority.values()) {
                data.getPriorityDistribution().put(p, 0);
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlPriority)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, startTs);
                ps.setTimestamp(3, endTs);
                ps.setTimestamp(4, endTs);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Priority p = Priority.fromString(rs.getString("priority"));
                        data.getPriorityDistribution().put(p, rs.getInt("cnt"));
                    }
                }
            }

            // Detailed Tickets
            try (PreparedStatement ps = conn.prepareStatement(sqlTickets)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, startTs);
                ps.setTimestamp(3, endTs);
                ps.setTimestamp(4, endTs);

                try (ResultSet rs = ps.executeQuery()) {
                    List<Ticket> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(mapResultSetToTicket(rs));
                    }
                    data.setDetailedTickets(list);
                }
            }

            return data;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to generate report metrics from database.", e);
        }
    }
}
