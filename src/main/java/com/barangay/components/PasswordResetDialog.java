package com.barangay.components;

import com.barangay.utils.SupabaseAuth;
import com.barangay.utils.UIHelper;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;

/**
 * Password Reset Dialog
 * Handles the forgotten password flow: Email -> OTP -> New Password
 */
public class PasswordResetDialog extends JDialog {
    
    private enum State { ENTER_EMAIL, ENTER_OTP, SET_PASSWORD }
    private State currentState = State.ENTER_EMAIL;
    
    private JPanel contentPanel;
    private String userEmail;
    private String otpToken;
    
    private final Color CUSTOM_TEAL = new Color(47, 138, 159);
    private final Color LIGHT_BLUE = new Color(231, 243, 246);

    public PasswordResetDialog(Frame parent) {
        super(parent, "Reset Your Password", true);
        initComponents();
        setSize(450, 400);
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        contentPanel = new JPanel();
        contentPanel.setLayout(new CardLayout());
        contentPanel.setBackground(Color.WHITE);
        
        showEmailInput();
        
        add(contentPanel, BorderLayout.CENTER);
    }

    private void showEmailInput() {
        JPanel panel = createWizardPage("Forgot Password", "Enter your email to receive a recovery code.");
        
        JTextField emailField = createStyledTextField("Email Address");
        panel.add(emailField);
        panel.add(Box.createVerticalStrut(20));
        
        JButton nextBtn = createStyledButton("SEND CODE");
        nextBtn.addActionListener(e -> {
            String email = emailField.getText().trim();
            if (email.isEmpty()) return;
            
            nextBtn.setEnabled(false);
            nextBtn.setText("Sending...");
            
            new SwingWorker<Boolean, Void>() {
                private String msg = "";
                @Override
                protected Boolean doInBackground() throws Exception {
                    try {
                        SupabaseAuth.getInstance().resetPassword(email);
                        return true;
                    } catch (IOException ex) {
                        msg = ex.getMessage();
                        return false;
                    }
                }
                @Override
                protected void done() {
                    try {
                        if (get()) {
                            userEmail = email;
                            showOTPInput();
                        } else {
                            UIHelper.showErrorDialog(PasswordResetDialog.this, "Error", "Could not send code: " + msg);
                            nextBtn.setEnabled(true);
                            nextBtn.setText("SEND CODE");
                        }
                    } catch (Exception ex) {}
                }
            }.execute();
        });
        panel.add(nextBtn);
        
        switchPage(panel);
    }

    private void showOTPInput() {
        JPanel panel = createWizardPage("Verify Code", "Enter the 6-digit code sent to " + userEmail);
        
        JTextField otpField = createStyledTextField("6-digit Code");
        panel.add(otpField);
        panel.add(Box.createVerticalStrut(20));
        
        JButton verifyBtn = createStyledButton("VERIFY CODE");
        verifyBtn.addActionListener(e -> {
            String code = otpField.getText().trim();
            if (code.length() < 6) return;
            
            verifyBtn.setEnabled(false);
            verifyBtn.setText("Verifying...");
            
            new SwingWorker<Boolean, Void>() {
                private String msg = "";
                @Override
                protected Boolean doInBackground() throws Exception {
                    try {
                        SupabaseAuth.getInstance().verifyOtp(userEmail, code, "recovery");
                        return true;
                    } catch (IOException ex) {
                        msg = ex.getMessage();
                        return false;
                    }
                }
                @Override
                protected void done() {
                    try {
                        if (get()) {
                            otpToken = code;
                            showNewPasswordInput();
                        } else {
                            UIHelper.showErrorDialog(PasswordResetDialog.this, "Invalid Code", "Verification failed. Check your code and try again.");
                            verifyBtn.setEnabled(true);
                            verifyBtn.setText("VERIFY CODE");
                        }
                    } catch (Exception ex) {}
                }
            }.execute();
        });
        panel.add(verifyBtn);
        
        switchPage(panel);
    }

    private void showNewPasswordInput() {
        JPanel panel = createWizardPage("New Password", "Enter your new secure password.");
        
        JPasswordField passField = new JPasswordField();
        passField.setPreferredSize(new Dimension(300, 40));
        passField.setMaximumSize(new Dimension(300, 40));
        panel.add(passField);
        panel.add(Box.createVerticalStrut(10));
        
        JLabel hint = new JLabel("Confirm New Password");
        hint.setFont(new Font("Arial", Font.PLAIN, 12));
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(hint);
        
        JPasswordField confirmField = new JPasswordField();
        confirmField.setPreferredSize(new Dimension(300, 40));
        confirmField.setMaximumSize(new Dimension(300, 40));
        panel.add(confirmField);
        panel.add(Box.createVerticalStrut(20));
        
        JButton saveBtn = createStyledButton("RESET PASSWORD");
        saveBtn.addActionListener(e -> {
            String p1 = new String(passField.getPassword());
            String p2 = new String(confirmField.getPassword());
            
            if (p1.isEmpty()) return;
            if (!p1.equals(p2)) {
                UIHelper.showErrorDialog(this, "Mismatch", "Passwords do not match!");
                return;
            }
            
            saveBtn.setEnabled(false);
            saveBtn.setText("Updating...");
            
            new SwingWorker<Boolean, Void>() {
                private String msg = "";
                @Override
                protected Boolean doInBackground() throws Exception {
                    try {
                        SupabaseAuth.getInstance().changePassword(p1);
                        return true;
                    } catch (IOException ex) {
                        msg = ex.getMessage();
                        return false;
                    }
                }
                @Override
                protected void done() {
                    try {
                        if (get()) {
                            UIHelper.showSuccessDialog(PasswordResetDialog.this, "Success", "Your password has been reset! You can now log in.");
                            dispose();
                        } else {
                            UIHelper.showErrorDialog(PasswordResetDialog.this, "Error", "Failed to update: " + msg);
                            saveBtn.setEnabled(true);
                            saveBtn.setText("RESET PASSWORD");
                        }
                    } catch (Exception ex) {}
                }
            }.execute();
        });
        panel.add(saveBtn);
        
        switchPage(panel);
    }

    private JPanel createWizardPage(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));
        
        JLabel t = new JLabel(title);
        t.setFont(new Font("Arial", Font.BOLD, 22));
        t.setForeground(CUSTOM_TEAL);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(t);
        
        panel.add(Box.createVerticalStrut(10));
        
        JLabel s = new JLabel("<html><center>" + subtitle + "</center></html>");
        s.setFont(new Font("Arial", Font.PLAIN, 14));
        s.setForeground(Color.GRAY);
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(s);
        
        panel.add(Box.createVerticalStrut(25));
        
        return panel;
    }

    private JTextField createStyledTextField(String placeholder) {
        JTextField f = new JTextField();
        f.setPreferredSize(new Dimension(300, 40));
        f.setMaximumSize(new Dimension(300, 40));
        f.setFont(new Font("Arial", Font.PLAIN, 14));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return f;
    }

    private JButton createStyledButton(String text) {
        JButton b = new JButton(text);
        b.setPreferredSize(new Dimension(300, 45));
        b.setMaximumSize(new Dimension(300, 45));
        b.setBackground(CUSTOM_TEAL);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Arial", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        UIHelper.addButtonHoverEffect(b, CUSTOM_TEAL, CUSTOM_TEAL.darker());
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        return b;
    }

    private void switchPage(JPanel panel) {
        contentPanel.removeAll();
        contentPanel.add(panel);
        contentPanel.revalidate();
        contentPanel.repaint();
    }
}
