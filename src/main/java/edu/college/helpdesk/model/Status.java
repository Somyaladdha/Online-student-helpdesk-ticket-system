package edu.college.helpdesk.model;

/**
 * Ticket lifecycle statuses matching the MySQL ENUM('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED').
 */
public enum Status {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    public static Status fromString(String value) {
        if (value == null || value.isBlank()) {
            return OPEN; // Default status
        }
        return Status.valueOf(value.trim().toUpperCase());
    }
}
