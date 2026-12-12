/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package com.rental.propertyrentalmanagementsystem.ui;

import com.rental.propertyrentalmanagementsystem.db.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;



/**
 *
 * @author Hynes Alimoren
 */
public class UnitsPanel extends javax.swing.JPanel {

    private final DefaultComboBoxModel<PropertyItem> propertyModel = new DefaultComboBoxModel<>();
    private Integer selectedUnitId = null;

    /**
     * Creates new form UnitsPanel
     */
    public UnitsPanel() {
        initComponents();
        cmbProperty.setModel((DefaultComboBoxModel) propertyModel);
        hookCrudAndTable();
        setupSearchListener();
        loadProperties();
        loadUnits("");
    }

    private void hookCrudAndTable() {
        btnUpdate.addActionListener(e -> updateUnit());
        btnDelete.addActionListener(e -> deleteUnit());
        btnClear.addActionListener(e -> clearForm());

        tblUnits.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblUnits.getSelectedRow() != -1) {
                int row = tblUnits.getSelectedRow();
                selectedUnitId = Integer.parseInt(String.valueOf(tblUnits.getValueAt(row, 0)));
                String propName = String.valueOf(tblUnits.getValueAt(row, 1));
                String rent = String.valueOf(tblUnits.getValueAt(row, 2));
                String status = String.valueOf(tblUnits.getValueAt(row, 3));

                txtMonthlyRent.setText(rent);
                cmbStatus.setSelectedItem(status);
                selectPropertyByName(propName);
                loadUnitNumberById(selectedUnitId);
            }
        });
    }

    private void selectPropertyByName(String propName) {
        for (int i = 0; i < propertyModel.getSize(); i++) {
            PropertyItem item = propertyModel.getElementAt(i);
            if (item != null && item.getName().equalsIgnoreCase(propName)) {
                cmbProperty.setSelectedIndex(i);
                return;
            }
        }
    }

    private void loadUnitNumberById(int unitId) {
    String sql = "SELECT unit_code FROM units WHERE unit_id = ?";
    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {
        pstmt.setInt(1, unitId);
        try (ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                txtUnitNumber.setText(rs.getString("unit_code"));
            }
        }
    } catch (SQLException ex) {
        JOptionPane.showMessageDialog(this, "Error loading unit code: " + ex.getMessage());
    }
}

    public void loadProperties() {
        propertyModel.removeAllElements();
        String sql = "SELECT property_id, property_name FROM properties ORDER BY property_name ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                propertyModel.addElement(new PropertyItem(
                        rs.getInt("property_id"),
                        rs.getString("property_name")
                ));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading properties: " + ex.getMessage());
        }
    }

    public void loadUnits(String searchQuery) {
    DefaultTableModel model = (DefaultTableModel) tblUnits.getModel();
    model.setRowCount(0);

    String sql = "SELECT u.unit_id, p.property_name, u.unit_code, u.monthly_rent, u.status " +
                 "FROM units u " +
                 "JOIN properties p ON u.property_id = p.property_id " +
                 "WHERE u.unit_code LIKE ? OR p.property_name LIKE ? OR u.status LIKE ? " +
                 "ORDER BY u.unit_id DESC";

    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        String wildcard = "%" + searchQuery + "%";
        pstmt.setString(1, wildcard);
        pstmt.setString(2, wildcard);
        pstmt.setString(3, wildcard);

        try (ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("unit_id"),
                    rs.getString("property_name"),
                    rs.getDouble("monthly_rent"),
                    rs.getString("status")
                });
            }
        }
    } catch (SQLException ex) {
        JOptionPane.showMessageDialog(this, "Error loading units: " + ex.getMessage());
    }
}

    private void setupSearchListener() {
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadUnits(txtSearch.getText().trim());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadUnits(txtSearch.getText().trim());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadUnits(txtSearch.getText().trim());
            }
        });
    }

    private void addUnit() {
        PropertyItem selectedProperty = (PropertyItem) cmbProperty.getSelectedItem();
        String unitNum = txtUnitNumber.getText().trim();
        String rentText = txtMonthlyRent.getText().trim();
        String status = String.valueOf(cmbStatus.getSelectedItem());

        if (selectedProperty == null || unitNum.isEmpty() || rentText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a property and fill in Unit No. and Monthly Rent.");
            return;
        }

        try {
            double rent = Double.parseDouble(rentText);
            String sql = "INSERT INTO units (property_id, unit_code, monthly_rent, status) VALUES (?, ?, ?, ?)";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, selectedProperty.getId());
                pstmt.setString(2, unitNum);
                pstmt.setDouble(3, rent);
                pstmt.setString(4, status);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Unit added successfully!");
                clearForm();
                loadUnits("");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Monthly Rent must be a valid number.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error adding unit: " + ex.getMessage());
        }
    }

    private void updateUnit() {
        if (selectedUnitId == null) {
            JOptionPane.showMessageDialog(this, "Select a unit from the table first.");
            return;
        }

        PropertyItem selectedProperty = (PropertyItem) cmbProperty.getSelectedItem();
        String unitNum = txtUnitNumber.getText().trim();
        String rentText = txtMonthlyRent.getText().trim();
        String status = String.valueOf(cmbStatus.getSelectedItem());

        if (selectedProperty == null || unitNum.isEmpty() || rentText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
            return;
        }

        try {
            double rent = Double.parseDouble(rentText);
            String sql = "UPDATE units SET property_id = ?, unit_code = ?, monthly_rent = ?, status = ? WHERE unit_id = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, selectedProperty.getId());
                pstmt.setString(2, unitNum);
                pstmt.setDouble(3, rent);
                pstmt.setString(4, status);
                pstmt.setInt(5, selectedUnitId);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Unit updated successfully!");
                clearForm();
                loadUnits("");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Monthly Rent must be a valid number.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error updating unit: " + ex.getMessage());
        }
    }

    private void deleteUnit() {
        if (selectedUnitId == null) {
            JOptionPane.showMessageDialog(this, "Select a unit from the table first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this unit?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            String sql = "DELETE FROM units WHERE unit_id = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, selectedUnitId);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Unit deleted.");
                clearForm();
                loadUnits("");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Cannot delete unit (it may be linked to other records): " + ex.getMessage());
            }
        }
    }

    private void clearForm() {
        selectedUnitId = null;
        tblUnits.clearSelection();
        if (propertyModel.getSize() > 0) {
            cmbProperty.setSelectedIndex(0);
        }
        txtUnitNumber.setText("");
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
        pnlManageUnit = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        cmbProperty = new javax.swing.JComboBox<>();
        txtUnitNumber = new javax.swing.JTextField();
        txtMonthlyRent = new javax.swing.JTextField();
        cmbStatus = new javax.swing.JComboBox<>();
        btnAdd = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        jLabel6 = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblUnits = new javax.swing.JTable();

        setBackground(new java.awt.Color(218, 215, 205));

        jPanel1.setBackground(new java.awt.Color(92, 118, 80));

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 49, Short.MAX_VALUE)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setText("M A N A G I N G     U N I T S - - - - - - - - - - - - - - - - - - - - - -");

        pnlManageUnit.setBackground(new java.awt.Color(218, 215, 205));

        jLabel2.setFont(new java.awt.Font("Tw Cen MT Condensed", 1, 18)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(92, 118, 80));
        jLabel2.setText("Unit no. : ");

        jLabel3.setFont(new java.awt.Font("Tw Cen MT Condensed", 1, 18)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(92, 118, 80));
        jLabel3.setText("Property:");

        jLabel4.setFont(new java.awt.Font("Tw Cen MT Condensed", 1, 18)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(92, 118, 80));
        jLabel4.setText("Monthly Rent:");

        jLabel5.setFont(new java.awt.Font("Tw Cen MT Condensed", 1, 18)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(92, 118, 80));
        jLabel5.setText("Status:");

        cmbProperty.setBackground(new java.awt.Color(143, 153, 132));
        cmbProperty.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        cmbProperty.setForeground(new java.awt.Color(255, 255, 255));
        cmbProperty.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        txtUnitNumber.setBackground(new java.awt.Color(143, 153, 132));
        txtUnitNumber.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        txtUnitNumber.setForeground(new java.awt.Color(255, 255, 255));
        txtUnitNumber.addActionListener(this::txtUnitNumberActionPerformed);

        txtMonthlyRent.setBackground(new java.awt.Color(143, 153, 132));
        txtMonthlyRent.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        txtMonthlyRent.setForeground(new java.awt.Color(255, 255, 255));

        cmbStatus.setBackground(new java.awt.Color(143, 153, 132));
        cmbStatus.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        cmbStatus.setForeground(new java.awt.Color(255, 255, 255));
        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "VACANT", "Occupied", "Maintenance", " " }));

        btnAdd.setBackground(new java.awt.Color(143, 153, 132));
        btnAdd.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("Add");
        btnAdd.addActionListener(this::btnAddActionPerformed);

        btnUpdate.setBackground(new java.awt.Color(143, 153, 132));
        btnUpdate.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        btnUpdate.setForeground(new java.awt.Color(255, 255, 255));
        btnUpdate.setText("Update");

        btnDelete.setBackground(new java.awt.Color(143, 153, 132));
        btnDelete.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(255, 255, 255));
        btnDelete.setText("Delete");

        btnClear.setBackground(new java.awt.Color(143, 153, 132));
        btnClear.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        btnClear.setForeground(new java.awt.Color(255, 255, 255));
        btnClear.setText("Clear");

        jLabel6.setFont(new java.awt.Font("Tw Cen MT Condensed", 1, 18)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(92, 118, 80));
        jLabel6.setText("Unit Details - - - - - - - - - - - - ");

        javax.swing.GroupLayout pnlManageUnitLayout = new javax.swing.GroupLayout(pnlManageUnit);
        pnlManageUnit.setLayout(pnlManageUnitLayout);
        pnlManageUnitLayout.setHorizontalGroup(
            pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlManageUnitLayout.createSequentialGroup()
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlManageUnitLayout.createSequentialGroup()
                        .addGap(26, 26, 26)
                        .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(pnlManageUnitLayout.createSequentialGroup()
                            .addGap(30, 30, 30)
                            .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 54, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(18, 18, 18)
                            .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(pnlManageUnitLayout.createSequentialGroup()
                                    .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 116, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(0, 0, Short.MAX_VALUE))
                                .addComponent(txtMonthlyRent)))
                        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlManageUnitLayout.createSequentialGroup()
                            .addGap(18, 18, 18)
                            .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 178, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGroup(pnlManageUnitLayout.createSequentialGroup()
                                    .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGap(36, 36, 36)
                                    .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(cmbProperty, 0, 116, Short.MAX_VALUE)
                                        .addComponent(txtUnitNumber)))))))
                .addGap(39, 39, 39))
        );
        pnlManageUnitLayout.setVerticalGroup(
            pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlManageUnitLayout.createSequentialGroup()
                .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbProperty, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtUnitNumber, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtMonthlyRent, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(26, 26, 26)
                .addGroup(pnlManageUnitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlManageUnitLayout.createSequentialGroup()
                        .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(pnlManageUnitLayout.createSequentialGroup()
                        .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(20, Short.MAX_VALUE))
        );

        jPanel2.setBackground(new java.awt.Color(143, 153, 132));

        jLabel7.setFont(new java.awt.Font("Tahoma", 1, 18)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(255, 255, 255));
        jLabel7.setText(" S E A R C H:");

        txtSearch.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(92, 98, 73));

        tblUnits.setFont(new java.awt.Font("Tahoma", 0, 14)); // NOI18N
        tblUnits.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "ID", "Property", "Monthly Rent", "Status"
            }
        ));
        jScrollPane1.setViewportView(tblUnits);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(21, 21, 21)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 412, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 125, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 253, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(17, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(33, 33, 33)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7))
                .addGap(35, 35, 35)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 314, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(21, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 737, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(pnlManageUnit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 54, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(75, 75, 75)
                        .addComponent(pnlManageUnit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(18, 18, 18)
                        .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(46, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void txtUnitNumberActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUnitNumberActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUnitNumberActionPerformed

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        addUnit();
    }//GEN-LAST:event_btnAddActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbProperty;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JPanel pnlManageUnit;
    private javax.swing.JTable tblUnits;
    private javax.swing.JTextField txtMonthlyRent;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtUnitNumber;
    // End of variables declaration//GEN-END:variables
}
class PropertyItem {
    private final int id;
    private final String name;

    public PropertyItem(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}