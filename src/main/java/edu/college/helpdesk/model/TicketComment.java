package edu.college.helpdesk.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing a comment posted on a ticket by a student or staff member.
 * Matches database table 'ticket_comments'.
 */
public class TicketComment {

    private Long id;
    private Long ticketId;
    private Long userId;
    private String commentText;
    private LocalDateTime createdAt;

    // Optional transient display fields from joined users table
    private String userName;
    private Role userRole;

    public TicketComment() {
    }

    public TicketComment(Long ticketId, Long userId, String commentText) {
        this.ticketId = ticketId;
        this.userId = userId;
        this.commentText = commentText;
    }

    public TicketComment(Long id, Long ticketId, Long userId, String commentText, LocalDateTime createdAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.userId = userId;
        this.commentText = commentText;
        this.createdAt = createdAt;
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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getCommentText() {
        return commentText;
    }

    public void setCommentText(String commentText) {
        this.commentText = commentText;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Role getUserRole() {
        return userRole;
    }

    public void setUserRole(Role userRole) {
        this.userRole = userRole;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TicketComment that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "TicketComment{" +
                "id=" + id +
                ", ticketId=" + ticketId +
                ", userId=" + userId +
                ", commentText='" + commentText + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
