package edu.college.helpdesk.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing an audit log entry for a ticket status transition.
 * Matches database table 'ticket_history'.
 */
public class TicketHistory {

    private Long id;
    private Long ticketId;
    private Long changedBy;
    private Status oldStatus;
    private Status newStatus;
    private String note;
    private LocalDateTime changedAt;

    // Optional transient display field from joined users table
    private String changedByName;

    public TicketHistory() {
    }

    public TicketHistory(Long ticketId, Long changedBy, Status oldStatus, Status newStatus, String note) {
        this.ticketId = ticketId;
        this.changedBy = changedBy;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.note = note;
    }

    public TicketHistory(Long id, Long ticketId, Long changedBy, Status oldStatus, Status newStatus, String note, LocalDateTime changedAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.changedBy = changedBy;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.note = note;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(Long changedBy) {
        this.changedBy = changedBy;
    }

    public Status getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(Status oldStatus) {
        this.oldStatus = oldStatus;
    }

    public Status getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(Status newStatus) {
        this.newStatus = newStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getChangedByName() {
        return changedByName;
    }

    public void setChangedByName(String changedByName) {
        this.changedByName = changedByName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TicketHistory that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "TicketHistory{" +
                "id=" + id +
                ", ticketId=" + ticketId +
                ", changedBy=" + changedBy +
                ", oldStatus=" + oldStatus +
                ", newStatus=" + newStatus +
                ", note='" + note + '\'' +
                ", changedAt=" + changedAt +
                '}';
    }
}
