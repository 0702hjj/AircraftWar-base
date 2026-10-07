package edu.hitsz.application;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.enemyfactory.BossFactory;

import java.awt.image.BufferedImage;

public class NormalGame extends Game {
    private int timeCounter = 0;       // 帧计数

    public NormalGame(GameOverCallback callback) {
        super(callback);
        this.enemySpawnCycle = 20;
        this.heroShootCycle = 20;
        this.enemyShootCycle = 20;
        this.bossScoreThreshold = 500;
    }

    @Override
    protected void onBossDestroyed() {
        bossScoreThreshold += 500;
        System.out.println("[普通难度] Boss清除，下次出现阈值提升至：" + bossScoreThreshold);
    }

    @Override
    protected BufferedImage getBackgroundImage() {
        return ImageManager.BACKGROUND_IMAGE_NORMAL;
    }

    @Override
    protected String getDifficultyName() {
        return "NORMAL";
    }

    @Override
    protected boolean shouldSpawnBoss() {
        return !bossAlive && score >= bossScoreThreshold;
    }

    @Override
    protected void updateDifficulty() {
        timeCounter++;
        // 每 500 帧（20秒）递进一次
        if (timeCounter % 500 == 0) {
            // 减小敌机产生周期（下限 10 帧）
            if (enemySpawnCycle > 10) {
                enemySpawnCycle = Math.max(10, enemySpawnCycle - 2);
                System.out.println("[普通难度] 敌机产生周期缩短为 " + enemySpawnCycle + " 帧");
            }
            // 提升速度倍率
            if (speedMultiplier < 2.0) {
                speedMultiplier = Math.min(2.0, speedMultiplier + 0.1);
                System.out.println("[普通难度] 敌机速度倍率提升至 " + String.format("%.1f", speedMultiplier));
            }
            // 提升血量倍率
            if (hpMultiplier < 2.5) {
                hpMultiplier = Math.min(2.5, hpMultiplier + 0.15);
                System.out.println("[普通难度] 敌机血量倍率提升至 " + String.format("%.1f", hpMultiplier));
            }
        }
    }

    @Override
    protected void spawnBoss(){
        BossFactory bf = (BossFactory) bossFactory;
        AbstractEnemy boss = bf.createBossWithHpBonus(0);
        enemyAircrafts.add(boss);
        bossAlive = true;
        AudioManager.getInstance().stopBGM();
        AudioManager.getInstance().playBossBGM();
        System.out.println("Boss：普通难度，固定血量");
    }
}