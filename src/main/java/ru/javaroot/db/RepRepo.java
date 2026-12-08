package ru.javaroot.db;

import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class RepRepo {

    private final Db db;

    public RepRepo(Db db) {
        this.db = db;
    }

    public List<Report> loadAllSync() throws SQLException {
        return readAll(db.rawConn());
    }

    public CompletableFuture<Report> insert(Report draft) {
        return db.submit(c -> {
            String sql = """
                    INSERT INTO javareports
                    (reporter_id, reporter_name, reported_id, reported_name, reason, date, status, world, x, y, z)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, draft.reporterId().toString());
                ps.setString(2, draft.reporterName());
                ps.setString(3, draft.reportedId().toString());
                ps.setString(4, draft.reportedName());
                ps.setString(5, draft.reason());
                ps.setLong(6, draft.createdAt());
                ps.setString(7, draft.status().name());
                if (draft.hasLoc() && draft.world() != null) {
                    ps.setString(8, draft.world());
                } else {
                    ps.setNull(8, Types.VARCHAR);
                }
                ps.setDouble(9, draft.x());
                ps.setDouble(10, draft.y());
                ps.setDouble(11, draft.z());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return draft.withId(keys.getInt(1));
                    }
                }
            }
            throw new SQLException("SQLite не вернула сгенерированный ID репорта");
        });
    }

    public CompletableFuture<Void> updateStatus(
            int id,
            ReportStatus status,
            UUID resolverId,
            String resolverName,
            long resolvedAt
    ) {
        return db.execute(c -> {
            String sql = "UPDATE javareports SET status = ?, resolver_id = ?, resolver_name = ?, resolved_at = ? WHERE id = ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, status.name());
                if (resolverId != null) {
                    ps.setString(2, resolverId.toString());
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                if (resolverName != null) {
                    ps.setString(3, resolverName);
                } else {
                    ps.setNull(3, Types.VARCHAR);
                }
                ps.setLong(4, resolvedAt);
                ps.setInt(5, id);
                ps.executeUpdate();
            }
        });
    }

    public CompletableFuture<Void> delete(int id) {
        return db.execute(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM javareports WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        });
    }

    public CompletableFuture<Integer> deleteOldClosed(long thresholdMs) {
        return db.submit(c -> {
            String sql = "DELETE FROM javareports WHERE date < ? AND status = ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, thresholdMs);
                ps.setString(2, ReportStatus.CLOSED.name());
                return ps.executeUpdate();
            }
        });
    }

    private static List<Report> readAll(Connection c) throws SQLException {
        List<Report> out = new ArrayList<>();
        String sql = """
                SELECT id, reporter_id, reporter_name, reported_id, reported_name,
                       reason, date, status, resolver_id, resolver_name, resolved_at,
                       world, x, y, z
                FROM javareports
                """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID reporterId = parseUuid(rs.getString("reporter_id"));
                UUID reportedId = parseUuid(rs.getString("reported_id"));
                if (reporterId == null || reportedId == null) {
                    continue;
                }
                String resIdRaw = rs.getString("resolver_id");
                UUID resId = parseUuid(resIdRaw);
                String world = rs.getString("world");
                boolean hasLoc = world != null && !world.isBlank();
                out.add(new Report(
                        rs.getInt("id"),
                        reporterId,
                        rs.getString("reporter_name"),
                        reportedId,
                        rs.getString("reported_name"),
                        rs.getString("reason"),
                        rs.getLong("date"),
                        ReportStatus.fromDb(rs.getString("status")),
                        resId,
                        rs.getString("resolver_name"),
                        rs.getLong("resolved_at"),
                        world,
                        rs.getDouble("x"),
                        rs.getDouble("y"),
                        rs.getDouble("z"),
                        hasLoc
                ));
            }
        }
        return out;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
