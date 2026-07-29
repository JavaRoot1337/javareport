package ru.javaroot.db;

import java.util.Date;
import java.util.UUID;

public class Report {
    private final int id;
    private final UUID reporterId;
    private final String reporterName;
    private final UUID reportedId;
    private final String reportedName;
    private final String reason;
    private Date date;
    private ReportStatus status;
    private UUID resolverId;
    private String resolverName;

    public Report(int id, UUID reporterId, String reporterName, UUID reportedId, String reportedName, String reason) {
        this.id = id;
        this.reporterId = reporterId;
        this.reporterName = reporterName;
        this.reportedId = reportedId;
        this.reportedName = reportedName;
        this.reason = reason;
        this.date = new Date();
        this.status = ReportStatus.NEW;
    }

    public int getId() { return id; }
    public UUID getReporterId() { return reporterId; }
    public String getReporterName() { return reporterName; }
    public UUID getReportedId() { return reportedId; }
    public String getReportedName() { return reportedName; }
    public String getReason() { return reason; }
    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }
    public ReportStatus getStatus() { return status; }
    public void setStatus(ReportStatus status) { this.status = status; }
    public UUID getResolverId() { return resolverId; }
    public void setResolverId(UUID resolverId) { this.resolverId = resolverId; }
    public String getResolverName() { return resolverName; }
    public void setResolverName(String resolverName) { this.resolverName = resolverName; }
}
