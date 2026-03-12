package com.barangay.components;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modern Time Picker with Hour, Minute and AM/PM selection
 */
public class TimePicker extends JDialog {
    private static final long serialVersionUID = 1L;
    private String selectedTime = null;
    private JSpinner hourSpinner;
    private JSpinner minuteSpinner;
    private JComboBox<String> amPmCombo;
    private static final Color CUSTOM_TEAL = new Color(39, 134, 155);

    public TimePicker(Window parent) {
        super(parent, "Select Time", ModalityType.APPLICATION_MODAL);
        setSize(300, 200);
        setLayout(new BorderLayout());
        setLocationRelativeTo(parent);
        getContentPane().setBackground(Color.WHITE);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);

        // Hour
        hourSpinner = new JSpinner(new SpinnerNumberModel(12, 1, 12, 1));
        styleSpinner(hourSpinner);
        mainPanel.add(new JLabel("Hour"), createLabelGbc(0, 0));
        mainPanel.add(hourSpinner, createFieldGbc(0, 1));

        // separator
        JLabel colon = new JLabel(":");
        colon.setFont(new Font("Arial", Font.BOLD, 20));
        gbc.gridx = 1; gbc.gridy = 1;
        mainPanel.add(colon, gbc);

        // Minute
        minuteSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));
        styleSpinner(minuteSpinner);
        mainPanel.add(new JLabel("Min"), createLabelGbc(2, 0));
        mainPanel.add(minuteSpinner, createFieldGbc(2, 1));

        // AM/PM
        amPmCombo = new JComboBox<>(new String[]{"AM", "PM"});
        amPmCombo.setFont(new Font("Arial", Font.BOLD, 14));
        amPmCombo.setBackground(Color.WHITE);
        mainPanel.add(amPmCombo, createFieldGbc(3, 1));

        add(mainPanel, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(new Color(245, 245, 245));
        
        JButton setBtn = new JButton("Set Time");
        styleButton(setBtn, CUSTOM_TEAL, Color.WHITE);
        setBtn.addActionListener(e -> {
            int hour = (int) hourSpinner.getValue();
            int minute = (int) minuteSpinner.getValue();
            String amPm = (String) amPmCombo.getSelectedItem();
            selectedTime = String.format("%02d:%02d %s", hour, minute, amPm);
            dispose();
        });

        JButton cancelBtn = new JButton("Cancel");
        styleButton(cancelBtn, Color.WHITE, Color.DARK_GRAY);
        cancelBtn.addActionListener(e -> dispose());

        btnPanel.add(cancelBtn);
        btnPanel.add(setBtn);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setFont(new Font("Arial", Font.BOLD, 18));
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            ((JSpinner.DefaultEditor) editor).getTextField().setHorizontalAlignment(JTextField.CENTER);
        }
        spinner.setPreferredSize(new Dimension(60, 40));
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Arial", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            new EmptyBorder(8, 15, 8, 15)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private GridBagConstraints createLabelGbc(int x, int y) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x; gbc.gridy = y;
        gbc.anchor = GridBagConstraints.CENTER;
        return gbc;
    }

    private GridBagConstraints createFieldGbc(int x, int y) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x; gbc.gridy = y;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    public String getSelectedTime() {
        return selectedTime;
    }
}
