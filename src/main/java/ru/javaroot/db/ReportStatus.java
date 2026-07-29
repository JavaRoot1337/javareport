package ru.javaroot.db;

public enum ReportStatus {
    NEW("Новый"),
    IN_PROGRESS("В обработке"),
    CLOSED("Закрыт");

    private final String displayName;

    ReportStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
