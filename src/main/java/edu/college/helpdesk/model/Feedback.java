package edu.college.helpdesk.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing student feedback and ratings on a resolved ticket.
 * Matches database table 'feedback'. Enforces 1 rating per ticket per student.
 */
public class Feedback {

    private Long id;
    private Long ticketId;
    private Long studentId;
    private int rating;
    private String comments;
    private LocalDateTime createdAt;

    // Transient display fields joined from tickets and users tables
    private String ticketNumber;
    private String ticketSubject;
    private String studentName;
    private String studentEmail;

    public Feedback() {
    }

    public Feedback(Long ticketId, Long studentId, int rating, String comments) {
        setRating(rating); // Apply validation
        this.ticketId = ticketId;
        this.studentId = studentId;
        this.comments = comments;
    }

    public Feedback(Long id, Long ticketId, Long studentId, int rating, String comments, LocalDateTime createdAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.studentId = studentId;
        setRating(rating);
        this.comments = comments;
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

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Feedback rating must be between 1 and 5 stars.");
        }
        this.rating = rating;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public String getTicketSubject() {
        return ticketSubject;
    }

    public void setTicketSubject(String ticketSubject) {
        this.ticketSubject = ticketSubject;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Feedback feedback)) return false;
        return Objects.equals(id, feedback.id) ||
                (Objects.equals(ticketId, feedback.ticketId) && Objects.equals(studentId, feedback.studentId));
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ticketId, studentId);
    }

    @Override
    public String toString() {
        return "Feedback{" +
                "id=" + id +
                ", ticketId=" + ticketId +
                ", studentId=" + studentId +
                ", rating=" + rating +
                ", comments='" + comments + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
