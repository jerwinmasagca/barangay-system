package com.barangay.utils;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * CAPTCHA Generator
 * Generates simple image-based CAPTCHA with distorted text
 */
public class CaptchaGenerator {
    
    private String captchaText;
    private BufferedImage captchaImage;
    private final Random random;
    
    // CAPTCHA configuration
    private static final int WIDTH = 200;
    private static final int HEIGHT = 60;
    private static final int TEXT_LENGTH = 6;
    
    // Characters to use (excluding ambiguous ones: 0, O, 1, I, l)
    private static final String CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";
    
    // Color palette for text
    private static final Color[] TEXT_COLORS = {
        new Color(0, 100, 200),
        new Color(200, 0, 100),
        new Color(0, 150, 0),
        new Color(150, 0, 150),
        new Color(200, 100, 0)
    };
    
    public CaptchaGenerator() {
        this.random = new Random();
        regenerate();
    }
    
    /**
     * Generate new CAPTCHA text and image
     */
    public void regenerate() {
        this.captchaText = generateCaptchaText();
        this.captchaImage = generateCaptchaImage(captchaText);
    }
    
    /**
     * Generate random CAPTCHA text
     */
    private String generateCaptchaText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < TEXT_LENGTH; i++) {
            int index = random.nextInt(CHARACTERS.length());
            text.append(CHARACTERS.charAt(index));
        }
        return text.toString();
    }
    
    /**
     * Generate CAPTCHA image with distorted text
     */
    private BufferedImage generateCaptchaImage(String text) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        
        // Enable anti-aliasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Background
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);
        
        // Add noise (random dots)
        for (int i = 0; i < 50; i++) {
            g2d.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), 100));
            int x = random.nextInt(WIDTH);
            int y = random.nextInt(HEIGHT);
            g2d.fillOval(x, y, 2, 2);
        }
        
        // Add distortion lines
        for (int i = 0; i < 3; i++) {
            g2d.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), 80));
            g2d.setStroke(new BasicStroke(1.5f));
            
            int x1 = random.nextInt(WIDTH);
            int y1 = random.nextInt(HEIGHT);
            int x2 = random.nextInt(WIDTH);
            int y2 = random.nextInt(HEIGHT);
            
            // Draw curved line
            int ctrlX = (x1 + x2) / 2 + random.nextInt(40) - 20;
            int ctrlY = (y1 + y2) / 2 + random.nextInt(40) - 20;
            
            g2d.drawLine(x1, y1, ctrlX, ctrlY);
            g2d.drawLine(ctrlX, ctrlY, x2, y2);
        }
        
        // Draw text with distortion
        Font[] fonts = {
            new Font("Arial", Font.BOLD, 32),
            new Font("Courier New", Font.BOLD, 32),
            new Font("Georgia", Font.BOLD, 32),
            new Font("Times New Roman", Font.BOLD, 32)
        };
        
        int charWidth = WIDTH / TEXT_LENGTH;
        
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            
            // Random font
            Font font = fonts[random.nextInt(fonts.length)];
            g2d.setFont(font);
            
            // Random color
            g2d.setColor(TEXT_COLORS[random.nextInt(TEXT_COLORS.length)]);
            
            // Calculate position with some randomness
            int x = charWidth * i + random.nextInt(10) + 10;
            int y = HEIGHT / 2 + random.nextInt(10) + 5;
            
            // Apply rotation
            AffineTransform originalTransform = g2d.getTransform();
            double angle = (random.nextDouble() - 0.5) * 0.5; // -15 to +15 degrees
            g2d.rotate(angle, x, y);
            
            // Draw character
            g2d.drawString(String.valueOf(c), x, y);
            
            // Restore transform
            g2d.setTransform(originalTransform);
        }
        
        // Add more noise on top
        for (int i = 0; i < 30; i++) {
            g2d.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), 50));
            int x = random.nextInt(WIDTH);
            int y = random.nextInt(HEIGHT);
            g2d.drawLine(x, y, x + random.nextInt(3), y + random.nextInt(3));
        }
        
        g2d.dispose();
        return image;
    }
    
    /**
     * Get the current CAPTCHA text
     */
    public String getCaptchaText() {
        return captchaText;
    }
    
    /**
     * Get the current CAPTCHA image
     */
    public BufferedImage getCaptchaImage() {
        return captchaImage;
    }
    
    /**
     * Validate user input against CAPTCHA text (case-insensitive)
     */
    public boolean validate(String userInput) {
        if (userInput == null || captchaText == null) {
            return false;
        }
        return captchaText.equalsIgnoreCase(userInput.trim());
    }
}
