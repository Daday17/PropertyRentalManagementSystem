package com.rental.propertyrentalmanagementsystem.service;

import com.rental.propertyrentalmanagementsystem.db.DatabaseConnection;
import com.rental.propertyrentalmanagementsystem.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {

    public User authenticate(String username, String passwordInput) {
        String sql = "SELECT * FROM users WHERE username = ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("user_id"));
                    user.setUsername(rs.getString("username"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setFullName(rs.getString("full_name"));
                    user.setRole(rs.getString("role"));
                    user.setActive(rs.getBoolean("is_active"));

                    if (!user.isActive()) {
                        return null;
                    }

                    // Replace with BCrypt/password verification when hashing is wired up
                    if (passwordInput != null && passwordInput.equals(user.getPasswordHash())) {
                        return user;
                    }
                }
            }
        } catch (SQLException ex) {
            System.err.println("Authentication error: " + ex.getMessage());
        }

        return null;
    }
}