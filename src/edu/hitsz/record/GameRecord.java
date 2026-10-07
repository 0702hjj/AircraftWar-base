package edu.hitsz.record;

import java.time.LocalDateTime;

public class GameRecord {
    private LocalDateTime time;
    private String playerName;
    private String difficulty;
    private int score;


    public GameRecord (String playerName,int score,LocalDateTime time,String difficulty){
        this.playerName = playerName;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }

    public String getDifficulty(){ return difficulty; }
    public String getPlayerName(){ return playerName; }
    public int getScore(){ return score; }
    public LocalDateTime getTime(){ return time; }
}
