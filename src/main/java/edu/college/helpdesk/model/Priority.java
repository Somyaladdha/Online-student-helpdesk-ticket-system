package edu.college.helpdesk.model;

/**
 * Ticket priority levels matching the MySQL ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT').
 */
public enum Priority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT;

    public static Priority fromString(String value) {
        if (value == null || value.isBlank()) {
            return MEDIUM; // Default priority
        }
        return Priority.valueOf(value.trim().toUpperCase());
    }
}
