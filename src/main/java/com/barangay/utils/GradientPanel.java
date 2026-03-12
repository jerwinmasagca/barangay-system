package com.barangay.utils;

import javax.swing.*;
import java.awt.*;

/**
 * Custom JPanel with solid white background
 * (Previously GradientPanel, now updated to solid white per user request)
 */
public class GradientPanel extends JPanel {
    
    public GradientPanel() {
        setBackground(Color.WHITE);
        setOpaque(true);
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // Custom painting removed to keep background solid white
    }
}
