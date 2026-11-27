package ru.javaroot.db.mdl;

public enum ReportStatus {
    NEW,
    IN_PROGRESS,
    CLOSED;

    public static ReportStatus fromDb(String raw) {
        if (raw == null || raw.isBlank()) {
            return NEW;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return NEW;
        }
    }
}
