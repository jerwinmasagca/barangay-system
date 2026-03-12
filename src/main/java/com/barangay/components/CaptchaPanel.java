package com.barangay.components;

import com.barangay.utils.CaptchaGenerator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;

/**
 * CAPTCHA Panel Component
 * Displays CAPTCHA image with input field and refresh button
 */
public class CaptchaPanel extends JPanel {
    
    private CaptchaGenerator captchaGenerator;
    private JPanel imagePanel;
    private JTextField captchaInput;
    private JButton refreshButton;
    
    public CaptchaPanel() {
        captchaGenerator = new CaptchaGenerator();
        
        setLayout(new BorderLayout(10, 10));
        setOpaque(false);
        
        // Top panel: CAPTCHA label
        JLabel captchaLabel = new JLabel("Enter the code shown below:");
        captchaLabel.setFont(new Font("Arial", Font.BOLD, 12));
        captchaLabel.setForeground(new Color(60, 60, 60));
        add(captchaLabel, BorderLayout.NORTH);
        
        // Center panel: Image and refresh button
        JPanel centerPanel = new JPanel(new BorderLayout(5, 0));
        centerPanel.setOpaque(false);
        
        // CAPTCHA image panel
        imagePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw rounded background
                g2d.setColor(new Color(245, 245, 245));
                g2d.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                
                // Draw border
                g2d.setColor(new Color(200, 200, 200));
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                
                // Draw CAPTCHA image
                if (captchaGenerator.getCaptchaImage() != null) {
                    int x = (getWidth() - captchaGenerator.getCaptchaImage().getWidth()) / 2;
                    int y = (getHeight() - captchaGenerator.getCaptchaImage().getHeight()) / 2;
                    g2d.drawImage(captchaGenerator.getCaptchaImage(), x, y, null);
                }
                
                g2d.dispose();
            }
        };
        imagePanel.setPreferredSize(new Dimension(210, 70));
        imagePanel.setOpaque(false);
        centerPanel.add(imagePanel, BorderLayout.CENTER);
        
        // Refresh button
        refreshButton = new JButton("🔄");
        refreshButton.setPreferredSize(new Dimension(40, 70));
        refreshButton.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        refreshButton.setBackground(new Color(245, 144, 26));
        refreshButton.setForeground(Color.WHITE);
        refreshButton.setFocusPainted(false);
        refreshButton.setBorderPainted(false);
        refreshButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshButton.setToolTipText("Refresh CAPTCHA");
        
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshCaptcha();
            }
        });
        
        centerPanel.add(refreshButton, BorderLayout.EAST);
        add(centerPanel, BorderLayout.CENTER);
        
        // Bottom panel: Input field
        captchaInput = new RoundedTextField(15);
        captchaInput.setPreferredSize(new Dimension(250, 35));
        captchaInput.setFont(new Font("Arial", Font.PLAIN, 14));
        captchaInput.setHorizontalAlignment(JTextField.CENTER);
        
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        inputPanel.setOpaque(false);
        inputPanel.add(captchaInput);
        add(inputPanel, BorderLayout.SOUTH);
    }
    
    /**
     * Refresh CAPTCHA with new image and text
     */
    public void refreshCaptcha() {
        captchaGenerator.regenerate();
        captchaInput.setText("");
        imagePanel.repaint();
    }
    
    /**
     * Validate user input against CAPTCHA
     */
    public boolean validateCaptcha() {
        String userInput = captchaInput.getText();
        return captchaGenerator.validate(userInput);
    }
    
    /**
     * Get the CAPTCHA input text
     */
    public String getCaptchaInput() {
        return captchaInput.getText();
    }
    
    /**
     * Clear the input field
     */
    public void clearInput() {
        captchaInput.setText("");
    }
    
    // ===============================
    // Rounded TextField (matching login page style)
    // ===============================
    class RoundedTextField extends JTextField {
        private int arc;
        
        public RoundedTextField(int arc) {
            super();
            this.arc = arc;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            
            super.paintComponent(g2);
            g2.dispose();
        }
        
        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            g2.setColor(new Color(200, 200, 200));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
        }
    }
}
