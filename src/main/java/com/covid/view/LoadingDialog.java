package com.covid.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class LoadingDialog extends JDialog {
    private final JLabel messageLabel;

    /**
     * @param parent Parent frame
     * @param message Başlangıç mesajı
     */
    public LoadingDialog(JFrame parent, String message) {
        super(parent, true);
        setUndecorated(true);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        panel.setBackground(Color.WHITE);

        messageLabel = new JLabel(message, SwingConstants.CENTER);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 16));
        messageLabel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));

        panel.add(messageLabel, BorderLayout.CENTER);

        add(panel);
        pack();
        setLocationRelativeTo(parent);
    }

    public void setMessage(String message) {
        messageLabel.setText(message);
    }
}






