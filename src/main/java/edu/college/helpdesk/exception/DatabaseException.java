package edu.college.helpdesk.exception;

/**
 * Custom runtime exception thrown when a database or data access error occurs.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
