package com.barangay.pages;

import com.barangay.BarangaySystemApp;
import com.barangay.utils.UIHelper;
import com.google.gson.JsonObject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferedImage;

public class LoginPage extends JPanel {
    private static final long serialVersionUID = 1L;
    private BarangaySystemApp app;
    private RoundedButtonUI loginButton;
    private RoundedButtonUI faceLoginButton;
    private RoundedTextField usernameField;
    private RoundedPasswordField passwordField;

    // ===============================
    // LEFT ILLUSTRATION PANEL
    // ===============================
    class LeftIllustrationPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private Image logoFirst;
        private Image logoSecond;

        public LeftIllustrationPanel() {
            setBackground(new Color(39, 134, 155)); // Premium Teal Background
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(40, 60, 40, 60));

            logoFirst = loadIcon("/com/barangay/assets/loginlogoFirst.png", 500, 600);
            logoSecond = loadIcon("/com/barangay/assets/loginlogoSecond.png", 600, 600);

            // Center content (Logo + Title)
            JPanel centerContent = new JPanel();
            centerContent.setOpaque(false);
            centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));

            if (logoFirst != null) {
                // Maintain natural aspect ratio to prevent compression
                int origW = logoFirst.getWidth(null);
                int origH = logoFirst.getHeight(null);
                double ratio = (double) origW / (origH > 0 ? origH : 1);
                
                int targetH = 520; // Increased size significantly for better prominence
                int targetW = (int) (targetH * ratio);

                ImageIcon mainIcon = new ImageIcon(logoFirst.getScaledInstance(targetW, targetH, Image.SCALE_SMOOTH));
                JLabel logoLabel = new JLabel(mainIcon);
                logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                centerContent.add(logoLabel);
            }
            
            // Positioning center content in the middle
            JPanel centerWrapper = new JPanel(new GridBagLayout());
            centerWrapper.setOpaque(false);
            centerWrapper.add(centerContent);
            add(centerWrapper, BorderLayout.CENTER);

            // Bottom content (Tagline and Description)
            JPanel bottomContent = new JPanel();
            bottomContent.setOpaque(false);
            bottomContent.setLayout(new BoxLayout(bottomContent, BoxLayout.Y_AXIS));

            JLabel taglineLabel = new JLabel("Efficient Aid Distribution, Digitally Transformed!");
            taglineLabel.setFont(new Font("Arial", Font.BOLD, 18));
            taglineLabel.setForeground(Color.WHITE);
            bottomContent.add(taglineLabel);

            bottomContent.add(Box.createVerticalStrut(8));

            JLabel descLabel1 = new JLabel("Seamless registration, verification, and distribution, making aid management");
            descLabel1.setFont(new Font("Arial", Font.PLAIN, 13));
            descLabel1.setForeground(new Color(230, 230, 230, 200)); // Slightly transparent white
            bottomContent.add(descLabel1);

            JLabel descLabel2 = new JLabel("simpler and faster for your barangay.");
            descLabel2.setFont(new Font("Arial", Font.PLAIN, 13));
            descLabel2.setForeground(new Color(230, 230, 230, 200));
            bottomContent.add(descLabel2);

            add(bottomContent, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (logoSecond != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                
                int w = getWidth();
                int h = getHeight();
                
                // Scale shadow logo to be a background element but not too big
                int sWidth = (int) (w * 0.75); // Reduced scale factor for better fit
                int sHeight = (int) (sWidth * ((double) logoSecond.getHeight(null) / (logoSecond.getWidth(null) > 0 ? logoSecond.getWidth(null) : 1)));
                
                int x = (w - sWidth) / 2;
                int y = (h - sHeight) / 2 - 40; // Centered but shifted up slightly for balance
                
                g2.drawImage(logoSecond, x, y, sWidth, sHeight, null);
                g2.dispose();
            }
        }
    }

    // ===============================
    // Rounded Button UI (20px radius)
    // ===============================
    class RoundedButtonUI extends JButton {
        private static final long serialVersionUID = 1L;
        private int radius = 20;

        public RoundedButtonUI(String text) {
            super(text);
            setOpaque(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            super.paintComponent(g2);
            g2.dispose();
        }
    }

    // ===============================
    // Rounded Username Field + Placeholder + Icon
    // ===============================
    class RoundedTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private int arc;
        private String placeholder = "";

        public RoundedTextField(int arc, Image iconImg) {
            super();
            this.arc = arc;

            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 35, 10, 10)); 

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) { repaint(); }
                @Override
                public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        public void setPlaceholder(String text) { this.placeholder = text; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);

            // if (iconImage != null)
            //     g2.drawImage(iconImage, 10, (getHeight() - 18) / 2, 18, 18, null);

            super.paintComponent(g2);

            if (getText().isEmpty() && !isFocusOwner()) {
                g2.setColor(new Color(170, 170, 170));
                g2.drawString(placeholder, 35, getHeight() / 2 + 5);
            }

            g2.dispose();
        }

        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(200, 200, 200));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
        }
    }

    // ===============================
    // Rounded Password Field + Placeholder + Icon + Eye Toggle
    // ===============================
    class RoundedPasswordField extends JPasswordField {
        private static final long serialVersionUID = 1L;
        private int arc;
        private JLabel eyeLabel;
        private boolean visible = false;
        private String placeholder = "";

        public RoundedPasswordField(int arc, Image iconImg, ImageIcon eyeOpen, ImageIcon eyeClosed) {
            super();
            this.arc = arc;

            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 35, 10, 40));
            setLayout(null);

            eyeLabel = new JLabel(eyeClosed);
            eyeLabel.setBounds(260, 10, 20, 20);
            eyeLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(eyeLabel);

            eyeLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    visible = !visible;
                    if (visible) {
                        setEchoChar((char) 0);
                        eyeLabel.setIcon(eyeOpen);
                    } else {
                        setEchoChar('•');
                        eyeLabel.setIcon(eyeClosed);
                    }
                }
            });

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) { repaint(); }
                @Override
                public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        public void setPlaceholder(String text) { placeholder = text; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);

            // if (iconImage != null)
            //     g2.drawImage(iconImage, 10, (getHeight() - 18) / 2, 18, 18, null);

            super.paintComponent(g2);

            if (getPassword().length == 0 && !isFocusOwner()) {
                g2.setColor(new Color(170, 170, 170));
                g2.drawString(placeholder, 35, getHeight() / 2 + 5);
            }

            g2.dispose();
        }

        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(200, 200, 200));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
        }
    }

    // ===============================
    // MAIN LOGIN PAGE
    // ===============================
    public LoginPage(BarangaySystemApp app) {
        this.app = app;

        setLayout(new GridLayout(1, 2));

        // LEFT ILLUSTRATION PANEL
        JPanel leftPanel = new LeftIllustrationPanel();
        add(leftPanel);

        // RIGHT LOGIN PANEL
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setBorder(new EmptyBorder(40, 60, 40, 60));

        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.insets = new Insets(10, 0, 10, 0);
        gbc2.fill = GridBagConstraints.HORIZONTAL;

        // Logo and Barangay Title Section
        JPanel logoSection = new JPanel();
        logoSection.setLayout(new BoxLayout(logoSection, BoxLayout.Y_AXIS));
        logoSection.setBackground(Color.WHITE);
        
        // Logo
        ImageIcon logoIcon = loadImageIcon("/com/barangay/assets/brgyLogo.png", 120, 80);
        JLabel logoLabel = new JLabel(logoIcon);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoSection.add(logoLabel);
        
        logoSection.add(Box.createVerticalStrut(10));
        
        // Barangay Name
        JLabel brgyName = new JLabel("Barangay Sta. Lucia");
        brgyName.setFont(new Font("Arial", Font.BOLD, 18));
        brgyName.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoSection.add(brgyName);
        
        logoSection.add(Box.createVerticalStrut(15));
        
        // Horizontal Line
        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(47, 138, 159)); // Teal color
        separator.setPreferredSize(new Dimension(300, 2));
        logoSection.add(separator);
        
        logoSection.add(Box.createVerticalStrut(20));
        
        gbc2.gridy = 0;
        gbc2.gridwidth = 2;
        rightPanel.add(logoSection, gbc2);

        // Title
        gbc2.gridy++;
        JLabel title = new JLabel("WELCOME BACK!");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setHorizontalAlignment(JLabel.CENTER);
        rightPanel.add(title, gbc2);

        // Subtitle
        gbc2.gridy++;
        JLabel subtitle = new JLabel("Please Log In To Continue");
        subtitle.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitle.setForeground(new Color(128, 128, 128));
        subtitle.setHorizontalAlignment(JLabel.CENTER);
        rightPanel.add(subtitle, gbc2);

        // Email Label
        gbc2.gridy++;
        gbc2.gridwidth = 1;
        JLabel usernameLabel = new JLabel("Email Address");
        usernameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        rightPanel.add(usernameLabel, gbc2);

        // Username Field
        gbc2.gridy++;
        Image usernameIcon = loadIcon("/com/barangay/assets/username.png", 18, 18);

        usernameField = new RoundedTextField(20, usernameIcon);
        usernameField.setPreferredSize(new Dimension(300, 40));
        usernameField.setPlaceholder("Enter Email Address");
        rightPanel.add(usernameField, gbc2);

        // Password Label
        gbc2.gridy++;
        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setFont(new Font("Arial", Font.BOLD, 14));
        rightPanel.add(passwordLabel, gbc2);

        // Password Field
        gbc2.gridy++;
        Image passwordIcon = loadIcon("/com/barangay/assets/password.png", 18, 18);

        ImageIcon eyeOpen = loadImageIcon("/com/barangay/assets/eye_open.png", 18, 18);
        ImageIcon eyeClosed = loadImageIcon("/com/barangay/assets/eye_closed.png", 18, 18);

        passwordField = new RoundedPasswordField(20, passwordIcon, eyeOpen, eyeClosed);
        passwordField.setPreferredSize(new Dimension(300, 40));
        passwordField.setPlaceholder("Enter Password");
        rightPanel.add(passwordField, gbc2);

        // CAPTCHA - DISABLED FOR DEVELOPMENT
        // gbc2.gridy++;
        // gbc2.insets = new Insets(15, 0, 10, 0);
        // CaptchaPanel captchaPanel = new CaptchaPanel();
        // captchaPanel.setPreferredSize(new Dimension(300, 120));
        // rightPanel.add(captchaPanel, gbc2);
        // gbc2.insets = new Insets(10, 0, 10, 0);

        // Forgot password
        gbc2.gridy++;
        JLabel forgotPass = new JLabel("Forgot Password?");
        forgotPass.setFont(new Font("Arial", Font.PLAIN, 13));
        forgotPass.setForeground(new Color(47, 138, 159)); // #2F8A9F
        forgotPass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        forgotPass.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                com.barangay.components.PasswordResetDialog dialog = new com.barangay.components.PasswordResetDialog((Frame) SwingUtilities.getWindowAncestor(LoginPage.this));
                dialog.setVisible(true);
            }
        });
        
        rightPanel.add(forgotPass, gbc2);

        // Login button
        gbc2.gridy++;
        loginButton = new RoundedButtonUI("Login");
        loginButton.setPreferredSize(new Dimension(300, 45));
        loginButton.setFont(new Font("Arial", Font.BOLD, 16));
        loginButton.setBackground(new Color(47, 138, 159)); // #2F8A9F

        UIHelper.addButtonHoverEffect(loginButton, new Color(47, 138, 159), new Color(37, 118, 139));

        // Create common login action
        java.awt.event.ActionListener loginAction = e -> {
            String email = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());

            // 🛠️ DEVELOPMENT BYPASS
            // Remove this before production deployment
            if (email.equalsIgnoreCase("admin") && password.equals("admin")) {
                com.barangay.models.UserSession.getInstance().login("00000000-0000-0000-0000-000000000001", "admin@barangay.system", "System Administrator", com.barangay.models.UserRole.ADMIN, 5);
                app.handleLogin();
                return;
            }

            if (email.isEmpty() || password.isEmpty()) {
                UIHelper.showErrorDialog(LoginPage.this, "Invalid Input", "Please enter both email and password");
                return;
            }

            loginButton.setEnabled(false);
            loginButton.setText("Authenticating...");

            new SwingWorker<JsonObject, Void>() {
                private String errorMessage = "";

                @Override
                protected JsonObject doInBackground() throws Exception {
                    try {
                        com.barangay.utils.SupabaseAuth auth = com.barangay.utils.SupabaseAuth.getInstance();
                        return auth.signIn(email, password);
                    } catch (Exception ex) {
                        errorMessage = ex.getMessage();
                        return null;
                    }
                }

                @Override
                protected void done() {
                    try {
                        JsonObject authResult = get();
                        if (authResult != null && authResult.has("access_token")) {
                            String userId = authResult.getAsJsonObject("user").get("id").getAsString();
                            fetchProfileAndHandleLogin(userId, email);
                        } else {
                            loginButton.setEnabled(true);
                            loginButton.setText("Login");
                            
                            // Try to parse the error message from the JSON response
                            String displayError = "Invalid credentials. Please check your details.";
                            try {
                                // Extract the message from the 400 error body if possible
                                if (errorMessage != null && errorMessage.contains("- {")) {
                                    String jsonPart = errorMessage.substring(errorMessage.indexOf("{"));
                                    com.google.gson.JsonObject errorObj = com.google.gson.JsonParser.parseString(jsonPart).getAsJsonObject();
                                    if (errorObj.has("error_description")) {
                                        displayError = errorObj.get("error_description").getAsString();
                                    } else if (errorObj.has("msg")) {
                                        displayError = errorObj.get("msg").getAsString();
                                    }
                                }
                            } catch (Exception ignore) {}
                            
                            UIHelper.showErrorDialog(LoginPage.this, "Login Failed", displayError);
                        }
                    } catch (Exception ex) {
                        loginButton.setEnabled(true);
                        loginButton.setText("Login");
                        UIHelper.showErrorDialog(LoginPage.this, "Login Error", ex.getMessage());
                    }
                }
            }.execute();
        };

        // Add action listener to fields (Enter key support)
        usernameField.addActionListener(loginAction);
        passwordField.addActionListener(loginAction);
        loginButton.addActionListener(loginAction);

        rightPanel.add(loginButton, gbc2);

        // Face Login button
        gbc2.gridy++;
        gbc2.insets = new Insets(5, 0, 10, 0);
        faceLoginButton = new RoundedButtonUI("Login with Face ID");
        faceLoginButton.setPreferredSize(new Dimension(300, 45));
        faceLoginButton.setFont(new Font("Arial", Font.BOLD, 16));
        faceLoginButton.setBackground(new Color(231, 243, 246)); // Teal background light
        faceLoginButton.setForeground(new Color(47, 138, 159)); // Teal text
        
        UIHelper.addButtonHoverEffect(faceLoginButton, new Color(231, 243, 246), new Color(202, 237, 245));

        faceLoginButton.addActionListener(e -> startFaceIDSearch());
        rightPanel.add(faceLoginButton, gbc2);

        add(rightPanel);
    }

    private void startFaceIDSearch() {
        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog scanDialog = new JDialog(parentFrame, "Instant Face ID Login", true);
        scanDialog.setLayout(new BorderLayout());
        scanDialog.setSize(500, 550);
        scanDialog.setLocationRelativeTo(this);

        final com.github.sarxos.webcam.Webcam webcam = com.github.sarxos.webcam.Webcam.getDefault();
        if (webcam == null) {
            UIHelper.showErrorDialog(this, "Camera Error", "No webcam detected.");
            return;
        }
        
        // ⭐ Setup Webcam with robust handling
        if (webcam.isOpen()) {
            webcam.close();
        }
        
        try {
            webcam.setViewSize(com.github.sarxos.webcam.WebcamResolution.VGA.getSize());
            if (!webcam.open(true)) {
                UIHelper.showErrorDialog(this, "Camera Busy", 
                    "The camera could not be opened. It might be in use by another app (like OBS or Zoom).\n" +
                    "Please close other camera apps and try again.");
                return;
            }
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
            if (msg.contains("busy") || msg.contains("locked") || msg.contains("in use")) {
                UIHelper.showErrorDialog(this, "Camera Busy", 
                    "The camera is currently locked by another application.\n" +
                    "Please close other camera apps and try again.");
                return;
            }
            System.err.println("⚠️ Camera: Error opening webcam for Face ID: " + ex.getMessage());
        }

        final com.github.sarxos.webcam.WebcamPanel panel = new com.github.sarxos.webcam.WebcamPanel(webcam, true);
        panel.setFPSDisplayed(true);
        panel.setFillArea(true);
        
        scanDialog.add(panel, BorderLayout.CENTER);

        JLabel statusLabel = new JLabel("Searching for your Identity...", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setBorder(new EmptyBorder(15, 10, 15, 10));
        scanDialog.add(statusLabel, BorderLayout.NORTH);

        JButton verifyBtn = new JButton("SCAN MY FACE");
        verifyBtn.setFont(new Font("Arial", Font.BOLD, 14));
        verifyBtn.setBackground(new Color(47, 138, 159));
        verifyBtn.setForeground(Color.WHITE);
        verifyBtn.setPreferredSize(new Dimension(150, 45));

        verifyBtn.addActionListener(e -> {
            verifyBtn.setEnabled(false);
            statusLabel.setText("🔍 Identifying... please hold still");
            
            new SwingWorker<JsonObject, Void>() {
                @Override
                protected JsonObject doInBackground() throws Exception {
                    BufferedImage image = webcam.getImage();
                    com.barangay.services.FaceRecognitionService faceService = com.barangay.services.FaceRecognitionService.getInstance();
                    float[] currentEmbedding = faceService.extractEmbedding(image);
                    
                    if (currentEmbedding == null) return null;

                    com.barangay.utils.SupabaseClient client = com.barangay.utils.SupabaseClient.getInstance();
                    com.google.gson.JsonArray profiles = client.select("profiles", "*", "face_embedding=not.is.null");
                    
                    JsonObject bestMatch = null;
                    double highestSimilarity = 0.0;

                    for (int i = 0; i < profiles.size(); i++) {
                        JsonObject profile = profiles.get(i).getAsJsonObject();
                        String type = profile.get("type").getAsString().toLowerCase();
                        String name = profile.has("full_name") ? profile.get("full_name").getAsString() : "Unknown";
                        
                        if (type.equals("admin") || type.equals("staff")) {
                            String savedEmbeddingStr = profile.get("face_embedding").getAsString();
                            float[] savedEmbedding = faceService.stringToEmbedding(savedEmbeddingStr);
                            
                            if (savedEmbedding != null) {
                                double similarity = faceService.calculateSimilarity(currentEmbedding, savedEmbedding);
                                System.out.println(String.format("👤 Checking Profile: %s | Match Score: %.2f%%", name, similarity * 100));
                                
                                // Keep track of the BEST match found so far
                                if (similarity > highestSimilarity) {
                                    highestSimilarity = similarity;
                                    bestMatch = profile;
                                }
                            }
                        }
                    }
                    
                    // Only return if the BEST match is above an 88% threshold (allows for zoom/distance changes)
                    if (highestSimilarity > 0.88) {
                        System.out.println(String.format("✅ MATCH FOUND: %s (%.2f%%)", 
                            (bestMatch.has("full_name") ? bestMatch.get("full_name").getAsString() : "User"),
                            highestSimilarity * 100));
                        return bestMatch;
                    } else {
                        System.out.println(String.format("❌ UNKNOWN IDENTITY (Best: %.2f%%)", highestSimilarity * 100));
                        return null;
                    }
                }

                @Override
                protected void done() {
                    try {
                        JsonObject profile = get();
                        if (profile != null) {
                            statusLabel.setText("✅ IDENTITY VERIFIED: Welcome " + profile.get("full_name").getAsString());
                            Timer timer = new Timer(1000, event -> {
                                scanDialog.dispose();
                                if (webcam.isOpen()) webcam.close();
                                
                                String userId = profile.get("id").getAsString();
                                String email = profile.get("email").getAsString();
                                String fullName = profile.get("full_name").getAsString();
                                String type = profile.get("type").getAsString();
                                com.barangay.models.UserRole role = com.barangay.models.UserRole.fromString(type);
                                
                                int timeout = profile.has("session_timeout") && !profile.get("session_timeout").isJsonNull() 
                                    ? profile.get("session_timeout").getAsInt() : 5;
                                
                                com.barangay.models.UserSession.getInstance().login(userId, email, fullName, role, timeout);
                                app.handleLogin();
                            });
                            timer.setRepeats(false);
                            timer.start();
                        } else {
                            statusLabel.setText("❌ Identity not found. Please register your Face ID.");
                            verifyBtn.setEnabled(true);
                        }
                    } catch (Exception ex) {
                        statusLabel.setText("Error: Camera or Network failure.");
                        verifyBtn.setEnabled(true);
                    }
                }
            }.execute();
        });
        
        scanDialog.add(verifyBtn, BorderLayout.SOUTH);

        scanDialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (webcam.isOpen()) webcam.close();
            }
        });

        scanDialog.setVisible(true);
    }

    private void fetchProfileAndHandleLogin(String userId, String email) {
        new SwingWorker<JsonObject, Void>() {
            @Override
            protected JsonObject doInBackground() throws Exception {
                com.barangay.utils.SupabaseClient client = com.barangay.utils.SupabaseClient.getInstance();
                com.google.gson.JsonArray results = client.select("profiles", "*", "id=eq." + userId);
                if (results.size() > 0) {
                    return results.get(0).getAsJsonObject();
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    JsonObject profile = get();
                    if (profile != null) {
                        String fullName = profile.has("full_name") ? profile.get("full_name").getAsString() : "User";
                        String type = profile.has("type") ? profile.get("type").getAsString() : "resident";
                        com.barangay.models.UserRole role = com.barangay.models.UserRole.fromString(type);
                        
                        // 🛡️ 2FA SECURE HANDOFF
                        int timeout = profile.has("session_timeout") && !profile.get("session_timeout").isJsonNull() 
                            ? profile.get("session_timeout").getAsInt() : 5;

                        com.barangay.utils.EmailService emailService = com.barangay.utils.EmailService.getInstance();
                        if (emailService.isConfigured()) {
                            start2FA(userId, email, fullName, role, timeout);
                        } else {
                            com.barangay.models.UserSession.getInstance().login(userId, email, fullName, role, timeout);
                            app.handleLogin();
                        }
                    } else {
                        // Profile not found? Create a session with email as fallback
                        com.barangay.models.UserSession.getInstance().login(userId, email, email, com.barangay.models.UserRole.RESIDENT, 5);
                        app.handleLogin();
                    }
                } catch (Exception ex) {
                    UIHelper.showErrorDialog(LoginPage.this, "Profile Error", "Could not fetch user profile: " + ex.getMessage());
                    loginButton.setEnabled(true);
                    loginButton.setText("Login");
                }
            }
        }.execute();
    }

    private void start2FA(String userId, String email, String fullName, com.barangay.models.UserRole role, int timeout) {
        loginButton.setText("Sending Security Code...");
        new SwingWorker<Boolean, Void>() {
            private String otpError = "";

            @Override
            protected Boolean doInBackground() throws Exception {
                try {
                    String otp = com.barangay.utils.OTPService.getInstance().generateOTP(email);
                    com.barangay.utils.EmailService.getInstance().sendOTPEmail(email, otp);
                    return true;
                } catch (Exception ex) {
                    otpError = ex.getMessage();
                    return false;
                }
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Login");
                try {
                    if (get()) {
                        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(LoginPage.this);
                        com.barangay.components.OTPVerificationDialog otpDialog = new com.barangay.components.OTPVerificationDialog(parentFrame, email);
                        otpDialog.setVisible(true);

                        if (otpDialog.isVerified()) {
                            com.barangay.models.UserSession.getInstance().login(userId, email, fullName, role, timeout);
                            app.handleLogin();
                        }
                    } else {
                        UIHelper.showErrorDialog(LoginPage.this, "2FA Error", "Failed to send code: " + otpError);
                    }
                } catch (Exception ex) {
                    UIHelper.showErrorDialog(LoginPage.this, "Security Error", ex.getMessage());
                }
            }
        }.execute();
    }

    private Image loadIcon(String path, int width, int height) {
        return UIHelper.loadIcon(getClass(), path, width, height);
    }

    private ImageIcon loadImageIcon(String path, int width, int height) {
        return UIHelper.loadImageIcon(getClass(), path, width, height);
    }
}
