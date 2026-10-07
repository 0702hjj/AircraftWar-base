package edu.hitsz.application;

import edu.hitsz.record.GameRecord;
import edu.hitsz.record.RecordDAO;
import edu.hitsz.record.RecordDAOFactory;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ResultPanel extends JPanel {
    private final GameFrame frame;
    private JTextField nameField;
    private JLabel scoreLabel;
    private JTable table;
    private DefaultTableModel tableModel;
    private RecordDAO dao = RecordDAOFactory.getInstance();
    private DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private String currentDifficulty;
    private int currentScore;

    private JButton saveBtn;
    private JButton skipBtn;
    private JButton deleteBtn;
    private JButton backBtn;
    private JButton restartBtn;

    private Boolean choiceMade = false;

    public ResultPanel(GameFrame frame, String difficulty) {
        this.frame = frame;
        this.currentDifficulty = difficulty;
        setLayout(new BorderLayout(10, 10));

        // 顶部：得分和姓名输入
        JPanel topPanel = new JPanel(new FlowLayout());
        scoreLabel = new JLabel("SCORE: 0");
        nameField = new JTextField(10);
        saveBtn = new JButton("保存记录");
        skipBtn = new JButton("不保存");
        saveBtn.addActionListener(this::saveRecord);
        skipBtn.addActionListener(this::skipSave);
        topPanel.add(scoreLabel);
        topPanel.add(new JLabel("姓名:"));
        topPanel.add(nameField);
        topPanel.add(saveBtn);
        topPanel.add(skipBtn);
        add(topPanel, BorderLayout.NORTH);

        // 中间：排行榜表格
        tableModel = new DefaultTableModel(new String[]{"玩家", "分数", "时间"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // 底部：按钮（删除记录、返回菜单）
        JPanel bottomPanel = new JPanel(new FlowLayout());
        deleteBtn = new JButton("删除选中记录");
        deleteBtn.addActionListener(this::deleteRecord);
        backBtn = new JButton("返回主菜单");
        backBtn.addActionListener(e -> frame.backToMenu());
        restartBtn = new JButton("再玩一局");
        restartBtn.addActionListener(e -> frame.restartGame(currentDifficulty));

        bottomPanel.add(deleteBtn);
        bottomPanel.add(restartBtn);
        bottomPanel.add(backBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        setOperationButtonsEnabled(false);

        refreshData(difficulty);
    }

    public void setScore(int score) {
        this.currentScore = score;
        scoreLabel.setText("SCORE: " + score);
    }

    public void refreshData(String difficulty) {
        this.currentDifficulty = difficulty;
        tableModel.setRowCount(0);
        List<GameRecord> records = dao.findByDifficultyOrderByScore(difficulty);
        for (GameRecord r : records) {
            tableModel.addRow(new Object[]{
                    r.getPlayerName(),
                    r.getScore(),
                    r.getTime().format(dtf)
            });
        }
    }

    private void saveRecord(ActionEvent e) {
        if(choiceMade) return;
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请命名");
            return;
        }
        GameRecord record = new GameRecord(name, currentScore, LocalDateTime.now(), currentDifficulty);
        dao.save(record);
        refreshData(currentDifficulty);
        // 禁用保存按钮，防止重复保存
        completeChoice();
    }

    private void skipSave(ActionEvent e) {
        if(choiceMade) return;
        completeChoice();
        refreshData(currentDifficulty);
    }

    private void completeChoice(){
        choiceMade = true;
        nameField.setEnabled(false);
        saveBtn.setEnabled(false);
        skipBtn.setEnabled(false);
        setOperationButtonsEnabled(true);
    }

    private void setOperationButtonsEnabled(boolean enabled) {
        deleteBtn.setEnabled(enabled);
        restartBtn.setEnabled(enabled);
        backBtn.setEnabled(enabled);
    }

    private void deleteRecord(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "请先选择一条记录");
            return;
        }
        String player = (String) tableModel.getValueAt(row, 0);
        int score = (int) tableModel.getValueAt(row, 1);
        String timeStr = (String) tableModel.getValueAt(row, 2);

        // 通过全表匹配找到完整的 GameRecord 对象
        List<GameRecord> records = dao.findByDifficultyOrderByScore(currentDifficulty);
        GameRecord toDelete = records.stream()
                .filter(r -> r.getPlayerName().equals(player)
                        && r.getScore() == score
                        && r.getTime().format(dtf).equals(timeStr))
                .findFirst().orElse(null);
        if (toDelete != null) {
            dao.delete(toDelete);
            refreshData(currentDifficulty);
        }
    }
}