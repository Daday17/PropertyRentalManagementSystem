package com.rental.propertyrentalmanagementsystem;

import com.rental.propertyrentalmanagementsystem.ui.LoginFrame;
import javax.swing.SwingUtilities;

public class PropertyRentalManagementSystem {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}