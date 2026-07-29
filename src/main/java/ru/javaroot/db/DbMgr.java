package ru.javaroot.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import ru.javaroot.ReportsPlugin;

public class DbMgr {
    private final ReportsPlugin plugin;
    private HikariDataSource dataSource;

    public DbMgr(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    public void init() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + plugin.getDataFolder().getAbsolutePath() + "/database.db");
        config.setDriverClassName("org.sqlite.JDBC");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        dataSource = new HikariDataSource(config);
        createTable();
    }

    private void createTable() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {
                
                String sql = "CREATE TABLE IF NOT EXISTS javareports ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + "reporter_id VARCHAR(36) NOT NULL,"
                        + "reporter_name VARCHAR(16) NOT NULL,"
                        + "reported_id VARCHAR(36) NOT NULL,"
                        + "reported_name VARCHAR(16) NOT NULL,"
                        + "reason TEXT NOT NULL,"
                        + "date BIGINT NOT NULL,"
                        + "status VARCHAR(20) NOT NULL,"
                        + "resolver_id VARCHAR(36),"
                        + "resolver_name VARCHAR(16)"
                        + ");";
                stmt.execute(sql);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void saveReport(Report report) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "INSERT INTO javareports (reporter_id, reporter_name, reported_id, reported_name, reason, date, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                
                stmt.setString(1, report.getReporterId().toString());
                stmt.setString(2, report.getReporterName());
                stmt.setString(3, report.getReportedId().toString());
                stmt.setString(4, report.getReportedName());
                stmt.setString(5, report.getReason());
                stmt.setLong(6, report.getDate().getTime());
                stmt.setString(7, report.getStatus().name());
                
                stmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void updateReport(Report report) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "UPDATE javareports SET status = ?, resolver_id = ?, resolver_name = ? WHERE id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setString(1, report.getStatus().name());
                stmt.setString(2, report.getResolverId() != null ? report.getResolverId().toString() : null);
                stmt.setString(3, report.getResolverName());
                stmt.setInt(4, report.getId());
                
                stmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void deleteReport(int id) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "DELETE FROM javareports WHERE id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setInt(1, id);
                stmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void loadAllReports(java.util.function.Consumer<List<Report>> callback) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<Report> reports = new ArrayList<>();
            String sql = "SELECT * FROM javareports";
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                
                while (rs.next()) {
                    int id = rs.getInt("id");
                    UUID reporterId = UUID.fromString(rs.getString("reporter_id"));
                    String reporterName = rs.getString("reporter_name");
                    UUID reportedId = UUID.fromString(rs.getString("reported_id"));
                    String reportedName = rs.getString("reported_name");
                    String reason = rs.getString("reason");
                    long date = rs.getLong("date");
                    ReportStatus status = ReportStatus.valueOf(rs.getString("status"));
                    
                    String resIdStr = rs.getString("resolver_id");
                    UUID resolverId = resIdStr != null ? UUID.fromString(resIdStr) : null;
                    String resolverName = rs.getString("resolver_name");
                    
                    Report report = new Report(id, reporterId, reporterName, reportedId, reportedName, reason);
                    report.setDate(new Date(date));
                    report.setStatus(status);
                    report.setResolverId(resolverId);
                    report.setResolverName(resolverName);
                    
                    reports.add(report);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            
            Bukkit.getScheduler().runTask(plugin, () -> callback.accept(reports));
        });
    }

    public void clearOldReports(long timeThreshold) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "DELETE FROM javareports WHERE date < ? AND status = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setLong(1, timeThreshold);
                stmt.setString(2, ReportStatus.CLOSED.name());
                stmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
