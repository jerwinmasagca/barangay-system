package com.barangay.utils;

import io.github.cdimascio.dotenv.Dotenv;
import javax.mail.*;
import javax.mail.internet.*;
import java.util.Properties;

/**
 * Email Service for sending OTP emails
 * Supports SMTP email delivery for 2FA authentication
 */
public class EmailService {
    
    private static EmailService instance;
    private final String smtpHost;
    private final String smtpPort;
    private final String smtpUsername;
    private final String smtpPassword;
    private final String fromEmail;
    private final String fromName;
    
    private EmailService() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        
        // Load SMTP configuration from .env file
        this.smtpHost = dotenv.get("SMTP_HOST", "smtp.gmail.com");
        this.smtpPort = dotenv.get("SMTP_PORT", "587");
        this.smtpUsername = dotenv.get("SMTP_USERNAME", "");
        this.smtpPassword = dotenv.get("SMTP_PASSWORD", "");
        this.fromEmail = dotenv.get("SMTP_FROM_EMAIL", this.smtpUsername);
        this.fromName = dotenv.get("SMTP_FROM_NAME", "Barangay System");
        
        System.out.println("📧 Email Service initialized with SMTP host: " + smtpHost);
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized EmailService getInstance() {
        if (instance == null) {
            instance = new EmailService();
        }
        return instance;
    }
    
    /**
     * Send OTP email to user
     * @param recipientEmail Recipient email address
     * @param otp One-Time Password to send
     * @throws Exception if email sending fails
     */
    public void sendOTPEmail(String recipientEmail, String otp) throws Exception {
        // Validate configuration
        if (smtpUsername.isEmpty() || smtpPassword.isEmpty()) {
            throw new Exception("Email service not configured. Please set SMTP credentials in .env file.");
        }
        
        // Configure mail properties
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", smtpPort);
        props.put("mail.smtp.ssl.trust", smtpHost);
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        
        // Create session with authentication
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUsername, smtpPassword);
            }
        });
        
        try {
            // Create email message
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail, fromName));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            message.setSubject("Your Barangay System Login Code");
            
            // Create HTML email content
            String htmlContent = createOTPEmailHTML(otp);
            message.setContent(htmlContent, "text/html; charset=utf-8");
            
            // Send email
            System.out.println("📤 Sending OTP email to: " + recipientEmail);
            Transport.send(message);
            System.out.println("✅ OTP email sent successfully to: " + recipientEmail);
            
        } catch (MessagingException e) {
            System.err.println("❌ Failed to send email: " + e.getMessage());
            throw new Exception("Failed to send OTP email: " + e.getMessage(), e);
        }
    }
    
    /**
     * Create HTML email template for OTP
     * @param otp One-Time Password
     * @return HTML email content
     */
    private String createOTPEmailHTML(String otp) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "    <meta charset='UTF-8'>" +
                "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "</head>" +
                "<body style='margin: 0; padding: 0; font-family: Arial, sans-serif; background-color: #f4f4f4;'>" +
                "    <table width='100%' cellpadding='0' cellspacing='0' style='background-color: #f4f4f4; padding: 20px;'>" +
                "        <tr>" +
                "            <td align='center'>" +
                "                <table width='600' cellpadding='0' cellspacing='0' style='background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,0.1);'>" +
                "                    <!-- Header -->" +
                "                    <tr>" +
                "                        <td style='background: linear-gradient(135deg, #2F8A9F 0%, #2F8A9F 100%); padding: 30px; text-align: center;'>" +
                "                            <h1 style='color: #ffffff; margin: 0; font-size: 28px;'>Barangay System</h1>" +
                "                            <p style='color: #ffffff; margin: 10px 0 0 0; font-size: 16px;'>Two-Factor Authentication</p>" +
                "                        </td>" +
                "                    </tr>" +
                "                    <!-- Content -->" +
                "                    <tr>" +
                "                        <td style='padding: 40px 30px;'>" +
                "                            <h2 style='color: #333333; margin: 0 0 20px 0; font-size: 24px;'>Your Login Verification Code</h2>" +
                "                            <p style='color: #666666; font-size: 16px; line-height: 1.6; margin: 0 0 30px 0;'>" +
                "                                You are attempting to log in to the Barangay System. Please use the following One-Time Password (OTP) to complete your login:" +
                "                            </p>" +
                "                            <!-- OTP Box -->" +
                "                            <div style='background-color: #f8f8f8; border: 2px dashed #2F8A9F; border-radius: 10px; padding: 30px; text-align: center; margin: 0 0 30px 0;'>" +
                "                                <div style='font-size: 42px; font-weight: bold; color: #2F8A9F; letter-spacing: 8px; font-family: monospace;'>" +
                "                                    " + otp + "" +
                "                                </div>" +
                "                            </div>" +
                "                            <p style='color: #666666; font-size: 14px; line-height: 1.6; margin: 0 0 20px 0;'>" +
                "                                <strong>⏰ This code will expire in 5 minutes.</strong>" +
                "                            </p>" +
                "                            <p style='color: #666666; font-size: 14px; line-height: 1.6; margin: 0;'>" +
                "                                If you did not attempt to log in, please ignore this email or contact your system administrator." +
                "                            </p>" +
                "                        </td>" +
                "                    </tr>" +
                "                    <!-- Footer -->" +
                "                    <tr>" +
                "                        <td style='background-color: #f8f8f8; padding: 20px 30px; text-align: center; border-top: 1px solid #eeeeee;'>" +
                "                            <p style='color: #999999; font-size: 12px; margin: 0;'>" +
                "                                © 2024 Barangay System. All rights reserved." +
                "                            </p>" +
                "                            <p style='color: #999999; font-size: 12px; margin: 10px 0 0 0;'>" +
                "                                This is an automated message. Please do not reply to this email." +
                "                            </p>" +
                "                        </td>" +
                "                    </tr>" +
                "                </table>" +
                "            </td>" +
                "        </tr>" +
                "    </table>" +
                "</body>" +
                "</html>";
    }
    
    /**
     * Send initial credentials to a newly created staff member
     * @param recipientEmail Staff email
     * @param username Staff username
     * @param tempPassword Generated temporary password
     */
    public void sendStaffCredentialsEmail(String recipientEmail, String username, String tempPassword) throws Exception {
        if (!isConfigured()) {
            throw new Exception("Email service not configured.");
        }
        
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", smtpPort);
        props.put("mail.smtp.ssl.trust", smtpHost);
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUsername, smtpPassword);
            }
        });
        
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail, fromName));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            message.setSubject("Welcome to Barangay System - Your Staff Account Credentials");
            
            String htmlContent = createStaffCredentialsEmailHTML(username, tempPassword);
            message.setContent(htmlContent, "text/html; charset=utf-8");
            
            Transport.send(message);
        } catch (MessagingException e) {
            throw new Exception("Failed to send credentials email: " + e.getMessage(), e);
        }
    }

    /**
     * Create HTML email template for Staff Credentials
     */
    private String createStaffCredentialsEmailHTML(String username, String tempPassword) {
        return "<!DOCTYPE html>" +
                "<html><body style='font-family: Arial, sans-serif;'>" +
                "<div style='background-color: #2F8A9F; padding: 20px; text-align: center; color: white;'>" +
                "<h1>Welcome to the Team!</h1>" +
                "</div>" +
                "<div style='padding: 20px;'>" +
                "<p>Hello,</p>" +
                "<p>Your staff account for the <b>Barangay System</b> has been successfully created by the Administrator.</p>" +
                "<p>Please use the following credentials to log in for the first time:</p>" +
                "<div style='background: #f4f4f4; padding: 15px; border-radius: 5px; border-left: 5px solid #2F8A9F;'>" +
                "<p><b>Username:</b> " + username + "</p>" +
                "<p><b>Temporary Password:</b> <code style='font-size: 1.2em;'>" + tempPassword + "</code></p>" +
                "</div>" +
                "<p style='color: #d9534f;'><b>Note:</b> For security reasons, please change your password immediately after your first login in the Account Settings page.</p>" +
                "<p>Regards,<br>Barangay Management Team</p>" +
                "</div>" +
                "</body></html>";
    }

    /**
     * Test email configuration
     * @return true if configuration is valid
     */
    public boolean isConfigured() {
        return !smtpUsername.isEmpty() && !smtpPassword.isEmpty();
    }
}
