package com.clinic.dao;

import com.clinic.db.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CityDao {
    private final DatabaseManager databaseManager;

    public CityDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<String> findAll() throws SQLException {
        String sql = "SELECT city_name FROM cities ORDER BY city_name";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<String> cities = new ArrayList<>();
            while (resultSet.next()) {
                cities.add(resultSet.getString("city_name"));
            }
            return cities;
        }
    }

    public void add(String cityName) throws SQLException {
        String sql = "INSERT OR IGNORE INTO cities(city_name) VALUES (?)";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, cityName.trim());
            statement.executeUpdate();
        }
    }

    public void rename(String oldName, String newName) throws SQLException {
        String sql = "UPDATE cities SET city_name = ? WHERE city_name = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newName.trim());
            statement.setString(2, oldName);
            statement.executeUpdate();
        }
    }

    public void delete(String cityName) throws SQLException {
        String sql = "DELETE FROM cities WHERE city_name = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, cityName);
            statement.executeUpdate();
        }
    }
}
