package edu.college.helpdesk.model;

/**
 * System user roles matching the MySQL ENUM('STUDENT', 'ADMIN', 'SUPPORT_STAFF').
 */
public enum Role {
    STUDENT,
    ADMIN,
    SUPPORT_STAFF;

    /**
     * Case-insensitive valueOf helper for safe database mapping.
     */
    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Role.valueOf(value.trim().toUpperCase());
    }
}
