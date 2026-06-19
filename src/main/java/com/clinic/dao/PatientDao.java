package com.clinic.dao;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Patient;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PatientDao {
    private final DatabaseManager databaseManager;

    public PatientDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Patient> search(PatientSearchCriteria criteria) throws SQLException {
        QueryParts query = buildSearchQuery(criteria, false);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(query.sql())) {
            bindParameters(statement, query.parameters());
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Patient> patients = new ArrayList<>();
                while (resultSet.next()) {
                    patients.add(map(resultSet));
                }
                return patients;
            }
        }
    }

    public int count(PatientSearchCriteria criteria) throws SQLException {
        QueryParts query = buildSearchQuery(criteria, true);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(query.sql())) {
            bindParameters(statement, query.parameters());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    public Patient insert(Patient patient) throws SQLException {
        String sql = """
                INSERT INTO patients (
                    first_name, last_name, birth_date, gender, jmbg, parent_name,
                    address, city, phone, mobile, email
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPatient(statement, patient);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    patient.setId(keys.getInt(1));
                }
            }
            return patient;
        }
    }

    public void update(Patient patient) throws SQLException {
        String sql = """
                UPDATE patients
                SET first_name = ?, last_name = ?, birth_date = ?, gender = ?, jmbg = ?,
                    parent_name = ?, address = ?, city = ?, phone = ?, mobile = ?, email = ?
                WHERE id = ?
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindPatient(statement, patient);
            statement.setInt(12, patient.getId());
            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM patients WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private QueryParts buildSearchQuery(PatientSearchCriteria criteria, boolean countOnly) {
        StringBuilder sql = new StringBuilder(countOnly
                ? "SELECT COUNT(*) FROM patients WHERE 1 = 1"
                : "SELECT * FROM patients WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();

        addEquals(sql, parameters, "id", criteria.getId());
        addLike(sql, parameters, "first_name", criteria.getFirstName());
        addLike(sql, parameters, "last_name", criteria.getLastName());
        addLike(sql, parameters, "city", criteria.getCity());
        addPhoneSearch(sql, parameters, criteria.getPhone());

        if (hasText(criteria.getBirthYear())) {
            sql.append(" AND strftime('%Y', CASE WHEN birth_date GLOB '[0-9]*' OR birth_date GLOB '-[0-9]*'");
            sql.append(" THEN datetime(CAST(birth_date AS INTEGER) / 1000, 'unixepoch')");
            sql.append(" ELSE birth_date END) = ?");
            parameters.add(criteria.getBirthYear().trim());
        }

        if (!countOnly) {
            int limit = criteria.getLimit();
            sql.append(" ORDER BY id DESC");
            if (limit > 0) {
                sql.append(" LIMIT ?");
                parameters.add(limit);
            }
        }

        return new QueryParts(sql.toString(), parameters);
    }

    private void addEquals(StringBuilder sql, List<Object> parameters, String column, String value) {
        if (hasText(value)) {
            sql.append(" AND ").append(column).append(" = ?");
            parameters.add(value.trim());
        }
    }

    private void addLike(StringBuilder sql, List<Object> parameters, String column, String value) {
        if (hasText(value)) {
            sql.append(" AND ").append(column).append(" LIKE ? COLLATE NOCASE");
            parameters.add("%" + value.trim() + "%");
        }
    }

    private void addPhoneSearch(StringBuilder sql, List<Object> parameters, String value) {
        if (hasText(value)) {
            sql.append(" AND (phone LIKE ? OR mobile LIKE ?)");
            String phone = "%" + value.trim() + "%";
            parameters.add(phone);
            parameters.add(phone);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private void bindParameters(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            statement.setObject(i + 1, parameters.get(i));
        }
    }

    private void bindPatient(PreparedStatement statement, Patient patient) throws SQLException {
        statement.setString(1, patient.getFirstName());
        statement.setString(2, patient.getLastName());
        if (patient.getBirthDate() == null) {
            statement.setNull(3, java.sql.Types.DATE);
        } else {
            statement.setDate(3, Date.valueOf(patient.getBirthDate()));
        }
        statement.setString(4, patient.getGender());
        statement.setString(5, emptyToNull(patient.getJmbg()));
        statement.setString(6, emptyToNull(patient.getParentName()));
        statement.setString(7, emptyToNull(patient.getAddress()));
        statement.setString(8, emptyToNull(patient.getCity()));
        statement.setString(9, emptyToNull(patient.getPhone()));
        statement.setString(10, emptyToNull(patient.getMobile()));
        statement.setString(11, emptyToNull(patient.getEmail()));
    }

    private String emptyToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private Patient map(ResultSet resultSet) throws SQLException {
        Patient patient = new Patient();
        patient.setId(resultSet.getInt("id"));
        patient.setFirstName(resultSet.getString("first_name"));
        patient.setLastName(resultSet.getString("last_name"));
        patient.setBirthDate(parseDate(resultSet.getString("birth_date")));
        patient.setGender(resultSet.getString("gender"));
        patient.setJmbg(resultSet.getString("jmbg"));
        patient.setParentName(resultSet.getString("parent_name"));
        patient.setAddress(resultSet.getString("address"));
        patient.setCity(resultSet.getString("city"));
        patient.setPhone(resultSet.getString("phone"));
        patient.setMobile(resultSet.getString("mobile"));
        patient.setEmail(resultSet.getString("email"));
        patient.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        return patient;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.matches("-?\\d+")) {
            return new java.sql.Date(Long.parseLong(value)).toLocalDate();
        }
        return LocalDate.parse(value);
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Timestamp.valueOf(value).toLocalDateTime();
    }

    private record QueryParts(String sql, List<Object> parameters) {
    }
}
