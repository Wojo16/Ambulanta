package com.clinic.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_DIR = ".ambulanta";
    private static final String DB_NAME = "clinic.db";

    private final String jdbcUrl;

    public DatabaseManager() {
        Path databasePath = Path.of(System.getProperty("user.home"), DB_DIR, DB_NAME);
        this.jdbcUrl = "jdbc:sqlite:" + databasePath;
        initialize(databasePath);
    }

    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    private void initialize(Path databasePath) {
        try {
            Files.createDirectories(databasePath.getParent());
            String sql = loadSchema();
            try (Connection connection = DriverManager.getConnection(jdbcUrl);
                 Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                for (String command : sql.split(";")) {
                    String trimmed = command.trim();
                    if (!trimmed.isEmpty()) {
                        statement.execute(trimmed);
                    }
                }
            }
        } catch (SQLException | IOException ex) {
            throw new IllegalStateException("Could not initialize SQLite database.", ex);
        }
    }

    private String loadSchema() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/db/schema.sql")) {
            if (stream == null) {
                throw new IOException("Missing /db/schema.sql resource.");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
