package ru.javaroot.db;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Db {

    private static final int SCHEMA_VER = 2;

    private final File dbFile;
    private final Logger log;
    private final ExecutorService exec;
    private volatile boolean closed;
    private Connection conn;

    public Db(File dbFile, Logger log) {
        this.dbFile = dbFile;
        this.log = log;
        this.exec = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "JavaReports-SQLite");
            t.setDaemon(true);
            return t;
        });
    }

    public void init() throws SQLException {
        File parent = dbFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new SQLException("Не удалось создать папку БД: " + parent);
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("Драйвер SQLite JDBC не найден", ex);
        }

        conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL;");
            st.execute("PRAGMA synchronous=NORMAL;");
            st.execute("PRAGMA busy_timeout=5000;");

            st.execute("""
                    CREATE TABLE IF NOT EXISTS schema_version (
                        version INTEGER PRIMARY KEY
                    );
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS javareports (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        reporter_id VARCHAR(36) NOT NULL,
                        reporter_name VARCHAR(16) NOT NULL,
                        reported_id VARCHAR(36) NOT NULL,
                        reported_name VARCHAR(16) NOT NULL,
                        reason TEXT NOT NULL,
                        date BIGINT NOT NULL,
                        status VARCHAR(20) NOT NULL,
                        resolver_id VARCHAR(36),
                        resolver_name VARCHAR(16),
                        resolved_at BIGINT NOT NULL DEFAULT 0,
                        world VARCHAR(64),
                        x REAL NOT NULL DEFAULT 0,
                        y REAL NOT NULL DEFAULT 0,
                        z REAL NOT NULL DEFAULT 0
                    );
                    """);

            ensureCols(st);

            st.execute("CREATE INDEX IF NOT EXISTS idx_reports_status_date ON javareports (status, date DESC);");
            st.execute("CREATE INDEX IF NOT EXISTS idx_reports_resolver ON javareports (resolver_id, resolved_at DESC);");
            st.execute("INSERT OR IGNORE INTO schema_version (version) VALUES (" + SCHEMA_VER + ");");
        }
    }

    private static void ensureCols(Statement st) throws SQLException {
        Set<String> cols = new HashSet<>();
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(javareports);")) {
            while (rs.next()) {
                cols.add(rs.getString("name"));
            }
        }
        String[][] migrations = {
                {"resolved_at", "ALTER TABLE javareports ADD COLUMN resolved_at BIGINT NOT NULL DEFAULT 0;"},
                {"world", "ALTER TABLE javareports ADD COLUMN world VARCHAR(64);"},
                {"x", "ALTER TABLE javareports ADD COLUMN x REAL NOT NULL DEFAULT 0;"},
                {"y", "ALTER TABLE javareports ADD COLUMN y REAL NOT NULL DEFAULT 0;"},
                {"z", "ALTER TABLE javareports ADD COLUMN z REAL NOT NULL DEFAULT 0;"}
        };
        for (String[] m : migrations) {
            if (!cols.contains(m[0])) {
                st.execute(m[1]);
            }
        }
    }

    public Connection rawConn() {
        return conn;
    }

    public <T> CompletableFuture<T> submit(SqlTask<T> task) {
        if (closed || exec.isShutdown()) {
            return CompletableFuture.failedFuture(new IllegalStateException("База данных закрыта"));
        }
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return task.run(conn);
                } catch (SQLException ex) {
                    throw new IllegalStateException("Ошибка SQLite запроса", ex);
                }
            }, exec);
        } catch (RejectedExecutionException ex) {
            return CompletableFuture.failedFuture(ex);
        }
    }

    public CompletableFuture<Void> execute(SqlVoidTask task) {
        return submit(c -> {
            task.run(c);
            return null;
        });
    }

    public void close() {
        closed = true;
        exec.shutdown();
        try {
            if (!exec.awaitTermination(10, TimeUnit.SECONDS)) {
                exec.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            exec.shutdownNow();
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ex) {
                if (log != null) {
                    log.log(Level.WARNING, "Не удалось закрыть соединение SQLite", ex);
                }
            }
        }
    }

    @FunctionalInterface
    public interface SqlTask<T> {
        T run(Connection c) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidTask {
        void run(Connection c) throws SQLException;
    }
}
