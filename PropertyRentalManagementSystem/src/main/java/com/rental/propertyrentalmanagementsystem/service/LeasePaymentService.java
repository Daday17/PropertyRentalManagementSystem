package com.rental.propertyrentalmanagementsystem.service;

import com.rental.propertyrentalmanagementsystem.db.DatabaseConnection;
import com.rental.propertyrentalmanagementsystem.model.Lease;
import com.rental.propertyrentalmanagementsystem.model.RentPayment;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class LeasePaymentService {

    public boolean createLease(Lease lease) {
        String insertLeaseSql = "INSERT INTO leases (unit_id, tenant_id, start_date, end_date, monthly_rent, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String updateUnitSql = "UPDATE units SET status = 'OCCUPIED' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement leaseStmt = conn.prepareStatement(insertLeaseSql);
                 PreparedStatement unitStmt = conn.prepareStatement(updateUnitSql)) {

                leaseStmt.setInt(1, lease.getUnitId());
                leaseStmt.setInt(2, lease.getTenantId());
                leaseStmt.setDate(3, lease.getStartDate() != null ? Date.valueOf(lease.getStartDate()) : null);
                leaseStmt.setDate(4, lease.getEndDate() != null ? Date.valueOf(lease.getEndDate()) : null);
                leaseStmt.setBigDecimal(5, lease.getMonthlyRent());
                leaseStmt.setString(6, lease.getStatus());
                leaseStmt.executeUpdate();

                unitStmt.setInt(1, lease.getUnitId());
                unitStmt.executeUpdate();

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                System.err.println("Error creating lease: " + ex.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            System.err.println("Database connection error in createLease: " + ex.getMessage());
            return false;
        }
    }

    public boolean recordPayment(RentPayment payment) {
        String sql = "INSERT INTO rent_payments (lease_id, amount_paid, payment_date, payment_method, reference_number, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, payment.getLeaseId());
            stmt.setBigDecimal(2, payment.getAmountPaid());
            stmt.setDate(3, payment.getPaymentDate() != null ? Date.valueOf(payment.getPaymentDate()) : null);
            stmt.setString(4, payment.getPaymentMethod());
            stmt.setString(5, payment.getReferenceNumber());
            stmt.setString(6, payment.getNotes());

            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            System.err.println("Error recording payment: " + ex.getMessage());
            return false;
        }
    }
}