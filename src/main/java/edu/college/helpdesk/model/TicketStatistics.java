package edu.college.helpdesk.model;

/**
 * Immutable record representing aggregated ticket counts for a student dashboard.
 *
 * @param totalCount      Total number of tickets
 * @param openCount       Tickets with status OPEN
 * @param inProgressCount Tickets with status IN_PROGRESS
 * @param resolvedCount   Tickets with status RESOLVED
 * @param closedCount     Tickets with status CLOSED
 */
public record TicketStatistics(
        int totalCount,
        int openCount,
        int inProgressCount,
        int resolvedCount,
        int closedCount
) {
    public static TicketStatistics empty() {
        return new TicketStatistics(0, 0, 0, 0, 0);
    }
}
