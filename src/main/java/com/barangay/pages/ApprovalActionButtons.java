package com.barangay.pages;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/**
 * Approval Action Button Renderer for Admin Announcements Table
 */
class ApprovalActionRenderer extends JPanel implements TableCellRenderer {
    private JButton approveButton;
    private JButton rejectButton;
    private JButton infoButton;
    
    public ApprovalActionRenderer() {
        setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
        setOpaque(true);
        
        approveButton = createActionButton("✓", new Color(40, 167, 69));
        rejectButton = createActionButton("✗", new Color(220, 53, 69));
        infoButton = createActionButton("ℹ", new Color(23, 162, 184));
        
        add(approveButton);
        add(rejectButton);
        add(infoButton);
    }
    
    private JButton createActionButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(35, 35));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        return button;
    }
    
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                 boolean isSelected, boolean hasFocus,
                                                 int row, int column) {
        setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 248, 250));
        
        // Hide approve button if already approved
        String status = table.getValueAt(row, 1).toString();
        approveButton.setVisible(!status.equals("Approved"));
        
        return this;
    }
}

/**
 * Approval Action Button Editor for Admin Announcements Table
 */
class ApprovalActionEditor extends DefaultCellEditor {
    private JPanel panel;
    
    public ApprovalActionEditor(JCheckBox checkBox) {
        super(checkBox);
        
        panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        
        JButton approveButton = createActionButton("✓", new Color(40, 167, 69));
        JButton rejectButton = createActionButton("✗", new Color(220, 53, 69));
        JButton infoButton = createActionButton("ℹ", new Color(23, 162, 184));
        
        approveButton.addActionListener(e -> {
            JOptionPane.showMessageDialog(panel, "Approve functionality will be implemented here.");
            fireEditingStopped();
        });
        
        rejectButton.addActionListener(e -> {
            JOptionPane.showMessageDialog(panel, "Reject functionality will be implemented here.");
            fireEditingStopped();
        });
        
        infoButton.addActionListener(e -> {
            JOptionPane.showMessageDialog(panel, "Info functionality will be implemented here.");
            fireEditingStopped();
        });
        
        panel.add(approveButton);
        panel.add(rejectButton);
        panel.add(infoButton);
    }
    
    private JButton createActionButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(35, 35));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
        }
    
    @Override
    public Component getTableCellEditorComponent(JTable table, Object value,
                                                boolean isSelected, int row, int column) {
        return panel;
    }
    
    @Override
    public Object getCellEditorValue() {
        return "";
    }
}
