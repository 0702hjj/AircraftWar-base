package edu.hitsz.record;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class RecordDAOImpl implements RecordDAO {
    private static final String DATA_DIR = "data/";
    private static final String FILE_PREFIX = "records_";
    private static final String FILE_SUFFIX = ".csv";          // 改用 CSV 后缀
    private static final String DELIMITER = "\t";               // 制表符分隔，避免玩家名中含逗号
    private static final DateTimeFormatter DTF = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private final Object lock = new Object();

    public RecordDAOImpl() {
        // 自动创建数据目录（如不存在）
        File dir = new File(DATA_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            System.err.println("无法创建数据目录: " + dir.getAbsolutePath());
        }
    }

    private String getFilePath(String difficulty) {
        return DATA_DIR + FILE_PREFIX + difficulty.toUpperCase() + FILE_SUFFIX;
    }

    // ---------- 核心读写 ----------
    private List<GameRecord> loadFromFile(String filePath) {
        List<GameRecord> list = new ArrayList<>();
        File file = new File(filePath);
        if (!file.exists()) {
            return list;            // 文件不存在，返回空列表，后续保存时会自动创建
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split(DELIMITER, -1);   // -1 保留空字段
                if (parts.length != 4) {
                    System.err.println("跳过格式错误的行: " + line);
                    continue;
                }
                try {
                    LocalDateTime time = LocalDateTime.parse(parts[0], DTF);
                    String playerName = parts[1];
                    String difficulty = parts[2];
                    int score = Integer.parseInt(parts[3]);
                    list.add(new GameRecord(playerName, score, time, difficulty));
                } catch (Exception e) {
                    System.err.println("跳过损坏的行: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("读取文件出错："+ e.getMessage());
        }
        return list;
    }

    private void saveToFile(List<GameRecord> list, String filePath) {
        // FileWriter 会自动创建文件（若不存在）
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            for (GameRecord r : list) {
                writer.write(String.join(DELIMITER,
                        r.getTime().format(DTF),
                        r.getPlayerName(),
                        r.getDifficulty(),
                        String.valueOf(r.getScore())));
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("保存文件错误："+e.getMessage());
        }
    }

    // ---------- 动态扫描所有难度文件 ----------
    private List<String> getAllDifficultyFiles() {
        File dir = new File(DATA_DIR);
        File[] files = dir.listFiles((d, name) ->
                name.startsWith(FILE_PREFIX) && name.endsWith(FILE_SUFFIX));
        if (files == null) return Collections.emptyList();
        return Arrays.stream(files).map(File::getName).collect(Collectors.toList());
    }

    // ---------- 接口方法实现 ----------
    @Override
    public void save(GameRecord record) {
        synchronized (lock) {
            String filePath = getFilePath(record.getDifficulty());
            List<GameRecord> records = loadFromFile(filePath);
            records.add(record);
            saveToFile(records, filePath);      // 保存时文件自动创建
        }
    }

    @Override
    public void delete(GameRecord record) {
        synchronized (lock) {
            String filePath = getFilePath(record.getDifficulty());
            List<GameRecord> records = loadFromFile(filePath);
            boolean removed = records.removeIf(r ->
                    r.getPlayerName().equals(record.getPlayerName()) &&
                            r.getTime().equals(record.getTime()) &&
                            r.getScore() == record.getScore());
            if (removed) {
                saveToFile(records, filePath);
            }
        }
    }

    @Override
    public void deleteByPlayerAndTime(String playerName, LocalDateTime time) {
        synchronized (lock) {
            for (String fileName : getAllDifficultyFiles()) {
                String filePath = DATA_DIR + fileName;
                List<GameRecord> records = loadFromFile(filePath);
                boolean removed = records.removeIf(r ->
                        r.getPlayerName().equals(playerName) && r.getTime().equals(time));
                if (removed) {
                    saveToFile(records, filePath);
                }
            }
        }
    }

    @Override
    public List<GameRecord> findByDifficultyOrderByScore(String difficulty) {
        synchronized (lock) {
            List<GameRecord> records = loadFromFile(getFilePath(difficulty));
            records.sort(Comparator.comparingInt(GameRecord::getScore).reversed());
            return records;
        }
    }

    @Override
    public int countByDifficulty(String difficulty) {
        synchronized (lock) {
            return loadFromFile(getFilePath(difficulty)).size();
        }
    }
}