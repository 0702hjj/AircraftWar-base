package edu.hitsz.application;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class MenuPanel extends JPanel {

    public MenuPanel(GameFrame frame) {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("飞机大战", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 36));
        gbc.gridy = 0;
        add(title, gbc);

        JPanel buttonPanel = getJPanel(frame);

        gbc.gridy = 1;
        add(buttonPanel, gbc);
    }

    private static JPanel getJPanel(GameFrame frame) {
        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 10, 10));

        JButton easyBtn = new JButton("简单");
        easyBtn.addActionListener((ActionEvent e) -> frame.startGame("EASY"));
        JButton normalBtn = new JButton("普通");
        normalBtn.addActionListener(e -> frame.startGame("NORMAL"));
        JButton hardBtn = new JButton("困难");
        hardBtn.addActionListener(e -> frame.startGame("HARD"));

        buttonPanel.add(easyBtn);
        buttonPanel.add(normalBtn);
        buttonPanel.add(hardBtn);
        return buttonPanel;
    }
}