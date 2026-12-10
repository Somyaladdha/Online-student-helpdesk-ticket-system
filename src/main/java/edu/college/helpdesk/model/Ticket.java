package edu.college.helpdesk.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing a student support helpdesk ticket.
 * Matches database table 'tickets'.
 */
public class Ticket {

    private Long id;
    private String ticketNumber;
    private Long studentId;
    private Integer categoryId;
    private String subject;
    private String description;
    private Priority priority;
    private Status status;
    private Long assignedStaffId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;

    // Optional transient/joined display fields for UI convenience
    private String studentName;
    private String studentEmail;
    private String categoryName;
    private String assignedStaffName;

    public Ticket() {
        this.priority = Priority.MEDIUM;
        this.status = Status.OPEN;
    }

    public Ticket(String ticketNumber, Long studentId, Integer categoryId, String subject, String description, Priority priority) {
        this.ticketNumber = ticketNumber;
        this.studentId = studentId;
        this.categoryId = categoryId;
        this.subject = subject;
        this.description = description;
        this.priority = priority != null ? priority : Priority.MEDIUM;
        this.status = Status.OPEN;
    }

    public Ticket(Long id, String ticketNumber, Long studentId, Integer categoryId, String subject,
                  String description, Priority priority, Status status, Long assignedStaffId,
                  LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime resolvedAt) {
        this.id = id;
        this.ticketNumber = ticketNumber;
        this.studentId = studentId;
        this.categoryId = categoryId;
        this.subject = subject;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.assignedStaffId = assignedStaffId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Long getAssignedStaffId() {
        return assignedStaffId;
    }

    public void setAssignedStaffId(Long assignedStaffId) {
        this.assignedStaffId = assignedStaffId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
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

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getAssignedStaffName() {
        return assignedStaffName;
    }

    public void setAssignedStaffName(String assignedStaffName) {
        this.assignedStaffName = assignedStaffName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ticket ticket)) return false;
        return Objects.equals(id, ticket.id) && Objects.equals(ticketNumber, ticket.ticketNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ticketNumber);
    }

    @Override
    public String toString() {
        return "Ticket{" +
                "id=" + id +
                ", ticketNumber='" + ticketNumber + '\'' +
                ", studentId=" + studentId +
                ", categoryId=" + categoryId +
                ", subject='" + subject + '\'' +
                ", priority=" + priority +
                ", status=" + status +
                ", assignedStaffId=" + assignedStaffId +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", resolvedAt=" + resolvedAt +
                '}';
    }
}
