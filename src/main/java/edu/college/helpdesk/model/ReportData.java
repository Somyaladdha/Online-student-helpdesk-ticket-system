package edu.college.helpdesk.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Model encapsulating comprehensive helpdesk reporting metrics:
 * - Aggregated ticket volumes (total, open, in progress, resolved, closed)
 * - Statistically calculated average resolution duration in seconds (excluding unresolved tickets)
 * - Category volume distribution
 * - Priority breakdown
 * - Detailed ticket records within the selectable date window
 */
public class ReportData {

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    private int totalCount;
    private int openCount;
    private int inProgressCount;
    private int resolvedCount;
    private int closedCount;

    private Double avgResolutionSeconds; // null if no tickets have been resolved

    private Map<String, Integer> categoryDistribution = new LinkedHashMap<>();
    private Map<Priority, Integer> priorityDistribution = new LinkedHashMap<>();
    private List<Ticket> detailedTickets = new ArrayList<>();

    public ReportData() {
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getOpenCount() {
        return openCount;
    }

    public void setOpenCount(int openCount) {
        this.openCount = openCount;
    }

    public int getInProgressCount() {
        return inProgressCount;
    }

    public void setInProgressCount(int inProgressCount) {
        this.inProgressCount = inProgressCount;
    }

    public int getResolvedCount() {
        return resolvedCount;
    }

    public void setResolvedCount(int resolvedCount) {
        this.resolvedCount = resolvedCount;
    }

    public int getClosedCount() {
        return closedCount;
    }

    public void setClosedCount(int closedCount) {
        this.closedCount = closedCount;
    }

    public Double getAvgResolutionSeconds() {
        return avgResolutionSeconds;
    }

    public void setAvgResolutionSeconds(Double avgResolutionSeconds) {
        this.avgResolutionSeconds = avgResolutionSeconds;
    }

    public Map<String, Integer> getCategoryDistribution() {
        return categoryDistribution;
    }

    public void setCategoryDistribution(Map<String, Integer> categoryDistribution) {
        this.categoryDistribution = categoryDistribution;
    }

    public Map<Priority, Integer> getPriorityDistribution() {
        return priorityDistribution;
    }

    public void setPriorityDistribution(Map<Priority, Integer> priorityDistribution) {
        this.priorityDistribution = priorityDistribution;
    }

    public List<Ticket> getDetailedTickets() {
        return detailedTickets;
    }

    public void setDetailedTickets(List<Ticket> detailedTickets) {
        this.detailedTickets = detailedTickets;
    }

    /**
     * Formats average resolution time into human-friendly duration text (e.g., "3h 15m", "45m", "2d 4h").
     * Returns "N/A (No resolved tickets)" if no tickets were resolved in the period.
     */
    public String getFormattedAvgResolutionTime() {
        if (avgResolutionSeconds == null || avgResolutionSeconds <= 0) {
            return "N/A (No resolved tickets)";
        }

        long totalSeconds = Math.round(avgResolutionSeconds);
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("d ");
        }
        if (hours > 0 || days > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0 || hours > 0 || days > 0) {
            sb.append(minutes).append("m");
        } else {
            sb.append(seconds).append("s");
        }
        return sb.toString().trim();
    }
}

