package edu.hitsz.application;

import java.awt.image.BufferedImage;

public class EasyGame extends Game{
    public EasyGame(GameOverCallback callback) {
        super(callback);
        this.enemyMaxNumber =5;
        this.enemySpawnCycle = 25;
        this.heroShootCycle = 18;
        this.enemyShootCycle = 22;
        this.bossScoreThreshold = Integer.MAX_VALUE;
    }

    @Override
    protected BufferedImage getBackgroundImage() {
        return ImageManager.BACKGROUND_IMAGE_EASY;
    }

    @Override
    protected String getDifficultyName() {
        return "EASY";
    }

    @Override
    protected boolean shouldSpawnBoss() {
        return false;
    }
}
