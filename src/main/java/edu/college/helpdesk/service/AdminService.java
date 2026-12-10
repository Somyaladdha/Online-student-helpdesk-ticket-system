package edu.college.helpdesk.service;

import edu.college.helpdesk.dao.CategoryDao;
import edu.college.helpdesk.dao.FeedbackDao;
import edu.college.helpdesk.dao.TicketCommentDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.dao.TicketHistoryDao;
import edu.college.helpdesk.dao.UserDao;
import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.ReportData;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketComment;
import edu.college.helpdesk.model.TicketHistory;
import edu.college.helpdesk.model.TicketStatistics;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.List;
import java.util.Optional;

/**
 * Service orchestrating administrator capabilities:
 * - System-wide ticket filtering and pagination
 * - Support staff assignment (strictly active SUPPORT_STAFF users)
 * - Priority and status transition updates with atomic audit trail
 * - Ticket comments and activity history retrieval
 */
public class AdminService {

    private final TicketDao ticketDao;
    private final UserDao userDao;
    private final TicketCommentDao ticketCommentDao;
    private final TicketHistoryDao ticketHistoryDao;
    private final CategoryDao categoryDao;
    private final FeedbackDao feedbackDao;

    public AdminService() {
        this(new TicketDao(), new UserDao(), new TicketCommentDao(), new TicketHistoryDao(), new CategoryDao(), new FeedbackDao());
    }

    public AdminService(TicketDao ticketDao, UserDao userDao,
                        TicketCommentDao ticketCommentDao, TicketHistoryDao ticketHistoryDao) {
        this(ticketDao, userDao, ticketCommentDao, ticketHistoryDao, new CategoryDao(), new FeedbackDao());
    }

    public AdminService(TicketDao ticketDao, UserDao userDao,
                        TicketCommentDao ticketCommentDao, TicketHistoryDao ticketHistoryDao,
                        CategoryDao categoryDao, FeedbackDao feedbackDao) {
        this.ticketDao = ticketDao != null ? ticketDao : new TicketDao();
        this.userDao = userDao != null ? userDao : new UserDao();
        this.ticketCommentDao = ticketCommentDao != null ? ticketCommentDao : new TicketCommentDao();
        this.ticketHistoryDao = ticketHistoryDao != null ? ticketHistoryDao : new TicketHistoryDao();
        this.categoryDao = categoryDao != null ? categoryDao : new CategoryDao();
        this.feedbackDao = feedbackDao != null ? feedbackDao : new FeedbackDao();
    }

    /**
     * Enforces that the active session has administrator authority.
     * Prevents students and support staff from accessing admin workflows.
     *
     * @throws SecurityException if the session is not authenticated as an ADMIN
     */
    public static void requireAdmin() {
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            throw new SecurityException("Access Denied: Administrator role is required to perform this action.");
        }
    }

    /**
     * Validates business status transitions:
     * - OPEN -> IN_PROGRESS, RESOLVED, CLOSED
     * - IN_PROGRESS -> RESOLVED, OPEN, CLOSED
     * - RESOLVED -> CLOSED, IN_PROGRESS, OPEN (reopened)
     * - CLOSED -> OPEN, IN_PROGRESS (reopened)
     *
     * @param currentStatus current ticket status
     * @param newStatus proposed new status
     * @return true if transition is permissible
     */
    public static boolean isValidStatusTransition(Status currentStatus, Status newStatus) {
        if (currentStatus == null || newStatus == null) {
            return false;
        }
        if (currentStatus == newStatus) {
            return true;
        }
        return switch (currentStatus) {
            case OPEN -> newStatus == Status.IN_PROGRESS || newStatus == Status.RESOLVED || newStatus == Status.CLOSED;
            case IN_PROGRESS -> newStatus == Status.RESOLVED || newStatus == Status.OPEN || newStatus == Status.CLOSED;
            case RESOLVED -> newStatus == Status.CLOSED || newStatus == Status.IN_PROGRESS || newStatus == Status.OPEN;
            case CLOSED -> newStatus == Status.OPEN || newStatus == Status.IN_PROGRESS;
        };
    }

    public TicketStatistics getAdminDashboardStatistics() {
        requireAdmin();
        return ticketDao.getGlobalStatistics();
    }

    public List<Ticket> getRecentTickets(int limit) {
        requireAdmin();
        return ticketDao.findRecentGlobal(limit);
    }

    public List<Ticket> findFilteredTickets(String search, Status status, Integer categoryId,
                                           Priority priority, Long assignedStaffId,
                                           Boolean unassignedOnly, int offset, int limit) {
        requireAdmin();
        return ticketDao.findFilteredAdmin(search, status, categoryId, priority, assignedStaffId, unassignedOnly, offset, limit);
    }

    public int countFilteredTickets(String search, Status status, Integer categoryId,
                                    Priority priority, Long assignedStaffId, Boolean unassignedOnly) {
        requireAdmin();
        return ticketDao.countFilteredAdmin(search, status, categoryId, priority, assignedStaffId, unassignedOnly);
    }

    /**
     * Loads all active Support Staff members eligible for ticket assignment.
     *
     * @return List of active SUPPORT_STAFF users
     */
    public List<User> getActiveSupportStaff() {
        requireAdmin();
        return userDao.findActiveByRole(Role.SUPPORT_STAFF);
    }

    /**
     * Retrieves full ticket details by ID for administrative inspection.
     *
     * @param ticketId primary key ID
     * @return Optional containing Ticket if found
     */
    public Optional<Ticket> getTicketById(Long ticketId) {
        requireAdmin();
        return ticketDao.findById(ticketId);
    }

    /**
     * Retrieves all comments submitted on a ticket.
     *
     * @param ticketId ticket ID
     * @return List of TicketComment objects
     */
    public List<TicketComment> getTicketComments(Long ticketId) {
        requireAdmin();
        return ticketCommentDao.findByTicketId(ticketId);
    }

    /**
     * Retrieves the chronological audit history for a ticket.
     *
     * @param ticketId ticket ID
     * @return List of TicketHistory records
     */
    public List<TicketHistory> getTicketHistory(Long ticketId) {
        requireAdmin();
        return ticketHistoryDao.findByTicketId(ticketId);
    }

    /**
     * Appends an administrative note or reply to the ticket's comment thread.
     *
     * @param ticketId ticket ID
     * @param commentText comment message
     * @return created TicketComment
     */
    public TicketComment addAdminComment(Long ticketId, String commentText) {
        requireAdmin();
        Long adminId = SessionManager.getCurrentUserId();
        if (commentText == null || commentText.trim().isEmpty()) {
            throw new IllegalArgumentException("Comment text cannot be empty.");
        }
        return ticketCommentDao.create(new TicketComment(ticketId, adminId, commentText.trim()));
    }

    /**
     * Atomically updates a ticket's priority, status, and staff assignment.
     * Enforces that tickets can ONLY be assigned to active SUPPORT_STAFF users.
     *
     * @param ticketId ticket ID
     * @param newPriority updated priority
     * @param newStatus updated status
     * @param newStaffId assigned staff ID (null to leave unassigned)
     * @param auditNote explanation note for audit history
     */
    public void updateTicket(Long ticketId, Priority newPriority, Status newStatus,
                             Long newStaffId, String auditNote) {
        requireAdmin();

        if (ticketId == null || newPriority == null || newStatus == null) {
            throw new IllegalArgumentException("Ticket ID, priority, and status must not be null.");
        }

        // Fetch current ticket
        Optional<Ticket> ticketOpt = ticketDao.findById(ticketId);
        if (ticketOpt.isEmpty()) {
            throw new DatabaseException("Ticket #" + ticketId + " does not exist.");
        }

        Ticket current = ticketOpt.get();

        // Validate status transition
        if (!isValidStatusTransition(current.getStatus(), newStatus)) {
            throw new IllegalArgumentException(
                    "Invalid status transition from " + current.getStatus() + " to " + newStatus + "."
            );
        }

        // Validate staff assignment (MUST be active SUPPORT_STAFF)
        if (newStaffId != null && newStaffId > 0) {
            Optional<User> staffOpt = userDao.findById(newStaffId);
            if (staffOpt.isEmpty() || !staffOpt.get().isActive() || staffOpt.get().getRole() != Role.SUPPORT_STAFF) {
                throw new IllegalArgumentException(
                        "Invalid assignment: Tickets can only be assigned to active SUPPORT_STAFF users."
                );
            }
        }

        Long adminId = SessionManager.getCurrentUserId();
        ticketDao.updateTicketByAdmin(ticketId, newPriority, newStatus, newStaffId, adminId, auditNote);
    }

    // =========================================================================
    // Category Management
    // =========================================================================

    public List<Category> getCategoriesWithCounts() {
        requireAdmin();
        return categoryDao.findAllWithTicketCounts();
    }

    public List<Category> findFilteredCategories(String search, Boolean activeOnly) {
        requireAdmin();
        return categoryDao.findFiltered(search, activeOnly);
    }

    public Category createCategory(String name, String description, boolean active) {
        requireAdmin();
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        if (categoryDao.existsByName(name.trim(), null)) {
            throw new IllegalArgumentException("A category named '" + name.trim() + "' already exists.");
        }
        Category category = new Category(name.trim(), description != null ? description.trim() : null);
        category.setActive(active);
        return categoryDao.create(category);
    }

    public void updateCategory(Integer id, String name, String description, boolean active) {
        requireAdmin();
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        if (categoryDao.existsByName(name.trim(), id)) {
            throw new IllegalArgumentException("A category named '" + name.trim() + "' already exists.");
        }
        Category category = new Category(id, name.trim(), description != null ? description.trim() : null, active);
        categoryDao.update(category);
    }

    public void toggleCategoryStatus(Integer id, boolean active) {
        requireAdmin();
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }
        categoryDao.setActiveStatus(id, active);
    }

    public void deleteCategory(Integer id) {
        requireAdmin();
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }
        categoryDao.delete(id);
    }

    // =========================================================================
    // Support Staff Management
    // =========================================================================

    public List<User> getAllStaff() {
        requireAdmin();
        return userDao.findAllStaff();
    }

    public List<User> findFilteredStaff(String search, Boolean activeOnly) {
        requireAdmin();
        return userDao.findStaffFiltered(search, activeOnly);
    }

    public User provisionStaff(String fullName, String email, String rawPassword) {
        requireAdmin();
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Staff full name is required.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Staff email address is required.");
        }

        String sanitizedEmail = email.trim().toLowerCase();
        if (!sanitizedEmail.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Invalid email format: " + sanitizedEmail);
        }

        if (userDao.existsByEmail(sanitizedEmail, null)) {
            throw new IllegalArgumentException("A user with email '" + sanitizedEmail + "' already exists.");
        }

        // Enforce enterprise password complexity
        AuthService.validateAdminPasswordComplexity(rawPassword);

        String salt = BCrypt.gensalt(12);
        String passwordHash = BCrypt.hashpw(rawPassword, salt);

        User staff = new User();
        staff.setFullName(fullName.trim());
        staff.setEmail(sanitizedEmail);
        staff.setPasswordHash(passwordHash);
        staff.setRole(Role.SUPPORT_STAFF);
        staff.setActive(true);

        return userDao.create(staff);
    }

    public void updateStaffProfile(Long staffId, String fullName, String email) {
        requireAdmin();
        if (staffId == null) {
            throw new IllegalArgumentException("Staff ID cannot be null.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Staff full name is required.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Staff email is required.");
        }

        String sanitizedEmail = email.trim().toLowerCase();
        if (!sanitizedEmail.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Invalid email format: " + sanitizedEmail);
        }

        if (userDao.existsByEmail(sanitizedEmail, staffId)) {
            throw new IllegalArgumentException("A user with email '" + sanitizedEmail + "' already exists.");
        }

        userDao.updateProfile(staffId, fullName.trim(), sanitizedEmail);
    }

    public void resetStaffPassword(Long staffId, String newPassword) {
        requireAdmin();
        if (staffId == null) {
            throw new IllegalArgumentException("Staff ID cannot be null.");
        }
        AuthService.validateAdminPasswordComplexity(newPassword);

        String salt = BCrypt.gensalt(12);
        String passwordHash = BCrypt.hashpw(newPassword, salt);
        userDao.updatePassword(staffId, passwordHash);
    }

    public void toggleUserStatus(Long userId, boolean active) {
        requireAdmin();
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null.");
        }

        Optional<User> targetOpt = userDao.findById(userId);
        if (targetOpt.isEmpty()) {
            throw new DatabaseException("User #" + userId + " does not exist.");
        }

        User target = targetOpt.get();

        // Safety constraint: Prevent deactivating the ONLY usable Administrator
        if (!active && target.getRole() == Role.ADMIN) {
            int activeAdmins = userDao.countActiveAdmins();
            if (activeAdmins <= 1) {
                throw new IllegalStateException("Security Protection: Cannot deactivate the only active Administrator account in the system.");
            }
        }

        userDao.setActiveStatus(userId, active);
    }

    // =========================================================================
    // Student Feedback Management (Admin View)
    // =========================================================================

    public List<Feedback> getAllFeedback(String search, Integer ratingFilter) {
        requireAdmin();
        return feedbackDao.findAllWithDetails(search, ratingFilter);
    }

    // =========================================================================
    // Reports & Analytics
    // =========================================================================

    /**
     * Generates real database reporting analytics and ticket log within a date window.
     * Enforces ADMIN role authorization and validates that start date is not after end date.
     *
     * @param startDate inclusive start date (or null for all time)
     * @param endDate inclusive end date (or null for all time)
     * @return populated ReportData
     */
    public ReportData getReportData(LocalDate startDate, LocalDate endDate) {
        requireAdmin();

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date (" + startDate + ") cannot be after end date (" + endDate + ").");
        }

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;

        return ticketDao.generateReportData(startDateTime, endDateTime);
    }
}
