package com.barangay.utils;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Inactivity Monitor - Auto-logout security feature
 * Monitors user activity and automatically logs out after a period of inactivity
 */
public class InactivityMonitor {
    
    private static InactivityMonitor instance;
    private Timer inactivityTimer;
    private TimerTask logoutTask;
    private long lastActivityTime;
    private boolean isMonitoring;
    private Runnable logoutCallback;
    
	// Inactivity timeout in milliseconds (default: 5 minutes)
	private long inactivityTimeout = 5 * 60 * 1000; 
	
	// Warning time before logout
	private long warningTime = 4 * 60 * 1000; 
    
    private JFrame monitoredFrame;
    private boolean warningShown = false;
    private JDialog warningDialog;
    
    private InactivityMonitor() {
        this.isMonitoring = false;
        this.lastActivityTime = System.currentTimeMillis();
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized InactivityMonitor getInstance() {
        if (instance == null) {
            instance = new InactivityMonitor();
        }
        return instance;
    }
    
    /**
     * Start monitoring user activity
     * @param frame The main application frame to monitor
     * @param logoutCallback Callback function to execute on logout
     */
    public void startMonitoring(JFrame frame, Runnable logoutCallback) {
        if (isMonitoring) {
            stopMonitoring();
        }
        
        this.monitoredFrame = frame;
        this.logoutCallback = logoutCallback;
        this.isMonitoring = true;
        this.lastActivityTime = System.currentTimeMillis();
        this.warningShown = false;
        
        // Add activity listeners to the frame
        addActivityListeners(frame);
        
        // Start the inactivity check timer
        startInactivityTimer();
        
        System.out.println("✓ Inactivity monitor started - Auto-logout after 5 minutes of inactivity");
    }
    
    /**
     * Stop monitoring
     */
    public void stopMonitoring() {
        if (inactivityTimer != null) {
            inactivityTimer.cancel();
            inactivityTimer = null;
        }
        
        if (logoutTask != null) {
            logoutTask.cancel();
            logoutTask = null;
        }
        
        if (warningDialog != null && warningDialog.isVisible()) {
            warningDialog.dispose();
            warningDialog = null;
        }
        
        isMonitoring = false;
        warningShown = false;
        
        System.out.println("✓ Inactivity monitor stopped");
    }
    
    /**
     * Reset the inactivity timer (called when user activity is detected)
     */
    private void resetTimer() {
        lastActivityTime = System.currentTimeMillis();
        warningShown = false;
        
        // Close warning dialog if it's open
        if (warningDialog != null && warningDialog.isVisible()) {
            SwingUtilities.invokeLater(() -> {
                warningDialog.dispose();
                warningDialog = null;
            });
        }
    }
    
    /**
     * Add activity listeners to a component and all its children
     */
    private void addActivityListeners(Component component) {
        // Mouse listeners
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                resetTimer();
            }
            
            @Override
            public void mousePressed(MouseEvent e) {
                resetTimer();
            }
        });
        
        component.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                resetTimer();
            }
            
            @Override
            public void mouseDragged(MouseEvent e) {
                resetTimer();
            }
        });
        
        // Key listener
        component.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                resetTimer();
            }
            
            @Override
            public void keyTyped(KeyEvent e) {
                resetTimer();
            }
        });
        
        // Add listeners to all child components recursively
        if (component instanceof Container) {
            Container container = (Container) component;
            for (Component child : container.getComponents()) {
                addActivityListeners(child);
            }
            
            // Listen for new components being added
            container.addContainerListener(new ContainerAdapter() {
                @Override
                public void componentAdded(ContainerEvent e) {
                    addActivityListeners(e.getChild());
                }
            });
        }
    }
    
    /**
     * Start the inactivity check timer
     */
    private void startInactivityTimer() {
        inactivityTimer = new Timer("InactivityMonitor", true);
        
        logoutTask = new TimerTask() {
            @Override
            public void run() {
                long currentTime = System.currentTimeMillis();
                long inactiveTime = currentTime - lastActivityTime;
                
				// Check if warning should be shown (1 minute before logout)
				if (inactiveTime >= warningTime && !warningShown) {
					showWarningDialog();
					warningShown = true;
				}
				
				// Check if timeout has been reached
				if (inactiveTime >= inactivityTimeout) {
					performLogout();
				}
            }
        };
        
        // Check every 5 seconds
        inactivityTimer.scheduleAtFixedRate(logoutTask, 0, 5000);
    }
    
    /**
     * Show warning dialog before auto-logout
     */
    private void showWarningDialog() {
        SwingUtilities.invokeLater(() -> {
            if (warningDialog != null && warningDialog.isVisible()) {
                return;
            }
            
            warningDialog = new JDialog(monitoredFrame, "Inactivity Warning", true);
            warningDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            warningDialog.setSize(450, 200);
            warningDialog.setLocationRelativeTo(monitoredFrame);
            warningDialog.setResizable(false);
            
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            panel.setBackground(Color.WHITE);
            
            // Warning icon and message
            JPanel messagePanel = new JPanel(new BorderLayout(15, 0));
            messagePanel.setBackground(Color.WHITE);
            
            JLabel iconLabel = new JLabel("!");
            iconLabel.setFont(new Font("Segoe UI", Font.BOLD, 48));
            iconLabel.setForeground(new Color(200, 100, 0));
            messagePanel.add(iconLabel, BorderLayout.WEST);
            
            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setBackground(Color.WHITE);
            
            JLabel titleLabel = new JLabel("Session Timeout Warning");
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
            titleLabel.setForeground(new Color(200, 100, 0));
            
            JLabel messageLabel = new JLabel("<html>You will be logged out in 1 minute due to inactivity.<br>Click 'Stay Logged In' to continue your session.</html>");
            messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            messageLabel.setForeground(new Color(60, 60, 60));
            
            textPanel.add(titleLabel);
            textPanel.add(Box.createVerticalStrut(10));
            textPanel.add(messageLabel);
            
            messagePanel.add(textPanel, BorderLayout.CENTER);
            panel.add(messagePanel, BorderLayout.CENTER);
            
            // Buttons
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            buttonPanel.setBackground(Color.WHITE);
            
            JButton stayButton = new JButton("Stay Logged In");
            stayButton.setPreferredSize(new Dimension(140, 35));
            stayButton.setBackground(new Color(49, 114, 255));
            stayButton.setForeground(Color.WHITE);
            stayButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
            stayButton.setFocusPainted(false);
            stayButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            
            JButton logoutButton = new JButton("Logout Now");
            logoutButton.setPreferredSize(new Dimension(120, 35));
            logoutButton.setBackground(new Color(220, 220, 220));
            logoutButton.setForeground(new Color(60, 60, 60));
            logoutButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            logoutButton.setFocusPainted(false);
            logoutButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            
            stayButton.addActionListener(e -> {
                resetTimer();
                warningDialog.dispose();
                warningDialog = null;
            });
            
            logoutButton.addActionListener(e -> {
                warningDialog.dispose();
                warningDialog = null;
                performLogout();
            });
            
            buttonPanel.add(logoutButton);
            buttonPanel.add(stayButton);
            
            panel.add(buttonPanel, BorderLayout.SOUTH);
            
            warningDialog.add(panel);
            warningDialog.setVisible(true);
        });
    }
    
    /**
     * Perform the logout action
     */
    private void performLogout() {
        SwingUtilities.invokeLater(() -> {
            stopMonitoring();
            
            if (logoutCallback != null) {
                // Show logout notification
                JOptionPane.showMessageDialog(
                    monitoredFrame,
                    "You have been logged out due to inactivity.",
                    "Session Expired",
                    JOptionPane.INFORMATION_MESSAGE
                );
                
                logoutCallback.run();
            }
        });
    }
    
	/**
	 * Set timeout in minutes
	 */
	public void setTimeout(int minutes) {
		this.inactivityTimeout = (long) minutes * 60 * 1000;
		// Set warning to 1 minute before if possible, otherwise 80% of timeout
		if (minutes > 1) {
			this.warningTime = (long) (minutes - 1) * 60 * 1000;
		} else {
			this.warningTime = (long) (inactivityTimeout * 0.8);
		}
		
		System.out.println("⏰ Session timeout updated to " + minutes + " minutes.");
		
		// If currently monitoring, reset timer to apply new timeout
		if (isMonitoring) {
			resetTimer();
		}
	}

	public int getTimeoutMinutes() {
		return (int) (inactivityTimeout / (60 * 1000));
	}

	/**
	 * Check if monitoring is active
	 */
	public boolean isMonitoring() {
		return isMonitoring;
	}
	
	/**
	 * Get time until logout in seconds
	 */
	public long getTimeUntilLogout() {
		if (!isMonitoring) {
			return 0;
		}
		
		long inactiveTime = System.currentTimeMillis() - lastActivityTime;
		long remainingTime = inactivityTimeout - inactiveTime;
		
		return Math.max(0, remainingTime / 1000);
	}
}
