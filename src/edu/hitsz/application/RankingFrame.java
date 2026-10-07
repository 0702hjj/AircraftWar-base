package edu.hitsz.application;

import edu.hitsz.record.GameRecord;
import edu.hitsz.record.RecordDAO;
import edu.hitsz.record.RecordDAOFactory;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class RankingFrame extends JFrame {
    private final String difficulty;
    private final RecordDAO dao;
    private final JTable table;
    private final DefaultTableModel tableModel;
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public RankingFrame(String difficulty) {
        this.difficulty = difficulty;
        this.dao = RecordDAOFactory.getInstance();

        setTitle("排行榜 - " + difficulty);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(500, 400);
        setLocationRelativeTo(null);  // 居中

        // 表格模型：不可编辑
        tableModel = new DefaultTableModel(new String[]{"玩家名", "分数", "时间"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(table);

        // 删除按钮
        JButton deleteButton = new JButton("删除选中记录");
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = table.getSelectedRow();
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(RankingFrame.this,
                            "请先选择一条记录", "提示", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                String playerName = (String) tableModel.getValueAt(selectedRow, 0);
                int score = (int) tableModel.getValueAt(selectedRow, 1);
                // 从原始记录中找到精确对象（简单起见，按玩家名+分数+时间匹配，实际应传递整个对象）
                // 因为表格里没有存时间对象，这里重新 load 全列表，匹配删除
                List<GameRecord> records = dao.findByDifficultyOrderByScore(difficulty);
                GameRecord toDelete = null;
                for (GameRecord r : records) {
                    if (r.getPlayerName().equals(playerName) && r.getScore() == score
                            && r.getTime().format(DTF).equals(tableModel.getValueAt(selectedRow, 2))) {
                        toDelete = r;
                        break;
                    }
                }
                if (toDelete != null) {
                    dao.delete(toDelete);
                    loadRecords();  // 刷新表格
                }
            }
        });

        // 布局
        setLayout(new BorderLayout());
        add(scrollPane, BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel();
        bottomPanel.add(deleteButton);
        add(bottomPanel, BorderLayout.SOUTH);

        loadRecords();
        setVisible(true);
    }

    private void loadRecords() {
        // 清空表格
        tableModel.setRowCount(0);
        List<GameRecord> records = dao.findByDifficultyOrderByScore(difficulty);
        for (GameRecord r : records) {
            tableModel.addRow(new Object[]{
                    r.getPlayerName(),
                    r.getScore(),
                    r.getTime().format(DTF)
            });
        }
    }
}