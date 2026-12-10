package edu.college.helpdesk.dao;

import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for ticket Categories.
 */
public class CategoryDao {

    private static final String SQL_FIND_ALL_ACTIVE =
            "SELECT id, name, description, is_active FROM categories WHERE is_active = TRUE ORDER BY name ASC";

    private static final String SQL_FIND_ALL =
            "SELECT id, name, description, is_active FROM categories ORDER BY name ASC";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, name, description, is_active FROM categories WHERE id = ?";

    private static final String SQL_INSERT =
            "INSERT INTO categories (name, description, is_active) VALUES (?, ?, ?)";

    /**
     * Retrieves all active categories for student ticket creation dropdowns.
     *
     * @return List of active Category objects
     */
    public List<Category> findAllActive() {
        List<Category> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL_ACTIVE);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapResultSetToCategory(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch active categories.", e);
        }
    }

    /**
     * Retrieves all categories including inactive ones.
     *
     * @return List of all Category objects
     */
    public List<Category> findAll() {
        List<Category> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapResultSetToCategory(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch all categories.", e);
        }
    }

    /**
     * Finds a category by its ID.
     *
     * @param id category ID
     * @return Optional containing Category if found, or empty Optional
     */
    public Optional<Category> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToCategory(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query category by ID.", e);
        }
    }

    /**
     * Persists a new category record.
     *
     * @param category category entity to save
     * @return created Category with generated ID populated
     */
    public Category create(Category category) {
        if (category == null) {
            throw new IllegalArgumentException("Category entity cannot be null.");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, category.getName().trim());
            ps.setString(2, category.getDescription());
            ps.setBoolean(3, category.isActive());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Creating category failed, no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    category.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Creating category failed, no ID obtained.");
                }
            }
            return category;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DatabaseException("A category with this name already exists.", e);
            }
            throw new DatabaseException("Failed to persist category record.", e);
        }
    }

    /**
     * Updates an existing category's name, description, and active status.
     *
     * @param category category entity with updated values
     */
    public void update(Category category) {
        if (category == null || category.getId() == null) {
            throw new IllegalArgumentException("Category and Category ID cannot be null.");
        }

        String sql = "UPDATE categories SET name = ?, description = ?, is_active = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, category.getName().trim());
            ps.setString(2, category.getDescription());
            ps.setBoolean(3, category.isActive());
            ps.setInt(4, category.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating category failed: Category ID #" + category.getId() + " not found.");
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DatabaseException("A category with the name '" + category.getName().trim() + "' already exists.", e);
            }
            throw new DatabaseException("Failed to update category #" + category.getId(), e);
        }
    }

    /**
     * Toggles or updates the active status of a category.
     *
     * @param id category ID
     * @param active new active status
     */
    public void setActiveStatus(Integer id, boolean active) {
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }

        String sql = "UPDATE categories SET is_active = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setInt(2, id);

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Category ID #" + id + " not found.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update active status for category #" + id, e);
        }
    }

    /**
     * Checks if another category already has the specified name (case-insensitive).
     *
     * @param name category name to check
     * @param excludeId category ID to exclude (e.g. self when editing), or null
     * @return true if a duplicate exists
     */
    public boolean existsByName(String name, Integer excludeId) {
        if (name == null || name.isBlank()) {
            return false;
        }

        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM categories WHERE LOWER(name) = ?");
        if (excludeId != null) {
            sql.append(" AND id != ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setString(1, name.trim().toLowerCase());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to verify category name uniqueness.", e);
        }
    }

    /**
     * Returns the count of tickets that reference the specified category.
     *
     * @param categoryId category ID
     * @return count of referencing tickets
     */
    public int countTicketsByCategoryId(Integer categoryId) {
        if (categoryId == null) {
            return 0;
        }

        String sql = "SELECT COUNT(*) FROM tickets WHERE category_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count tickets referencing category #" + categoryId, e);
        }
    }

    /**
     * Retrieves all categories along with their respective referencing ticket counts.
     *
     * @return List of Category objects with ticketCount populated
     */
    public List<Category> findAllWithTicketCounts() {
        return findFiltered(null, null);
    }

    /**
     * Filters categories by search keyword and optional active-only flag, including ticket counts.
     *
     * @param search optional keyword to match name or description
     * @param activeOnly optional boolean filter for is_active
     * @return List of matching Category entities with ticketCount populated
     */
    public List<Category> findFiltered(String search, Boolean activeOnly) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.id, c.name, c.description, c.is_active, COUNT(t.id) AS ticket_count " +
                "FROM categories c " +
                "LEFT JOIN tickets t ON c.id = t.category_id " +
                "WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(c.name) LIKE ? OR LOWER(c.description) LIKE ?) ");
            String likeParam = "%" + search.trim().toLowerCase() + "%";
            params.add(likeParam);
            params.add(likeParam);
        }

        if (activeOnly != null) {
            sql.append("AND c.is_active = ? ");
            params.add(activeOnly);
        }

        sql.append("GROUP BY c.id, c.name, c.description, c.is_active ORDER BY c.name ASC");

        List<Category> list = new ArrayList<>();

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
                    Category cat = mapResultSetToCategory(rs);
                    cat.setTicketCount(rs.getInt("ticket_count"));
                    list.add(cat);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query categories.", e);
        }
    }

    /**
     * Deletes a category if and only if NO tickets reference it.
     * If tickets reference it, an IllegalStateException is thrown advising deactivation.
     *
     * @param id category ID to delete
     */
    public void delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }

        int referencingTickets = countTicketsByCategoryId(id);
        if (referencingTickets > 0) {
            throw new IllegalStateException(
                    "Cannot delete category #" + id + " because " + referencingTickets +
                    " ticket(s) are referencing it. Please deactivate the category instead to preserve historical records."
            );
        }

        String sql = "DELETE FROM categories WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete category #" + id, e);
        }
    }

    private Category mapResultSetToCategory(ResultSet rs) throws SQLException {
        return new Category(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBoolean("is_active")
        );
    }
}
