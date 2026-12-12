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
public class TransactionPanel extends javax.swing.JPanel {
    
    /**
     * Creates new form TransactionPanel
     */
    private static class LeaseItem {
        private final int leaseId;
        private final String label;

        public LeaseItem(int leaseId, String label) {
            this.leaseId = leaseId;
            this.label = label;
        }

        public int getLeaseId() {
            return leaseId;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private Integer selectedPaymentId = null;
    private final List<LeaseItem> leaseItems = new ArrayList<>();
    
    public TransactionPanel() {
        initComponents();
        cmbPaymentMethod.setModel(new DefaultComboBoxModel<>(
                new String[]{"CASH", "GCASH", "BANK TRANSFER"}
        ));
        setupTable();
        loadLeasesDropdown();
        hookCrudAndTable();
        setupSearchListener();
        loadTransactions("");
    }
    
    private void setupTable() {
        tblTransaction.setModel(new DefaultTableModel(
                new Object[][]{},
                new String[]{"ID", "Payment Date", "Amount Paid", "Method", "Notes"}
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
    }

    public void loadLeasesDropdown() {
        leaseItems.clear();
        DefaultComboBoxModel leaseModel = new DefaultComboBoxModel();

        String sql = "SELECT l.lease_id, u.unit_code, t.full_name, l.status " +
                     "FROM leases l " +
                     "JOIN units u ON l.unit_id = u.unit_id " +
                     "JOIN tenants t ON l.tenant_id = t.tenant_id " +
                     "ORDER BY l.lease_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("lease_id");
                String label = "#" + id + " - " + rs.getString("unit_code") + " (" + rs.getString("full_name") + ")";
                LeaseItem item = new LeaseItem(id, label);
                leaseItems.add(item);
                leaseModel.addElement(item);
            }

            cmbLease.setModel(leaseModel);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading leases: " + ex.getMessage());
        }
    }

    private void hookCrudAndTable() {
        btnAdd.addActionListener(e -> addTransaction());
        btnUpdate.addActionListener(e -> updateTransaction());
        btnDelete.addActionListener(e -> deleteTransaction());
        btnClear.addActionListener(e -> clearForm());

        tblTransaction.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tblTransaction.getSelectedRow();
                if (row >= 0) {
                    selectedPaymentId = Integer.parseInt(tblTransaction.getValueAt(row, 0).toString());
                    txtPaymentDate.setText(String.valueOf(tblTransaction.getValueAt(row, 1)));
                    txtAmountPaid.setText(String.valueOf(tblTransaction.getValueAt(row, 2)));
                    cmbPaymentMethod.setSelectedItem(String.valueOf(tblTransaction.getValueAt(row, 3)));
                    Object notesVal = tblTransaction.getValueAt(row, 4);
                    txtNotes.setText(notesVal != null ? notesVal.toString() : "");
                }
            }
        });
    }

    private void setupSearchListener() {
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadTransactions(txtSearch.getText().trim());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadTransactions(txtSearch.getText().trim());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadTransactions(txtSearch.getText().trim());
            }
        });
    }

    public void loadTransactions(String searchQuery) {
        DefaultTableModel model = (DefaultTableModel) tblTransaction.getModel();
        model.setRowCount(0);

        String sql = "SELECT rp.payment_id, rp.lease_id, rp.payment_date, rp.amount_paid, rp.payment_method, rp.notes, " +
                     "u.unit_code, t.full_name " +
                     "FROM rent_payments rp " +
                     "JOIN leases l ON rp.lease_id = l.lease_id " +
                     "JOIN units u ON l.unit_id = u.unit_id " +
                     "JOIN tenants t ON l.tenant_id = t.tenant_id " +
                     "WHERE CAST(rp.payment_id AS CHAR) LIKE ? OR CAST(rp.lease_id AS CHAR) LIKE ? " +
                     "OR rp.payment_method LIKE ? OR IFNULL(rp.notes, '') LIKE ? " +
                     "OR u.unit_code LIKE ? OR t.full_name LIKE ? " +
                     "ORDER BY rp.payment_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String wildcard = "%" + searchQuery + "%";
            for (int i = 1; i <= 6; i++) {
                pstmt.setString(i, wildcard);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("payment_id"),
                        rs.getDate("payment_date"),
                        rs.getBigDecimal("amount_paid"),
                        rs.getString("payment_method"),
                        rs.getString("notes")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading transactions: " + ex.getMessage());
        }
    }

    private void addTransaction() {
        Object rawLease = cmbLease.getSelectedItem();
        String dateStr = txtPaymentDate.getText().trim();
        String amountStr = txtAmountPaid.getText().trim();
        String method = String.valueOf(cmbPaymentMethod.getSelectedItem());
        String notes = txtNotes.getText().trim();

        if (!(rawLease instanceof LeaseItem)) {
            JOptionPane.showMessageDialog(this, "Please select a valid Lease.");
            return;
        }
        if (dateStr.isEmpty() || amountStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Payment Date and Amount Paid are required.");
            return;
        }

        try {
            int leaseId = ((LeaseItem) rawLease).getLeaseId();
            Date paymentDate = Date.valueOf(dateStr);
            BigDecimal amountPaid = new BigDecimal(amountStr);

            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Amount Paid must be greater than zero.");
                return;
            }

            String sql = "INSERT INTO rent_payments (lease_id, payment_date, amount_paid, payment_method, notes) " +
                         "VALUES (?, ?, ?, ?, ?)";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, leaseId);
                pstmt.setDate(2, paymentDate);
                pstmt.setBigDecimal(3, amountPaid);
                pstmt.setString(4, method);
                pstmt.setString(5, notes.isEmpty() ? null : notes);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Transaction recorded successfully!");
                clearForm();
                loadTransactions("");
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Check date format (YYYY-MM-DD) and numeric Amount Paid.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error saving transaction: " + ex.getMessage());
        }
    }

    private void updateTransaction() {
        if (selectedPaymentId == null) {
            JOptionPane.showMessageDialog(this, "Select a transaction from the table first.");
            return;
        }

        Object rawLease = cmbLease.getSelectedItem();
        String dateStr = txtPaymentDate.getText().trim();
        String amountStr = txtAmountPaid.getText().trim();
        String method = String.valueOf(cmbPaymentMethod.getSelectedItem());
        String notes = txtNotes.getText().trim();

        if (!(rawLease instanceof LeaseItem)) {
            JOptionPane.showMessageDialog(this, "Please select a valid Lease.");
            return;
        }
        if (dateStr.isEmpty() || amountStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Payment Date and Amount Paid are required.");
            return;
        }

        try {
            int leaseId = ((LeaseItem) rawLease).getLeaseId();
            Date paymentDate = Date.valueOf(dateStr);
            BigDecimal amountPaid = new BigDecimal(amountStr);

            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Amount Paid must be greater than zero.");
                return;
            }

            String sql = "UPDATE rent_payments SET lease_id = ?, payment_date = ?, amount_paid = ?, payment_method = ?, notes = ? " +
                         "WHERE payment_id = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, leaseId);
                pstmt.setDate(2, paymentDate);
                pstmt.setBigDecimal(3, amountPaid);
                pstmt.setString(4, method);
                pstmt.setString(5, notes.isEmpty() ? null : notes);
                pstmt.setInt(6, selectedPaymentId);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Transaction updated successfully!");
                clearForm();
                loadTransactions("");
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Check date format (YYYY-MM-DD) and numeric Amount Paid.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error updating transaction: " + ex.getMessage());
        }
    }

    private void deleteTransaction() {
        if (selectedPaymentId == null) {
            JOptionPane.showMessageDialog(this, "Select a transaction from the table first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this transaction?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            String sql = "DELETE FROM rent_payments WHERE payment_id = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, selectedPaymentId);
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Transaction deleted.");
                clearForm();
                loadTransactions("");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting transaction: " + ex.getMessage());
            }
        }
    }

    private void clearForm() {
        selectedPaymentId = null;
        tblTransaction.clearSelection();
        if (cmbLease.getItemCount() > 0) {
            cmbLease.setSelectedIndex(0);
        }
        txtPaymentDate.setText("");
        txtAmountPaid.setText("");
        if (cmbPaymentMethod.getItemCount() > 0) {
            cmbPaymentMethod.setSelectedIndex(0);
        }
        txtNotes.setText("");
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

        btnAdd = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblTransaction = new javax.swing.JTable();
        txtSearch = new javax.swing.JTextField();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        txtPaymentDate = new javax.swing.JTextField();
        txtAmountPaid = new javax.swing.JTextField();
        cmbPaymentMethod = new javax.swing.JComboBox<>();
        txtNotes = new javax.swing.JTextField();
        cmbLease = new javax.swing.JComboBox<>();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jPanel3 = new javax.swing.JPanel();

        setBackground(new java.awt.Color(218, 215, 205));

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

        tblTransaction.setBackground(new java.awt.Color(143, 153, 132));
        tblTransaction.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "ID", "Payment Date", "Amount Paid", "Method", "Notes"
            }
        ));
        jScrollPane1.setViewportView(tblTransaction);

        txtSearch.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        txtSearch.addActionListener(this::txtSearchActionPerformed);

        jLabel7.setFont(new java.awt.Font("Tahoma", 3, 14)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(255, 255, 255));
        jLabel7.setText("Search:");

        jLabel8.setFont(new java.awt.Font("Tahoma", 3, 14)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(255, 255, 255));
        jLabel8.setText("Payment Details - - - - - - - - - - - - - ");

        jLabel9.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(255, 255, 255));
        jLabel9.setText("Lease: ");

        jLabel10.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(255, 255, 255));
        jLabel10.setText("Payment Date:");

        jLabel11.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(255, 255, 255));
        jLabel11.setText("Amount Paid:");

        jLabel12.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(255, 255, 255));
        jLabel12.setText("Payment Method:");

        jLabel13.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(255, 255, 255));
        jLabel13.setText("Notes:");

        txtPaymentDate.setBackground(new java.awt.Color(143, 153, 132));
        txtPaymentDate.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        txtPaymentDate.setForeground(new java.awt.Color(255, 255, 255));

        txtAmountPaid.setBackground(new java.awt.Color(143, 153, 132));
        txtAmountPaid.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        txtAmountPaid.setForeground(new java.awt.Color(255, 255, 255));

        cmbPaymentMethod.setBackground(new java.awt.Color(143, 153, 132));
        cmbPaymentMethod.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        cmbPaymentMethod.setForeground(new java.awt.Color(255, 255, 255));
        cmbPaymentMethod.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "CASH", "GCASH", "BANK TRANSFER", " " }));

        txtNotes.setBackground(new java.awt.Color(143, 153, 132));
        txtNotes.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        txtNotes.setForeground(new java.awt.Color(255, 255, 255));
        txtNotes.addActionListener(this::txtNotesActionPerformed);

        cmbLease.setBackground(new java.awt.Color(143, 153, 132));
        cmbLease.setFont(new java.awt.Font("Times New Roman", 1, 12)); // NOI18N
        cmbLease.setForeground(new java.awt.Color(255, 255, 255));
        cmbLease.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jPanel1.setBackground(new java.awt.Color(143, 153, 132));

        jLabel1.setBackground(new java.awt.Color(255, 255, 255));
        jLabel1.setFont(new java.awt.Font("Segoe UI", 3, 18)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setText("= = = = = = = = M a n a g i n g   T r a n s a c t i o n = = = = = = ");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel1)
                .addGap(145, 145, 145))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(18, Short.MAX_VALUE))
        );

        jPanel3.setBackground(new java.awt.Color(143, 153, 132));

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 63, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 7, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 272, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                    .addComponent(jLabel9, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                    .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE))
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED))
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabel11)
                                                .addGap(50, 50, 50)))
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(cmbLease, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(txtAmountPaid)
                                            .addComponent(txtPaymentDate)))
                                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                        .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(cmbPaymentMethod, 0, 169, Short.MAX_VALUE))
                                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                        .addComponent(jLabel13, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtNotes)))
                                .addGap(18, 18, 18))))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnAdd)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnUpdate)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnClear)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel7)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 437, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(43, 43, 43))
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7, javax.swing.GroupLayout.DEFAULT_SIZE, 35, Short.MAX_VALUE)
                    .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel8, javax.swing.GroupLayout.DEFAULT_SIZE, 91, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, 29, Short.MAX_VALUE)
                            .addComponent(cmbLease, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, 29, Short.MAX_VALUE)
                            .addComponent(txtPaymentDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, 29, Short.MAX_VALUE)
                            .addComponent(txtAmountPaid, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, 29, Short.MAX_VALUE)
                            .addComponent(cmbPaymentMethod, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtNotes)
                            .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 20, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                .addGap(46, 46, 46)
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnAddActionPerformed

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtSearchActionPerformed

    private void txtNotesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtNotesActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtNotesActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbLease;
    private javax.swing.JComboBox<String> cmbPaymentMethod;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblTransaction;
    private javax.swing.JTextField txtAmountPaid;
    private javax.swing.JTextField txtNotes;
    private javax.swing.JTextField txtPaymentDate;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
