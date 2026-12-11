package me.AnursHUB.reportSystem;

import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {

    private final ReportSystem plugin;
    private Connection connection;

    public record ReportEntry(int id, String sender, String target, String reason, String server, long timestamp) {}

    public DatabaseManager(ReportSystem plugin, Path dataDirectory) {
        this.plugin = plugin;
        connect(dataDirectory);
        createTable();
    }

    private void connect(Path dataDirectory) {
        String type = plugin.getConfig().getString("database.type", "sqlite").toLowerCase();
        try {
            if (type.equals("mysql")) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                String host = plugin.getConfig().getString("database.mysql.host", "localhost");
                int port = plugin.getConfig().getInt("database.mysql.port", 3306);
                String db = plugin.getConfig().getString("database.mysql.database", "reports");
                String user = plugin.getConfig().getString("database.mysql.username", "root");
                String pass = plugin.getConfig().getString("database.mysql.password", "");

                String url = "jdbc:mysql://" + host + ":" + port + "/" + db + "?useSSL=false&autoReconnect=true";
                this.connection = DriverManager.getConnection(url, user, pass);
            } else {
                Class.forName("org.sqlite.JDBC");
                Path dbFile = dataDirectory.resolve("reports.db");
                this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.toAbsolutePath());
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка подключения к базе данных (" + type + "):", e);
        }
    }

    private void createTable() {
        if (connection == null) return;
        String type = plugin.getConfig().getString("database.type", "sqlite").toLowerCase();
        String autoIncrement = type.equals("mysql") ? "INT AUTO_INCREMENT PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";

        String sql = "CREATE TABLE IF NOT EXISTS reports (" +
                "id " + autoIncrement + ", " +
                "sender VARCHAR(32) NOT NULL, " +
                "target VARCHAR(32) NOT NULL, " +
                "reason TEXT NOT NULL, " +
                "server VARCHAR(64) NOT NULL, " +
                "created_at BIGINT NOT NULL" +
                ");";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().error("Не удалось создать таблицу reports:", e);
        }
    }

    public CompletableFuture<Void> addReport(String sender, String target, String reason, String serverName) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO reports (sender, target, reason, server, created_at) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, sender);
                ps.setString(2, target);
                ps.setString(3, reason);
                ps.setString(4, serverName);
                ps.setLong(5, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().error("Ошибка при сохранении жалобы:", e);
            }
        });
    }

    public CompletableFuture<Map<String, List<ReportEntry>>> getGroupedReports() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, List<ReportEntry>> grouped = new LinkedHashMap<>();
            String sql = "SELECT id, sender, target, reason, server, created_at FROM reports ORDER BY target ASC, created_at ASC";

            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                while (rs.next()) {
                    ReportEntry entry = new ReportEntry(
                            rs.getInt("id"),
                            rs.getString("sender"),
                            rs.getString("target"),
                            rs.getString("reason"),
                            rs.getString("server"),
                            rs.getLong("created_at")
                    );
                    grouped.computeIfAbsent(entry.target(), k -> new ArrayList<>()).add(entry);
                }
            } catch (SQLException e) {
                plugin.getLogger().error("Ошибка при чтении жалоб:", e);
            }
            return grouped;
        });
    }

    public CompletableFuture<List<ReportEntry>> getReportsByTarget(String target) {
        return CompletableFuture.supplyAsync(() -> {
            List<ReportEntry> list = new ArrayList<>();
            String sql = "SELECT id, sender, target, reason, server, created_at FROM reports WHERE LOWER(target) = LOWER(?) ORDER BY created_at ASC";

            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, target);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new ReportEntry(
                                rs.getInt("id"),
                                rs.getString("sender"),
                                rs.getString("target"),
                                rs.getString("reason"),
                                rs.getString("server"),
                                rs.getLong("created_at")
                        ));
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().error("Ошибка при получении жалоб игрока:", e);
            }
            return list;
        });
    }

    public CompletableFuture<Void> deleteReportsByTarget(String target) {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM reports WHERE LOWER(target) = LOWER(?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, target);
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().error("Ошибка при удалении жалоб:", e);
            }
        });
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
