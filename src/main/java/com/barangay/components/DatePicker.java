package com.barangay.components;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/**
 * Reusable Calendar Date Picker
 */
public class DatePicker extends JDialog {
    private static final long serialVersionUID = 1L;

    private String selectedDate = null;
    private JPanel calendarPanel;
    private JComboBox<String> monthBox;
    private JComboBox<Integer> yearBox;
    private static final Color CUSTOM_TEAL = new Color(39, 134, 155);

    public DatePicker(Window parent) {
        super(parent, "Select Date", ModalityType.APPLICATION_MODAL);
        setSize(350, 400);
        setLayout(new BorderLayout());
        setLocationRelativeTo(parent);

        String[] months = {
                "January","February","March","April","May","June",
                "July","August","September","October","November","December"
        };

        LocalDate today = LocalDate.now();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 230, 230)));

        monthBox = new JComboBox<>(months);
        monthBox.setSelectedIndex(today.getMonthValue() - 1);
        monthBox.setFont(new Font("Arial", Font.BOLD, 14));

        yearBox = new JComboBox<>();
        for (int y = today.getYear() - 20; y <= today.getYear() + 20; y++)
            yearBox.addItem(y);
        yearBox.setSelectedItem(today.getYear());
        yearBox.setFont(new Font("Arial", Font.BOLD, 14));

        top.add(monthBox);
        top.add(yearBox);

        add(top, BorderLayout.NORTH);

        calendarPanel = new JPanel(new GridLayout(0, 7, 5, 5));
        calendarPanel.setBackground(Color.WHITE);
        calendarPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(calendarPanel, BorderLayout.CENTER);

        monthBox.addActionListener(e -> refreshCalendar());
        yearBox.addActionListener(e -> refreshCalendar());

        refreshCalendar();
    }

    private void refreshCalendar() {
        calendarPanel.removeAll();

        String[] days = {"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
        for (String d : days) {
            JLabel lbl = new JLabel(d, SwingConstants.CENTER);
            lbl.setFont(new Font("Arial", Font.BOLD, 12));
            lbl.setForeground(Color.GRAY);
            calendarPanel.add(lbl);
        }

        int month = monthBox.getSelectedIndex() + 1;
        int year = (int) yearBox.getSelectedItem();

        LocalDate firstDay = LocalDate.of(year, month, 1);
        int dayOfWeekIndex = firstDay.getDayOfWeek().getValue() % 7;
        int daysInMonth = firstDay.lengthOfMonth();

        for (int i = 0; i < dayOfWeekIndex; i++)
            calendarPanel.add(new JLabel(""));

        LocalDate today = LocalDate.now();

        for (int day = 1; day <= daysInMonth; day++) {
            JButton btn = new JButton(String.valueOf(day));
            btn.setFocusPainted(false);
            btn.setBackground(Color.WHITE);
            btn.setFont(new Font("Arial", Font.BOLD, 13));
            btn.setBorder(BorderFactory.createLineBorder(new Color(240, 240, 240)));
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

            LocalDate chosen = LocalDate.of(year, month, day);
            
            // Highlight today
            if (chosen.equals(today)) {
                btn.setBorder(BorderFactory.createLineBorder(CUSTOM_TEAL, 2));
                btn.setForeground(CUSTOM_TEAL);
            }

            btn.addActionListener(e -> {
                selectedDate = chosen.toString();
                dispose();
            });

            // Hover effect
            btn.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    btn.setBackground(new Color(245, 252, 255));
                }
                public void mouseExited(java.awt.event.MouseEvent e) {
                    btn.setBackground(Color.WHITE);
                }
            });

            calendarPanel.add(btn);
        }

        calendarPanel.revalidate();
        calendarPanel.repaint();
    }

    public String getSelectedDate() {
        return selectedDate;
    }
}
