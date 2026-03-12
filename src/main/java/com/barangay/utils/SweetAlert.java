package com.barangay.utils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * A modern, SweetAlert-inspired dialog for Java Swing with smooth animations.
 */
public class SweetAlert extends JDialog {
    
    public enum Type {
        SUCCESS(new Color(40, 167, 69)),
        ERROR(new Color(220, 53, 69)),
        WARNING(new Color(255, 193, 7)),
        INFO(new Color(23, 162, 184));

        final Color color;
        Type(Color color) {
            this.color = color;
        }
    }

    private float scale = 0.7f; // Starting scale for animation
    private float opacity = 0.0f;
    private final Timer animationTimer;

    private SweetAlert(Frame parent, String title, String message, Type type) {
        super(parent, true);
        setUndecorated(true);
        setLayout(new BorderLayout());
        setBackground(new Color(0, 0, 0, 0));

        // Main Panel with custom painting for animation scaling
        JPanel mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                
                // Pop animation transform
                int centerX = getWidth() / 2;
                int centerY = getHeight() / 2;
                g2.translate(centerX, centerY);
                g2.scale(scale, scale);
                g2.translate(-centerX, -centerY);
                
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                
                // Add soft shadow border
                g2.setColor(new Color(0, 0, 0, 30));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 30, 30);
                
                g2.dispose();
            }
        };
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(35, 45, 35, 45));
        mainPanel.setOpaque(false);

        // 1. Vector Icon (Drawn using Graphics2D to avoid font issues)
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(type.color);
                g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                
                int padding = 4;
                int size = getWidth() - (padding * 2);
                
                // Draw circle
                g2.drawOval(padding, padding, size, size);
                
                // Draw Icon Detail
                if (type == Type.SUCCESS) {
                    // Checkmark
                    g2.drawLine(size/3 + padding, size/2 + padding, size/2 + padding, size*2/3 + padding);
                    g2.drawLine(size/2 + padding, size*2/3 + padding, size*2/3 + padding, size/3 + padding);
                } else if (type == Type.ERROR) {
                    // X
                    g2.drawLine(size/3 + padding, size/3 + padding, size*2/3 + padding, size*2/3 + padding);
                    g2.drawLine(size*2/3 + padding, size/3 + padding, size/3 + padding, size*2/3 + padding);
                } else if (type == Type.WARNING) {
                    // !
                    g2.drawLine(size/2 + padding, size/4 + padding, size/2 + padding, size*3/5 + padding);
                    g2.fillOval(size/2 + padding - 2, size*3/4 + padding - 2, 5, 5);
                }
                g2.dispose();
            }
        };
        iconPanel.setPreferredSize(new Dimension(80, 80));
        iconPanel.setMaximumSize(new Dimension(80, 80));
        iconPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconPanel.setOpaque(false);

        // 2. Text Content
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(new Color(40, 40, 40));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel messageLabel = new JLabel("<html><center>" + message + "</center></html>");
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        messageLabel.setForeground(new Color(110, 110, 110));
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        messageLabel.setMaximumSize(new Dimension(320, 150));

        // 3. Confirm Button
        JButton confirmBtn = new JButton("OK");
        confirmBtn.setBackground(type.color);
        confirmBtn.setForeground(Color.WHITE);
        confirmBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        confirmBtn.setFocusPainted(false);
        confirmBtn.setBorderPainted(false);
        confirmBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        confirmBtn.setPreferredSize(new Dimension(120, 45));
        confirmBtn.setMaximumSize(new Dimension(120, 45));
        confirmBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        confirmBtn.addActionListener(e -> dispose());

        // Assembly
        mainPanel.add(iconPanel);
        mainPanel.add(Box.createVerticalStrut(20));
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(12));
        mainPanel.add(messageLabel);
        mainPanel.add(Box.createVerticalStrut(30));
        mainPanel.add(confirmBtn);

        add(mainPanel);
        pack();
        setLocationRelativeTo(parent);
        
        // Animation Timer
        animationTimer = new Timer(10, e -> {
            boolean done = true;
            if (scale < 1.0f) {
                scale += 0.05f;
                if (scale > 1.0f) scale = 1.0f;
                done = false;
            }
            mainPanel.repaint();
            if (done) ((Timer)e.getSource()).stop();
        });
        
        // Shape override only works for non-animated, here we use a simple transparent background
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 30, 30));
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            scale = 0.8f;
            animationTimer.start();
        }
        super.setVisible(b);
    }

    public static void showSuccess(Frame parent, String title, String message) {
        new SweetAlert(parent, title, message, Type.SUCCESS).setVisible(true);
    }

    public static void showError(Frame parent, String title, String message) {
        new SweetAlert(parent, title, message, Type.ERROR).setVisible(true);
    }
    
    public static void showWarning(Frame parent, String title, String message) {
        new SweetAlert(parent, title, message, Type.WARNING).setVisible(true);
    }
}
