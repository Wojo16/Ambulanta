package com.clinic.dao;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Document;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DocumentDao {
    private final DatabaseManager databaseManager;

    public DocumentDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Document> findByPatientId(int patientId) throws SQLException {
        String sql = "SELECT * FROM documents WHERE patient_id = ? ORDER BY created_at DESC";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Document> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public Document insert(Document doc) throws SQLException {
        String sql = "INSERT INTO documents (patient_id, file_name, file_path, mime_type, file_size, description) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, doc.getPatientId());
            statement.setString(2, doc.getFileName());
            statement.setString(3, doc.getFilePath());
            statement.setString(4, doc.getMimeType());
            if (doc.getFileSize() != null) {
                statement.setLong(5, doc.getFileSize());
            } else {
                statement.setNull(5, Types.BIGINT);
            }
            statement.setString(6, doc.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    doc.setId(keys.getInt(1));
                }
            }
            return doc;
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM documents WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public Document findById(int id) throws SQLException {
        String sql = "SELECT * FROM documents WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) return map(rs);
                return null;
            }
        }
    }

    private Document map(ResultSet rs) throws SQLException {
        Document doc = new Document();
        doc.setId(rs.getInt("id"));
        doc.setPatientId(rs.getInt("patient_id"));
        doc.setFileName(rs.getString("file_name"));
        doc.setFilePath(rs.getString("file_path"));
        doc.setMimeType(rs.getString("mime_type"));
        long size = rs.getLong("file_size");
        if (!rs.wasNull()) doc.setFileSize(size);
        doc.setDescription(rs.getString("description"));
        String createdAt = rs.getString("created_at");
        if (createdAt != null && !createdAt.isBlank()) {
            doc.setCreatedAt(Timestamp.valueOf(createdAt).toLocalDateTime());
        }
        return doc;
    }
}
