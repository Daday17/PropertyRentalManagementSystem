package com.rental.propertyrentalmanagementsystem.service;

import com.rental.propertyrentalmanagementsystem.db.DatabaseConnection;
import com.rental.propertyrentalmanagementsystem.model.Property;
import com.rental.propertyrentalmanagementsystem.model.Unit;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PropertyService {

    public List<Property> getAllProperties() {
        List<Property> properties = new ArrayList<>();
        String sql = "SELECT * FROM properties ORDER BY property_id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Property p = new Property();
                p.setId(rs.getInt("property_id"));
                p.setName(rs.getString("name"));
                p.setAddress(rs.getString("address"));
                p.setPropertyType(rs.getString("property_type"));
                p.setDescription(rs.getString("description"));
                p.setActive(rs.getBoolean("is_active"));
                properties.add(p);
            }
        } catch (SQLException ex) {
            System.err.println("Error loading properties: " + ex.getMessage());
        }

        return properties;
    }

    public List<Unit> getAvailableUnitsByProperty(int propertyId) {
        List<Unit> units = new ArrayList<>();
        String sql = "SELECT * FROM units WHERE property_id = ? AND status = 'AVAILABLE' ORDER BY unit_number";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, propertyId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Unit u = new Unit();
                    u.setId(rs.getInt("unit_id"));
                    u.setPropertyId(rs.getInt("property_id"));
                    u.setUnitNumber(rs.getString("unit_number"));
                    u.setMonthlyRent(rs.getBigDecimal("monthly_rent"));
                    u.setStatus(rs.getString("status"));
                    units.add(u);
                }
            }
        } catch (SQLException ex) {
            System.err.println("Error loading available units: " + ex.getMessage());
        }

        return units;
    }
}