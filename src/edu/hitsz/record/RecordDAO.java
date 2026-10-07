package edu.hitsz.record;


import java.time.LocalDateTime;
import java.util.List;

public interface RecordDAO {
    void save(GameRecord record);

    void delete(GameRecord record);

    void deleteByPlayerAndTime(String playerName, LocalDateTime time);

    List<GameRecord> findByDifficultyOrderByScore(String difficulty);

    int countByDifficulty(String difficulty);
}
