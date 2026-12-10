package edu.college.helpdesk.util;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;

/**
 * Thread-safe desktop session manager holding the state of the currently authenticated user.
 */
public final class SessionManager {

    private static volatile User currentUser;

    private SessionManager() {
        // Prevent instantiation
    }

    /**
     * Stores the authenticated user in the active desktop session.
     *
     * @param user authenticated User
     */
    public static synchronized void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Returns the currently authenticated user, or null if unauthenticated.
     *
     * @return current User or null
     */
    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    /**
     * Returns the ID of the logged-in user, or null if unauthenticated.
     *
     * @return User ID or null
     */
    public static synchronized Long getCurrentUserId() {
        return currentUser != null ? currentUser.getId() : null;
    }

    /**
     * Returns the full name of the logged-in user.
     *
     * @return user's full name, or "Student" if not set
     */
    public static synchronized String getCurrentUserName() {
        return (currentUser != null && currentUser.getFullName() != null && !currentUser.getFullName().isBlank())
                ? currentUser.getFullName()
                : "Student";
    }

    /**
     * Checks if a user is currently logged in.
     *
     * @return true if a session is active
     */
    public static synchronized boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Checks if the active user has the STUDENT role.
     *
     * @return true if logged-in user is a student
     */
    public static synchronized boolean isStudent() {
        return currentUser != null && currentUser.getRole() == Role.STUDENT;
    }

    /**
     * Checks if the active user has the ADMIN role.
     *
     * @return true if logged-in user is an admin
     */
    public static synchronized boolean isAdmin() {
        return currentUser != null && currentUser.getRole() == Role.ADMIN;
    }

    /**
     * Checks if the active user has the SUPPORT_STAFF role.
     *
     * @return true if logged-in user is support staff
     */
    public static synchronized boolean isSupportStaff() {
        return currentUser != null && currentUser.getRole() == Role.SUPPORT_STAFF;
    }

    /**
     * Clears the current user session upon logout.
     */
    public static synchronized void logout() {
        currentUser = null;
    }
}
