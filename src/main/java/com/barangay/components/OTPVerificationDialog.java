package com.barangay.components;

import com.barangay.utils.OTPService;
import com.barangay.utils.EmailService;
import com.barangay.utils.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * OTP Verification Dialog for Two-Factor Authentication
 * Modern, rounded design matching the LoginPage aesthetic
 */
public class OTPVerificationDialog extends JDialog {
    
    private JTextField otpField;
    private JButton verifyButton;
    private JButton resendButton;
    private JLabel timerLabel;
    private JLabel messageLabel;
    private Timer countdownTimer;
    private int remainingSeconds;
    private boolean verified = false;
    private String userEmail;
    
    public OTPVerificationDialog(Frame parent, String email) {
        super(parent, "Two-Factor Authentication", true);
        this.userEmail = email;
        this.remainingSeconds = 300; // 5 minutes
        
        initComponents();
        startCountdown();
        
        setSize(500, 450);
        setLocationRelativeTo(parent);
        setResizable(false);
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);
        
        // Main panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(new EmptyBorder(30, 40, 30, 40));
        
        // Icon/Title
        JLabel titleLabel = new JLabel("Enter Verification Code");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        
        mainPanel.add(Box.createVerticalStrut(10));
        
        // Subtitle
        JLabel subtitleLabel = new JLabel("<html><div style='text-align: center;'>We've sent a 6-digit code to<br><b>" + userEmail + "</b></div></html>");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(128, 128, 128));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        mainPanel.add(subtitleLabel);
        
        mainPanel.add(Box.createVerticalStrut(25));
        
        // OTP Input Field
        JPanel otpPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        otpPanel.setBackground(Color.WHITE);
        
        otpField = new JTextField(10);
        otpField.setFont(new Font("Monospace", Font.BOLD, 24));
        otpField.setHorizontalAlignment(JTextField.CENTER);
        otpField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 2, true),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        
        // Only allow numbers and limit to 6 digits
        otpField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) || otpField.getText().length() >= 6) {
                    e.consume();
                }
            }
            
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && otpField.getText().length() == 6) {
                    verifyOTP();
                }
            }
        });
        
        otpPanel.add(otpField);
        mainPanel.add(otpPanel);
        
        mainPanel.add(Box.createVerticalStrut(15));
        
        // Timer Label
        timerLabel = new JLabel("Code expires in: 5:00");
        timerLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        timerLabel.setForeground(Color.decode("#2F8A9F"));
        timerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(timerLabel);
        
        mainPanel.add(Box.createVerticalStrut(20));
        
        // Message Label (for errors)
        messageLabel = new JLabel(" ");
        messageLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        messageLabel.setForeground(Color.RED);
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(messageLabel);
        
        mainPanel.add(Box.createVerticalStrut(10));
        
        // Verify Button
        verifyButton = createRoundedButton("Verify Code");
        verifyButton.setBackground(Color.decode("#2F8A9F"));
        verifyButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        verifyButton.addActionListener(e -> verifyOTP());
        UIHelper.addButtonHoverEffect(verifyButton, Color.decode("#2F8A9F"), new Color(37, 118, 139));
        mainPanel.add(verifyButton);
        
        mainPanel.add(Box.createVerticalStrut(15));
        
        // Resend Button
        resendButton = createRoundedButton("Resend Code");
        resendButton.setBackground(new Color(100, 100, 100));
        resendButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        resendButton.addActionListener(e -> resendOTP());
        UIHelper.addButtonHoverEffect(resendButton, new Color(100, 100, 100), new Color(80, 80, 80));
        mainPanel.add(resendButton);
        
        add(mainPanel, BorderLayout.CENTER);
        
        // Focus on OTP field
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                otpField.requestFocusInWindow();
            }
        });
    }
    
    private JButton createRoundedButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g2);
                g2.dispose();
            }
        };
        
        button.setPreferredSize(new Dimension(300, 45));
        button.setMaximumSize(new Dimension(300, 45));
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        return button;
    }
    
    private void startCountdown() {
        countdownTimer = new Timer(1000, e -> {
            remainingSeconds--;
            
            int minutes = remainingSeconds / 60;
            int seconds = remainingSeconds % 60;
            timerLabel.setText(String.format("Code expires in: %d:%02d", minutes, seconds));
            
            if (remainingSeconds <= 60) {
                timerLabel.setForeground(Color.RED);
            }
            
            if (remainingSeconds <= 0) {
                countdownTimer.stop();
                timerLabel.setText("Code expired");
                verifyButton.setEnabled(false);
                messageLabel.setText("Code has expired. Please request a new one.");
            }
        });
        countdownTimer.start();
    }
    
    private void verifyOTP() {
        String enteredOTP = otpField.getText().trim();
        
        if (enteredOTP.length() != 6) {
            messageLabel.setText("Please enter a 6-digit code");
            otpField.requestFocusInWindow();
            return;
        }
        
        // Disable button during verification
        verifyButton.setEnabled(false);
        verifyButton.setText("Verifying...");
        
        // Verify OTP
        OTPService otpService = OTPService.getInstance();
        boolean isValid = otpService.verifyOTP(userEmail, enteredOTP);
        
        if (isValid) {
            verified = true;
            countdownTimer.stop();
            
            // Show success message briefly
            messageLabel.setForeground(new Color(0, 150, 0));
            messageLabel.setText("✓ Verification successful!");
            
            // Close dialog after short delay
            Timer closeTimer = new Timer(500, e -> dispose());
            closeTimer.setRepeats(false);
            closeTimer.start();
        } else {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText("Invalid code. Please try again.");
            verifyButton.setEnabled(true);
            verifyButton.setText("Verify Code");
            otpField.setText("");
            otpField.requestFocusInWindow();
        }
    }
    
    private void resendOTP() {
        resendButton.setEnabled(false);
        resendButton.setText("Sending...");
        messageLabel.setText(" ");
        
        // Generate and send new OTP in background
        new SwingWorker<Boolean, Void>() {
            private String errorMessage = "";
            
            @Override
            protected Boolean doInBackground() {
                try {
                    OTPService otpService = OTPService.getInstance();
                    EmailService emailService = EmailService.getInstance();
                    
                    // Generate new OTP
                    String newOTP = otpService.generateOTP(userEmail);
                    
                    // Send email
                    emailService.sendOTPEmail(userEmail, newOTP);
                    
                    return true;
                } catch (Exception ex) {
                    errorMessage = ex.getMessage();
                    return false;
                }
            }
            
            @Override
            protected void done() {
                try {
                    boolean success = get();
                    
                    if (success) {
                        messageLabel.setForeground(new Color(0, 150, 0));
                        messageLabel.setText("✓ New code sent to your email");
                        
                        // Reset timer
                        remainingSeconds = 300;
                        timerLabel.setForeground(Color.decode("#2F8A9F"));
                        countdownTimer.restart();
                        verifyButton.setEnabled(true);
                        
                        // Clear OTP field
                        otpField.setText("");
                        otpField.requestFocusInWindow();
                    } else {
                        messageLabel.setForeground(Color.RED);
                        messageLabel.setText("Failed to send code: " + errorMessage);
                    }
                    
                    resendButton.setEnabled(true);
                    resendButton.setText("Resend Code");
                } catch (Exception ex) {
                    resendButton.setEnabled(true);
                    resendButton.setText("Resend Code");
                }
            }
        }.execute();
    }
    
    public boolean isVerified() {
        return verified;
    }
    
    @Override
    public void dispose() {
        if (countdownTimer != null) {
            countdownTimer.stop();
        }
        super.dispose();
    }
}
