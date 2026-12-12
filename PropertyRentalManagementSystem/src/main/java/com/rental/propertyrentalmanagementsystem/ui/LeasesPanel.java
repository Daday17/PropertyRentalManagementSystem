/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package com.rental.propertyrentalmanagementsystem.ui;

import com.rental.propertyrentalmanagementsystem.db.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Hynes Alimoren
 */
public class LeasesPanel extends javax.swing.JPanel {

    private static class ComboItem {
        private final int id;
        private final String label;

        public ComboItem(int id, String label) {
            this.id = id;
            this.label = label;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private Integer selectedLeaseId = null;
    private final List<ComboItem> unitItems = new ArrayList<>();
    private final List<ComboItem> tenantItems = new ArrayList<>();

    /**
     * Creates new form LeasesPanel
     */
    public LeasesPanel() {
        initComponents();
        cmbStatus.setModel(new DefaultComboBoxModel<>(new String[]{"ACTIVE", "ENDED", "CANCELLED"}));
        setupTable();
        loadDropdowns();
        hookCrudAndTable();
        setupSearchListener();
        loadLeases("");
    }

    private void setupTable() {
        tblLeases.setModel(new DefaultTableModel(
                new Object[][]{},
                new String[]{"ID", "Unit", "Tenant", "Start Date", "End Date", "Monthly Rent", "Status"}
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
    }

    public void loadDropdowns() {
        unitItems.clear();
        tenantItems.clear();

        DefaultComboBoxModel unitModel = new DefaultComboBoxModel();
        DefaultComboBoxModel tenantModel = new DefaultComboBoxModel();

        String unitSql = "SELECT unit_id, unit_code FROM units ORDER BY unit_code ASC";
        String tenantSql = "SELECT tenant_id, full_name FROM tenants ORDER BY full_name ASC";

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement psUnit = conn.prepareStatement(unitSql);
                 ResultSet rsUnit = psUnit.executeQuery()) {
                while (rsUnit.next()) {
                    ComboItem item = new ComboItem(rsUnit.getInt("unit_id"), rsUnit.getString("unit_code"));
                    unitItems.add(item);
                    unitModel.addElement(item);
                }
            }

            try (PreparedStatement psTenant = conn.prepareStatement(tenantSql);
                 ResultSet rsTenant = psTenant.executeQuery()) {
                while (rsTenant.next()) {
                    ComboItem item = new ComboItem(rsTenant.getInt("tenant_id"), rsTenant.getString("full_name"));
                    tenantItems.add(item);
                    tenantModel.addElement(item);
                }
            }

            cmbUnit.setModel(unitModel);
            cmbTenant.setModel(tenantModel);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading units or tenants: " + ex.getMessage());
        }
    }

    private void selectComboByLabel(javax.swing.JComboBox combo, String targetLabel) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object rawItem = combo.getItemAt(i);
            if (rawItem != null && rawItem.toString().equalsIgnoreCase(targetLabel)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void hookCrudAndTable() {
        btnAdd.addActionListener(e -> addLease());
        btnUpdate.addActionListener(e -> updateLease());
        btnDelete.addActionListener(e -> deleteLease());
        btnClear.addActionListener(e -> clearForm());

        tblLeases.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tblLeases.getSelectedRow();
                if (row >= 0) {
                    selectedLeaseId = Integer.parseInt(tblLeases.getValueAt(row, 0).toString());
                    selectComboByLabel(cmbUnit, String.valueOf(tblLeases.getValueAt(row, 1)));
                    selectComboByLabel(cmbTenant, String.valueOf(tblLeases.getValueAt(row, 2)));
                    txtStartDate.setText(String.valueOf(tblLeases.getValueAt(row, 3)));
                    txtEndDate.setText(String.valueOf(tblLeases.getValueAt(row, 4)));
                    txtMonthlyRent.setText(String.valueOf(tblLeases.getValueAt(row, 5)));
                    cmbStatus.setSelectedItem(String.valueOf(tblLeases.getValueAt(row, 6)));
                }
            }
        });
    }

    private void setupSearchListener() {
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadLeases(txtSearch.getText().trim());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadLeases(txtSearch.getText().trim());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadLeases(txtSearch.getText().trim());
            }
        });
    }

    public void loadLeases(String searchQuery) {
        DefaultTableModel model = (DefaultTableModel) tblLeases.getModel();
        model.setRowCount(0);

        String sql = "SELECT l.lease_id, u.unit_code, t.full_name, l.start_date, l.end_date, l.monthly_rent, l.status " +
                     "FROM leases l " +
                     "JOIN units u ON l.unit_id = u.unit_id " +
                     "JOIN tenants t ON l.tenant_id = t.tenant_id " +
                     "WHERE u.unit_code LIKE ? OR t.full_name LIKE ? OR l.status LIKE ? " +
                     "ORDER BY l.lease_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String wildcard = "%" + searchQuery + "%";
            pstmt.setString(1, wildcard);
            pstmt.setString(2, wildcard);
            pstmt.setString(3, wildcard);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("lease_id"),
                        rs.getString("unit_code"),
                        rs.getString("full_name"),
                        rs.getDate("start_date"),
                        rs.getDate("end_date"),
                        rs.getBigDecimal("monthly_rent"),
                        rs.getString("status")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading leases: " + ex.getMessage());
        }
    }

    private boolean hasOverlappingLease(Connection conn, int unitId, Date startDate, Date endDate, Integer excludeLeaseId)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM leases " +
                "WHERE unit_id = ? AND status = 'ACTIVE' " +
                "AND start_date <= ? AND end_date >= ?"
        );
        if (excludeLeaseId != null) {
            sql.append(" AND lease_id <> ?");
        }

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, unitId);
            ps.setDate(2, endDate);
            ps.setDate(3, startDate);
            if (excludeLeaseId != null) {
                ps.setInt(4, excludeLeaseId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private String getUnitStatus(Connection conn, int unitId) throws SQLException {
        String sql = "SELECT status FROM units WHERE unit_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, unitId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("status") : null;
            }
        }
    }

    private void syncUnitStatus(Connection conn, int unitId) throws SQLException {
        String checkActiveSql = "SELECT COUNT(*) FROM leases WHERE unit_id = ? AND status = 'ACTIVE'";
        boolean hasActive = false;
        try (PreparedStatement ps = conn.prepareStatement(checkActiveSql)) {
            ps.setInt(1, unitId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    hasActive = rs.getInt(1) > 0;
                }
            }
        }

        String nextStatus = hasActive ? "OCCUPIED" : "VACANT";
        String updateUnitSql = "UPDATE units SET status = ? WHERE unit_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateUnitSql)) {
            ps.setString(1, nextStatus);
            ps.setInt(2, unitId);
            ps.executeUpdate();
        }
    }

    private void addLease() {
        ComboItem selectedUnit = (ComboItem) cmbUnit.getSelectedItem();
        ComboItem selectedTenant = (ComboItem) cmbTenant.getSelectedItem();
        String startStr = txtStartDate.getText().trim();
        String endStr = txtEndDate.getText().trim();
        String rentStr = txtMonthlyRent.getText().trim();
        String status = String.valueOf(cmbStatus.getSelectedItem());

        if (selectedUnit == null || selectedTenant == null) {
            JOptionPane.showMessageDialog(this, "Please select both a Unit and a Tenant.");
            return;
        }
        if (startStr.isEmpty() || endStr.isEmpty() || rentStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Start Date, End Date, and Monthly Rent are required.");
            return;
        }

        Connection conn = null;
        try {
            Date startDate = Date.valueOf(startStr);
            Date endDate = Date.valueOf(endStr);
            BigDecimal monthlyRent = new BigDecimal(rentStr);

            if (endDate.before(startDate)) {
                JOptionPane.showMessageDialog(this, "End Date cannot be before Start Date.");
                return;
            }
            if (monthlyRent.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Monthly Rent must be greater than zero.");
                return;
            }

            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            if ("ACTIVE".equalsIgnoreCase(status)) {
                String currentUnitStatus = getUnitStatus(conn, selectedUnit.getId());
                if ("OCCUPIED".equalsIgnoreCase(currentUnitStatus)) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(this, "This unit is currently OCCUPIED.");
                    return;
                }
                if (hasOverlappingLease(conn, selectedUnit.getId(), startDate, endDate, null)) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(this, "Lease dates overlap with an existing ACTIVE lease for this unit.");
                    return;
                }
            }

            String sql = "INSERT INTO leases (unit_id, tenant_id, start_date, end_date, monthly_rent, status) " +
                         "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, selectedUnit.getId());
                pstmt.setInt(2, selectedTenant.getId());
                pstmt.setDate(3, startDate);
                pstmt.setDate(4, endDate);
                pstmt.setBigDecimal(5, monthlyRent);
                pstmt.setString(6, status);
                pstmt.executeUpdate();
            }

            syncUnitStatus(conn, selectedUnit.getId());
            conn.commit();

            JOptionPane.showMessageDialog(this, "Lease added successfully!");
            clearForm();
            loadLeases("");
        } catch (IllegalArgumentException ex) {
            rollbackQuietly(conn);
            JOptionPane.showMessageDialog(this, "Check date format (YYYY-MM-DD) and numeric Monthly Rent.");
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            JOptionPane.showMessageDialog(this, "Error adding lease: " + ex.getMessage());
        } finally {
            closeQuietly(conn);
        }
    }

    private void updateLease() {
        if (selectedLeaseId == null) {
            JOptionPane.showMessageDialog(this, "Select a lease from the table first.");
            return;
        }

        ComboItem selectedUnit = (ComboItem) cmbUnit.getSelectedItem();
        ComboItem selectedTenant = (ComboItem) cmbTenant.getSelectedItem();
        String startStr = txtStartDate.getText().trim();
        String endStr = txtEndDate.getText().trim();
        String rentStr = txtMonthlyRent.getText().trim();
        String status = String.valueOf(cmbStatus.getSelectedItem());

        if (selectedUnit == null || selectedTenant == null) {
            JOptionPane.showMessageDialog(this, "Please select both a Unit and a Tenant.");
            return;
        }
        if (startStr.isEmpty() || endStr.isEmpty() || rentStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Start Date, End Date, and Monthly Rent are required.");
            return;
        }

        Connection conn = null;
        try {
            Date startDate = Date.valueOf(startStr);
            Date endDate = Date.valueOf(endStr);
            BigDecimal monthlyRent = new BigDecimal(rentStr);

            if (endDate.before(startDate)) {
                JOptionPane.showMessageDialog(this, "End Date cannot be before Start Date.");
                return;
            }
            if (monthlyRent.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Monthly Rent must be greater than zero.");
                return;
            }

            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int previousUnitId = selectedUnit.getId();
            try (PreparedStatement psPrev = conn.prepareStatement("SELECT unit_id FROM leases WHERE lease_id = ?")) {
                psPrev.setInt(1, selectedLeaseId);
                try (ResultSet rsPrev = psPrev.executeQuery()) {
                    if (rsPrev.next()) {
                        previousUnitId = rsPrev.getInt("unit_id");
                    }
                }
            }

            if ("ACTIVE".equalsIgnoreCase(status)
                    && hasOverlappingLease(conn, selectedUnit.getId(), startDate, endDate, selectedLeaseId)) {
                conn.rollback();
                JOptionPane.showMessageDialog(this, "Updated lease dates overlap with another ACTIVE lease for this unit.");
                return;
            }

            String sql = "UPDATE leases SET unit_id = ?, tenant_id = ?, start_date = ?, end_date = ?, monthly_rent = ?, status = ? " +
                         "WHERE lease_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, selectedUnit.getId());
                pstmt.setInt(2, selectedTenant.getId());
                pstmt.setDate(3, startDate);
                pstmt.setDate(4, endDate);
                pstmt.setBigDecimal(5, monthlyRent);
                pstmt.setString(6, status);
                pstmt.setInt(7, selectedLeaseId);
                pstmt.executeUpdate();
            }

            syncUnitStatus(conn, selectedUnit.getId());
            if (previousUnitId != selectedUnit.getId()) {
                syncUnitStatus(conn, previousUnitId);
            }

            conn.commit();

            JOptionPane.showMessageDialog(this, "Lease updated successfully!");
            clearForm();
            loadLeases("");
        } catch (IllegalArgumentException ex) {
            rollbackQuietly(conn);
            JOptionPane.showMessageDialog(this, "Check date format (YYYY-MM-DD) and numeric Monthly Rent.");
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            JOptionPane.showMessageDialog(this, "Error updating lease: " + ex.getMessage());
        } finally {
            closeQuietly(conn);
        }
    }

    private void deleteLease() {
        if (selectedLeaseId == null) {
            JOptionPane.showMessageDialog(this, "Select a lease from the table first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this lease?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            Connection conn = null;
            try {
                conn = DatabaseConnection.getConnection();
                conn.setAutoCommit(false);

                Integer unitId = null;
                try (PreparedStatement psUnit = conn.prepareStatement("SELECT unit_id FROM leases WHERE lease_id = ?")) {
                    psUnit.setInt(1, selectedLeaseId);
                    try (ResultSet rs = psUnit.executeQuery()) {
                        if (rs.next()) {
                            unitId = rs.getInt("unit_id");
                        }
                    }
                }

                try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM leases WHERE lease_id = ?")) {
                    pstmt.setInt(1, selectedLeaseId);
                    pstmt.executeUpdate();
                }

                if (unitId != null) {
                    syncUnitStatus(conn, unitId);
                }

                conn.commit();
                JOptionPane.showMessageDialog(this, "Lease deleted.");
                clearForm();
                loadLeases("");
            } catch (SQLException ex) {
                rollbackQuietly(conn);
                JOptionPane.showMessageDialog(this, "Error deleting lease: " + ex.getMessage());
            } finally {
                closeQuietly(conn);
            }
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private void clearForm() {
        selectedLeaseId = null;
        tblLeases.clearSelection();
        if (cmbUnit.getItemCount() > 0) {
            cmbUnit.setSelectedIndex(0);
        }
        if (cmbTenant.getItemCount() > 0) {
            cmbTenant.setSelectedIndex(0);
        }
        txtStartDate.setText("");
        txtEndDate.setText("");
        txtMonthlyRent.setText("");
        if (cmbStatus.getItemCount() > 0) {
            cmbStatus.setSelectedIndex(0);
        }
        txtSearch.setText("");
    }
    
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblLeases = new javax.swing.JTable();
        jLabel7 = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        btnAdd = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        cmbTenant = new javax.swing.JComboBox<>();
        txtStartDate = new javax.swing.JTextField();
        txtEndDate = new javax.swing.JTextField();
        txtMonthlyRent = new javax.swing.JTextField();
        cmbStatus = new javax.swing.JComboBox<>();
        cmbUnit = new javax.swing.JComboBox<>();

        setBackground(new java.awt.Color(218, 215, 205));

        jPanel1.setBackground(new java.awt.Color(92, 118, 80));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setText("= = = = = = = = M a n a g i n g   L e a s e s = = = = = = ");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(155, 155, 155)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 494, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(179, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(14, Short.MAX_VALUE)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        tblLeases.setBackground(new java.awt.Color(143, 153, 132));
        tblLeases.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Unit", "Tenant", "Start Date", "End Date", "Monthly Rent", "Status"
            }
        ));
        jScrollPane1.setViewportView(tblLeases);

        jLabel7.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(143, 153, 132));
        jLabel7.setText("Search:");

        txtSearch.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        txtSearch.addActionListener(this::txtSearchActionPerformed);

        jLabel2.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(143, 153, 132));
        jLabel2.setText("Unit:");

        jLabel3.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(143, 153, 132));
        jLabel3.setText("Tenant: ");

        jLabel4.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(143, 153, 132));
        jLabel4.setText("Start Date: ");

        jLabel5.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(143, 153, 132));
        jLabel5.setText("End Date: ");

        jLabel6.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(143, 153, 132));
        jLabel6.setText("Monthy Rent:");

        jLabel8.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(143, 153, 132));
        jLabel8.setText("Status:");

        btnAdd.setBackground(new java.awt.Color(143, 153, 132));
        btnAdd.setFont(new java.awt.Font("Times New Roman", 3, 14)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("Add");
        btnAdd.addActionListener(this::btnAddActionPerformed);

        btnUpdate.setBackground(new java.awt.Color(143, 153, 132));
        btnUpdate.setFont(new java.awt.Font("Times New Roman", 3, 14)); // NOI18N
        btnUpdate.setForeground(new java.awt.Color(255, 255, 255));
        btnUpdate.setText("Update");

        btnClear.setBackground(new java.awt.Color(143, 153, 132));
        btnClear.setFont(new java.awt.Font("Times New Roman", 3, 14)); // NOI18N
        btnClear.setForeground(new java.awt.Color(255, 255, 255));
        btnClear.setText("Clear");

        btnDelete.setBackground(new java.awt.Color(143, 153, 132));
        btnDelete.setFont(new java.awt.Font("Times New Roman", 3, 14)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(255, 255, 255));
        btnDelete.setText("Delete");

        cmbTenant.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Active", "Ended", "Cancelled" }));

        cmbUnit.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 629, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addComponent(jLabel5)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(txtEndDate))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel4)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel2))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(cmbUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 193, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(cmbTenant, javax.swing.GroupLayout.PREFERRED_SIZE, 193, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addGap(26, 26, 26)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel6)
                            .addComponent(jLabel8))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtMonthlyRent)
                            .addComponent(cmbStatus, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnAdd)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnUpdate)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnClear)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLabel7)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 210, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(98, 98, 98))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(38, 38, 38)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(cmbUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(11, 11, 11)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbTenant, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtStartDate))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(24, 24, 24)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtMonthlyRent, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 206, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(31, 31, 31))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnAddActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JComboBox<String> cmbTenant;
    private javax.swing.JComboBox<String> cmbUnit;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblLeases;
    private javax.swing.JTextField txtEndDate;
    private javax.swing.JTextField txtMonthlyRent;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtStartDate;
    // End of variables declaration//GEN-END:variables
}
