package com.clinic.dao;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Examination;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ExaminationDao {
    private final DatabaseManager databaseManager;

    public ExaminationDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Examination> findByPatientId(int patientId) throws SQLException {
        String sql = "SELECT * FROM examinations WHERE patient_id = ? ORDER BY examination_date DESC, id DESC";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Examination> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public Examination insert(Examination exam) throws SQLException {
        String sql = """
                INSERT INTO examinations (patient_id, examiner, examination_date, type, diagnosis, findings, therapy)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, exam.getPatientId());
            statement.setString(2, exam.getExaminer());
            statement.setDate(3, Date.valueOf(exam.getExaminationDate()));
            statement.setString(4, exam.getType());
            statement.setString(5, exam.getDiagnosis());
            statement.setString(6, exam.getFindings());
            statement.setString(7, exam.getTherapy());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    exam.setId(keys.getInt(1));
                }
            }
            return exam;
        }
    }

    public void update(Examination exam) throws SQLException {
        String sql = """
                UPDATE examinations SET examiner = ?, examination_date = ?, type = ?,
                    diagnosis = ?, findings = ?, therapy = ? WHERE id = ?
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, exam.getExaminer());
            statement.setDate(2, Date.valueOf(exam.getExaminationDate()));
            statement.setString(3, exam.getType());
            statement.setString(4, exam.getDiagnosis());
            statement.setString(5, exam.getFindings());
            statement.setString(6, exam.getTherapy());
            statement.setInt(7, exam.getId());
            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM examinations WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private Examination map(ResultSet rs) throws SQLException {
        Examination exam = new Examination();
        exam.setId(rs.getInt("id"));
        exam.setPatientId(rs.getInt("patient_id"));
        exam.setExaminer(rs.getString("examiner"));
        exam.setExaminationDate(parseDate(rs.getString("examination_date")));
        exam.setType(rs.getString("type"));
        exam.setDiagnosis(rs.getString("diagnosis"));
        exam.setFindings(rs.getString("findings"));
        exam.setTherapy(rs.getString("therapy"));
        exam.setCreatedAt(parseDateTime(rs.getString("created_at")));
        return exam;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.matches("-?\\d+")) return new java.sql.Date(Long.parseLong(value)).toLocalDate();
        return LocalDate.parse(value);
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) return null;
        return Timestamp.valueOf(value).toLocalDateTime();
    }
}
