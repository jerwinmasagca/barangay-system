package com.barangay.utils;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * UI Helper Utility Class
 * Provides reusable functions for common UI operations
 */
public class UIHelper {
    
    /**
     * Validate login credentials
     * @param username Username to validate
     * @param password Password to validate
     * @return true if valid, false otherwise
     */
    public static boolean validateLogin(String username, String password) {
        return !username.isEmpty() && !password.isEmpty();
    }
    
    /**
     * Show error dialog
     * @param parent Parent component
     * @param title Dialog title
     * @param message Error message
     */
    public static void showErrorDialog(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }
    
    /**
     * Show success dialog
     * @param parent Parent component
     * @param title Dialog title
     * @param message Success message
     */
    public static void showSuccessDialog(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }
    
    /**
     * Show confirmation dialog
     * @param parent Parent component
     * @param title Dialog title
     * @param message Confirmation message
     * @return true if yes, false if no
     */
    public static int showConfirmDialog(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION);
    }
    
    /**
     * Add hover effect to button
     * @param button Button to add effect to
     * @param normalColor Normal background color
     * @param hoverColor Hover background color
     */
    public static void addButtonHoverEffect(JButton button, Color normalColor, Color hoverColor) {
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(hoverColor);
            }
            
            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(normalColor);
            }
        });
    }
    
    /**
     * Create a styled label
     * @param text Label text
     * @param fontSize Font size
     * @param isBold Is bold
     * @return Styled JLabel
     */
    public static JLabel createStyledLabel(String text, int fontSize, boolean isBold) {
        JLabel label = new JLabel(text);
        int fontStyle = isBold ? Font.BOLD : Font.PLAIN;
        label.setFont(new Font("Arial", fontStyle, fontSize));
        return label;
    }
    
    /**
     * Create a styled text field
     * @param width Width of field
     * @param height Height of field
     * @return Styled JTextField
     */
    public static JTextField createStyledTextField(int width, int height) {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(width, height));
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));
        return field;
    }
    
    /**
     * Create a styled button
     * @param text Button text
     * @param width Button width
     * @param height Button height
     * @param bgColor Background color
     * @return Styled JButton
     */
    public static JButton createStyledButton(String text, int width, int height, Color bgColor) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(width, height));
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }
    
    /**
     * Format a string to title case
     * @param text Text to format
     * @return Title case string
     */
    public static String toTitleCase(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1).toLowerCase();
    }
    
    /**
     * Create a table with data
     * @param columnNames Column names
     * @param data Table data
     * @return JTable
     */
    public static JTable createStyledTable(String[] columnNames, Object[][] data) {
        JTable table = new JTable(data, columnNames);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(30);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.setFont(new Font("Arial", Font.PLAIN, 12));
        return table;
    }

    /**
     * Safely load an Image from resources
     */
    public static Image loadIcon(Class<?> clazz, String path, int width, int height) {
        try {
            java.net.URL imgUrl = clazz.getResource(path);
            if (imgUrl != null) {
                return new ImageIcon(imgUrl).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
            } else {
                System.err.println("❌ RESOURCE MISSING: " + path);
                return new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            }
        } catch (Exception e) {
            System.err.println("❌ LOAD FAILED: " + path + " - " + e.getMessage());
            return new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        }
    }

    /**
     * Safely load an ImageIcon from resources
     */
    public static ImageIcon loadImageIcon(Class<?> clazz, String path, int width, int height) {
        return new ImageIcon(loadIcon(clazz, path, width, height));
    }
}
