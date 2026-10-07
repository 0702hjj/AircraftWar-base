package edu.hitsz.application;

import javax.swing.*;
import java.awt.*;

public class GameFrame extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private Game game;
    private ResultPanel resultPanel;

    public GameFrame() {
        setTitle("Aircraft War");
        setSize(Main.WINDOW_WIDTH, Main.WINDOW_HEIGHT);
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // 居中
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        setLocation((screenSize.width - Main.WINDOW_WIDTH)/2,
                0);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        // 难度选择面板
        MenuPanel menuPanel = new MenuPanel(this);
        mainPanel.add(menuPanel, "menu");

        add(mainPanel);
        cardLayout.show(mainPanel, "menu");
        setVisible(true);
    }

    // 由 MenuPanel 调用，开始游戏
    public void startGame(String difficulty) {
        if (game != null) {
            mainPanel.remove(game);
        }
        if (resultPanel != null) {
            mainPanel.remove(resultPanel);
            resultPanel = null;
        }
        switch (difficulty) {
            case "EASY":
                game = new EasyGame(this::onGameOver);
                break;
            case "NORMAL":
                game = new NormalGame(this::onGameOver);
                break;
            case "HARD":
                game = new HardGame(this::onGameOver);
                break;
            default:
                game = new EasyGame(this::onGameOver);
        }
        mainPanel.add(game, "game");
        cardLayout.show(mainPanel, "game");
        game.requestFocusInWindow();
        game.action();
    }

    // 游戏结束回调
    private void onGameOver(int score) {
        // 在 EDT 中切换到结果面板
        SwingUtilities.invokeLater(() -> {
            if (resultPanel != null) {
                mainPanel.remove(resultPanel);
            }
            resultPanel = new ResultPanel(this, game.getDifficulty());
            resultPanel.setScore(score);
            mainPanel.add(resultPanel, "result");
            cardLayout.show(mainPanel, "result");
        });
    }

    // 从结果面板返回菜单
    public void backToMenu() {
        if(game != null){
            mainPanel.remove(game);
            game = null;
        }
        if(resultPanel != null){
            mainPanel.remove(resultPanel);
            resultPanel = null;
        }
        cardLayout.show(mainPanel, "menu");
    }

    // 重新开始游戏（可在结果面板调用）
    public void restartGame(String difficulty) {
        startGame(difficulty);
    }
}