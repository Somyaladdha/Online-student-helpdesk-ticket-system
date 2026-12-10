package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for User entities.
 */
public class UserDao {

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT id, full_name, email, password_hash, role, created_at, is_active FROM users WHERE email = ?";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, full_name, email, password_hash, role, created_at, is_active FROM users WHERE id = ?";

    private static final String SQL_INSERT =
            "INSERT INTO users (full_name, email, password_hash, role, is_active) VALUES (?, ?, ?, ?, ?)";

    /**
     * Finds a user by unique email address.
     *
     * @param email user email to search
     * @return Optional containing the User if found, or empty Optional
     */
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_EMAIL)) {

            ps.setString(1, email.trim().toLowerCase());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToUser(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query user by email.", e);
        }
    }

    /**
     * Finds a user by primary key ID.
     *
     * @param id user primary key
     * @return Optional containing the User if found, or empty Optional
     */
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToUser(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query user by ID.", e);
        }
    }

    /**
     * Counts active users by role.
     *
     * @param role role to count
     * @return count of matching active users
     */
    public int countByRole(Role role) {
        if (role == null) {
            return 0;
        }

        String sql = "SELECT COUNT(*) FROM users WHERE role = ? AND is_active = TRUE";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, role.name());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count users by role: " + role, e);
        }
    }

    /**
     * Checks if at least one active administrator account exists in the database.
     *
     * @return true if an admin exists
     */
    public boolean hasAdminUser() {
        return countByRole(Role.ADMIN) > 0;
    }

    /**
     * Retrieves all active users belonging to a specific role, sorted by full name.
     *
     * @param role role to filter by
     * @return List of active User entities
     */
    public List<User> findActiveByRole(Role role) {
        if (role == null) {
            return List.of();
        }

        String sql = "SELECT id, full_name, email, password_hash, role, created_at, is_active FROM users " +
                     "WHERE role = ? AND is_active = TRUE ORDER BY full_name ASC";
        List<User> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, role.name());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToUser(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch active users for role: " + role, e);
        }
    }

    /**
     * Persists a new user record into the database.
     *
     * @param user user entity to create
     * @return created User with generated primary key and timestamp populated
     */
    public User create(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User entity cannot be null.");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setBoolean(5, user.isActive());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Creating user failed, no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getLong(1));
                } else {
                    throw new DatabaseException("Creating user failed, no ID obtained.");
                }
            }

            // Populate fresh timestamp
            user.setCreatedAt(java.time.LocalDateTime.now());
            return user;
        } catch (SQLException e) {
            // Check for MySQL duplicate key error code (1062)
            if (e.getErrorCode() == 1062) {
                throw new DatabaseException("A user with this email address already exists.", e);
            }
            throw new DatabaseException("Failed to persist user record.", e);
        }
    }

    /**
     * Retrieves all support staff members regardless of active status.
     *
     * @return List of all SUPPORT_STAFF users
     */
    public List<User> findAllStaff() {
        return findStaffFiltered(null, null);
    }

    /**
     * Searches and filters support staff by keyword and optional active status.
     *
     * @param search keyword matching name or email
     * @param activeOnly optional boolean filter
     * @return List of matching SUPPORT_STAFF users
     */
    public List<User> findStaffFiltered(String search, Boolean activeOnly) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, full_name, email, password_hash, role, created_at, is_active FROM users " +
                "WHERE role = 'SUPPORT_STAFF' "
        );

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?) ");
            String param = "%" + search.trim().toLowerCase() + "%";
            params.add(param);
            params.add(param);
        }

        if (activeOnly != null) {
            sql.append("AND is_active = ? ");
            params.add(activeOnly);
        }

        sql.append("ORDER BY full_name ASC");

        List<User> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof String s) {
                    ps.setString(i + 1, s);
                } else if (p instanceof Boolean b) {
                    ps.setBoolean(i + 1, b);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToUser(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query support staff members.", e);
        }
    }

    /**
     * Updates permitted profile fields (full name and email) for a user.
     *
     * @param id user ID
     * @param fullName new full name
     * @param email new email address
     */
    public void updateProfile(Long id, String fullName, String email) {
        if (id == null || fullName == null || email == null) {
            throw new IllegalArgumentException("User ID, full name, and email cannot be null.");
        }

        String sql = "UPDATE users SET full_name = ?, email = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, fullName.trim());
            ps.setString(2, email.trim().toLowerCase());
            ps.setLong(3, id);

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("User ID #" + id + " not found.");
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DatabaseException("A user with this email address already exists.", e);
            }
            throw new DatabaseException("Failed to update profile for user #" + id, e);
        }
    }

    /**
     * Updates a user's password hash securely.
     *
     * @param id user ID
     * @param passwordHash new BCrypt password hash
     */
    public void updatePassword(Long id, String passwordHash) {
        if (id == null || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("User ID and password hash cannot be empty.");
        }

        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, passwordHash);
            ps.setLong(2, id);

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("User ID #" + id + " not found.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update password hash for user #" + id, e);
        }
    }

    /**
     * Updates the active status of a user.
     *
     * @param id user ID
     * @param active new active state
     */
    public void setActiveStatus(Long id, boolean active) {
        if (id == null) {
            throw new IllegalArgumentException("User ID cannot be null.");
        }

        String sql = "UPDATE users SET is_active = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setLong(2, id);

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("User ID #" + id + " not found.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update active status for user #" + id, e);
        }
    }

    /**
     * Counts the total number of active administrator accounts in the system.
     *
     * @return count of active ADMIN users
     */
    public int countActiveAdmins() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND is_active = TRUE";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count active administrator accounts.", e);
        }
    }

    /**
     * Checks if another user already has the specified email address.
     *
     * @param email email to check
     * @param excludeId user ID to exclude (e.g. self when editing)
     * @return true if duplicate exists
     */
    public boolean existsByEmail(String email, Long excludeId) {
        if (email == null || email.isBlank()) {
            return false;
        }

        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM users WHERE LOWER(email) = ?");
        if (excludeId != null) {
            sql.append(" AND id != ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setString(1, email.trim().toLowerCase());
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to verify user email uniqueness.", e);
        }
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        Timestamp createdTimestamp = rs.getTimestamp("created_at");

        return new User(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Role.fromString(rs.getString("role")),
                createdTimestamp != null ? createdTimestamp.toLocalDateTime() : null,
                rs.getBoolean("is_active")
        );
    }
}
