package ru.javaroot.db.mdl;

import java.util.UUID;

public record Report(
        int id,
        UUID reporterId,
        String reporterName,
        UUID reportedId,
        String reportedName,
        String reason,
        long createdAt,
        ReportStatus status,
        UUID resolverId,
        String resolverName,
        long resolvedAt,
        String world,
        double x,
        double y,
        double z,
        boolean hasLoc
) {

    public static Report draft(
            UUID reporterId,
            String reporterName,
            UUID reportedId,
            String reportedName,
            String reason,
            long createdAt,
            String world,
            double x,
            double y,
            double z,
            boolean hasLoc
    ) {
        return new Report(
                0,
                reporterId,
                reporterName,
                reportedId,
                reportedName,
                reason,
                createdAt,
                ReportStatus.NEW,
                null,
                null,
                0L,
                world,
                x,
                y,
                z,
                hasLoc
        );
    }

    public Report withId(int newId) {
        return new Report(
                newId, reporterId, reporterName, reportedId, reportedName,
                reason, createdAt, status, resolverId, resolverName,
                resolvedAt, world, x, y, z, hasLoc
        );
    }

    public Report withStatus(ReportStatus newStatus, UUID modId, String modName, long time) {
        return new Report(
                id, reporterId, reporterName, reportedId, reportedName,
                reason, createdAt, newStatus, modId, modName,
                time, world, x, y, z, hasLoc
        );
    }
}
