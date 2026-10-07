package edu.hitsz.application;


import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.enemyfactory.BossFactory;

import java.awt.image.BufferedImage;

public class HardGame extends Game {
    private int timeCounter = 0;
    private int bossKilledCount = 0;  // Boss 击杀计数，用于血量递增

    public HardGame(GameOverCallback callback) {
        super(callback);
        this.enemySpawnCycle = 18;     // 初始更短
        this.heroShootCycle = 18;
        this.enemyShootCycle = 18;
        this.bossScoreThreshold = 500;
        this.enemyMaxNumber = 5;
    }

    @Override
    protected BufferedImage getBackgroundImage() {
        return ImageManager.BACKGROUND_IMAGE_HARD;
    }

    @Override
    protected String getDifficultyName() {
        return "HARD";
    }

    @Override
    protected boolean shouldSpawnBoss() {
        return !bossAlive && score >= bossScoreThreshold;
    }

    @Override
    protected void spawnBoss() {
        BossFactory bf = (BossFactory) bossFactory;
        // 血量 = 基础血量 * hpMultiplier + boss 额外加成
        int hpBonus = bossKilledCount * 100;
        AbstractEnemy boss = bf.createBossWithHpBonus(hpBonus);
        enemyAircrafts.add(boss);
        bossAlive = true;
        AudioManager.getInstance().stopBGM();
        AudioManager.getInstance().playBossBGM();
        System.out.println("[困难难度] 召唤 Boss (第" + (bossKilledCount+1) + "次)，额外血量+" + (hpBonus));
    }

    @Override
    protected void onBossDestroyed() {
        bossKilledCount++;
        // 每次击败 Boss 后提高下一次的分数阈值
        bossScoreThreshold += 500;
    }

    @Override
    protected void updateDifficulty() {
        timeCounter++;
        // 每隔 400 帧（16秒）递进一次，比普通模式更频繁
        if (timeCounter % 400 == 0) {
            // 敌机产生周期
            if (enemySpawnCycle > 8) {
                enemySpawnCycle = Math.max(8, enemySpawnCycle - 2);
                System.out.println("[困难难度] 敌机产生周期缩短为 " + enemySpawnCycle + " 帧");
            }
            // 速度倍率
            if (speedMultiplier < 2.5) {
                speedMultiplier = Math.min(2.5, speedMultiplier + 0.15);
                System.out.println("[困难难度] 敌机速度倍率提升至 " + String.format("%.1f", speedMultiplier));
            }
            // 血量倍率
            if (hpMultiplier < 3.0) {
                hpMultiplier = Math.min(3.0, hpMultiplier + 0.2);
                System.out.println("[困难难度] 敌机血量倍率提升至 " + String.format("%.1f", hpMultiplier));
            }
            // 英雄射击周期
            if (heroShootCycle > 10) {
                heroShootCycle = Math.max(10, heroShootCycle - 1);
                System.out.println("[困难难度] 英雄射击周期缩短为 " + heroShootCycle + " 帧");
            }
            // 敌机射击周期
            if (enemyShootCycle > 10) {
                enemyShootCycle = Math.max(10, enemyShootCycle - 1);
                System.out.println("[困难难度] 敌机射击周期缩短为 " + enemyShootCycle + " 帧");
            }
        }
        // 每 1200 帧（48秒）增加敌机最大数量
        if (timeCounter % 1200 == 0 && enemyMaxNumber < 10) {
            enemyMaxNumber++;
            System.out.println("[困难难度] 敌机最大数量增加为 " + enemyMaxNumber);
        }
    }
}