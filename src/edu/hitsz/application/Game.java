package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.prop.BaseProp;
import edu.hitsz.enemyfactory.*;
import edu.hitsz.prop.PropDropManager;
import edu.hitsz.record.GameRecord;
import edu.hitsz.record.RecordDAO;
import edu.hitsz.record.RecordDAOFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
//import java.util.Timer;
import javax.swing.Timer;
import java.util.TimerTask;
import java.util.concurrent.*;

public abstract class Game extends JPanel {

    // 工厂（由子类初始化）
    protected EnemyFactory mobFactory;
    protected EnemyFactory eliteFactory;
    protected EnemyFactory eliteProFactory;
    protected EnemyFactory elitePlusFactory;
    protected BossFactory bossFactory;

    private int backGroundTop = 0;

//    private final Timer timer;
//    private final int timeInterval = 40;
    private javax.swing.Timer gameTimer;
    private final int timeInterval = 40;

    protected final HeroAircraft heroAircraft;
    protected final List<AbstractEnemy> enemyAircrafts;
    protected final List<BaseBullet> heroBullets;
    protected final List<BaseBullet> enemyBullets;
    protected final List<BaseProp> eliteProps;

    // ===== 难度相关参数（子类可根据需要调整初始值） =====
    protected int enemyMaxNumber = 5;
    protected double enemySpawnCycle = 20;
    protected double heroShootCycle = 20;
    protected double enemyShootCycle = 20;
    protected int bossScoreThreshold = 500;

    // 难度系数（子类 updateDifficulty 中修改）
    protected double speedMultiplier = 1.0;
    protected double hpMultiplier = 1.0;

    // 计数器
    protected int enemySpawnCounter = 0;
    protected int heroShootCounter = 0;
    protected int enemyShootCounter = 0;

    // Boss 存活标记
    protected boolean bossAlive = false;

    // 分数
    protected int score = 0;

    private boolean gameOverFlag = false;

    // 难度名称（由子类提供）
    protected abstract String getDifficultyName();

    // 背景图片（由子类提供）
    protected abstract BufferedImage getBackgroundImage();

    // 回调接口
    @FunctionalInterface
    public interface GameOverCallback {
        void onGameOver(int score);
    }
    protected final GameOverCallback callback;

    public Game(GameOverCallback callback) {
        this.callback = callback;
        heroAircraft = HeroAircraft.getInstance(
                Main.WINDOW_WIDTH / 2,
                Main.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight(),
                0, 0, 100);
        heroAircraft.reset(
                Main.WINDOW_WIDTH / 2,
                Main.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight()
        );

        enemyAircrafts = new LinkedList<>();
        heroBullets = new LinkedList<>();
        enemyBullets = new LinkedList<>();
        eliteProps = new LinkedList<>();

        new HeroController(this, heroAircraft);
        this.gameTimer = new javax.swing.Timer(timeInterval, e -> executeFrame());
        this.gameTimer.setCoalesce(false);
        initFactories();

    }
    protected void initFactories() {
        this.mobFactory = new MobFactory();
        this.eliteFactory = new EliteFactory();
        this.eliteProFactory = new EliteProFactory();
        this.elitePlusFactory = new ElitePlusFactory();
        this.bossFactory = new BossFactory();
    }

    /**
     * 模板方法：启动游戏循环
     */
    public final void action() {
        PropEventManager.getInstance().clearAll();
        AudioManager.getInstance().playBGM();
        gameTimer.start();
//        TimerTask task = new TimerTask() {
//            @Override
//            public void run() {
//                executeFrame();
//            }
//        };
//        timer.schedule(task, 0, timeInterval);
    }

    /**
     * 帧逻辑（模板方法的核心骨架）
     */
    private void executeFrame() {
        updateDifficulty();       // ① 难度递进（钩子）
        spawnEnemies();           // ② 生成敌机（含Boss）
        shootAction();
        bulletsMoveAction();
        aircraftsMoveAction();
        propsMoveAction();
        crashCheckAction();
        postProcessAction();
        repaint();
        checkResultAction();
    }

    // -------------- 难度更新（钩子，子类覆写） --------------
    protected void updateDifficulty() {
        // 默认空实现
    }

    // -------------- 敌机生成 --------------
    protected void spawnEnemies() {
        enemySpawnCounter++;
        if (enemySpawnCounter >= enemySpawnCycle) {
            enemySpawnCounter = 0;

            // 优先Boss
            if (shouldSpawnBoss()) {
                spawnBoss();
            }
            // 普通敌机
            else if (!bossAlive && enemyAircrafts.size() < enemyMaxNumber) {
                spawnCommonEnemy();
            }
        }
    }

    protected abstract boolean shouldSpawnBoss();

    protected void spawnBoss() {
        BossFactory bf = (BossFactory) bossFactory;
        AbstractEnemy boss = bf.createEnemy(speedMultiplier, hpMultiplier);
        enemyAircrafts.add(boss);
        bossAlive = true;
        AudioManager.getInstance().stopBGM();
        AudioManager.getInstance().playBossBGM();
        System.out.println("Boss 出现！");
    }

    protected void spawnCommonEnemy() {
        double rand = Math.random();
        EnemyFactory factory;
        if (rand < 0.5) factory = mobFactory;
        else if (rand < 0.75) factory = eliteFactory;
        else if (rand < 0.875) factory = eliteProFactory;
        else factory = elitePlusFactory;
        enemyAircrafts.add(factory.createEnemy(speedMultiplier, hpMultiplier));
    }

    // Boss 被击败后的钩子
    protected void onBossDestroyed() {}

    // -------------- 射击（区分英雄/敌机周期） ---------------
    protected void shootAction() {
        heroShootCounter++;
        enemyShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            for (AbstractEnemy enemy : enemyAircrafts) {
                enemyBullets.addAll(enemy.shoot());
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) bullet.forward();
        for (BaseBullet bullet : enemyBullets) bullet.forward();
    }

    private void aircraftsMoveAction() {
        for (AbstractEnemy enemy : enemyAircrafts) enemy.forward();
    }

    private void propsMoveAction() {
        for (BaseProp prop : eliteProps) prop.forward();
    }

    // -------------- 碰撞检测（基本逻辑不变，增加 Boss 死亡处理） --------------
    private void crashCheckAction() {
        // 敌机子弹攻击英雄
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid() || heroAircraft.notValid()) continue;
            if (heroAircraft.crash(bullet)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) continue;
            for (AbstractEnemy enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) continue;
                if (enemyAircraft.crash(bullet)) {
                    AudioManager.getInstance().playBulletHit();
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        // Boss 死亡
                        if (enemyAircraft instanceof BossEnemy) {
                            bossAlive = false;
                            AudioManager.getInstance().stopBossBGM();
                            AudioManager.getInstance().playBGM();
                            onBossDestroyed();   // 困难模式增加血量递增等
                        }
                        // 掉落道具
                        LinkedList<BaseProp> drops = PropDropManager.tryDropProp(enemyAircraft);
                        eliteProps.addAll(drops);
                        // 分数
                        score += (enemyAircraft instanceof MobEnemy) ? 10 : 20;
                    }
                }
                // 英雄与敌机相撞
                if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                    enemyAircraft.vanish();
                    heroAircraft.decreaseHp(Integer.MAX_VALUE);
                }
            }
        }

        // 英雄获得道具
        for (BaseProp prop : eliteProps) {
            if (prop.notValid()) continue;
            if (heroAircraft.crash(prop)) {
                AudioManager.getInstance().playGetSupply();
                prop.activate(heroAircraft);
                prop.vanish();
            }
        }
    }

    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        eliteProps.removeIf(AbstractFlyingObject::notValid);
    }

    private void checkResultAction() {
        if (heroAircraft.getHp() <= 0 && !gameOverFlag) {
//            timer.cancel();
            if(gameTimer != null && gameTimer.isRunning()){
                gameTimer.stop();
            }
            gameOverFlag = true;
            AudioManager.getInstance().reset();
            AudioManager.getInstance().playGameOver();
            System.out.println("Game Over!");
            if (callback != null) {
                callback.onGameOver(score);
            }
        }
    }

    // -------------- 绘制 --------------
    @Override
    protected void paintComponent(Graphics g){
//    public void paint(Graphics g) {
//        super.paint(g);

        g.drawImage(getBackgroundImage(), 0, this.backGroundTop - Main.WINDOW_HEIGHT, null);
        g.drawImage(getBackgroundImage(), 0, this.backGroundTop, null);
        this.backGroundTop += 1;
        if (this.backGroundTop == Main.WINDOW_HEIGHT) {
            this.backGroundTop = 0;
        }

        paintImageWithPositionRevised(g, enemyBullets);
        paintImageWithPositionRevised(g, heroBullets);
        paintImageWithPositionRevised(g, enemyAircrafts);
        paintImageWithPositionRevised(g, eliteProps);

        g.drawImage(ImageManager.HERO_IMAGE,
                heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2,
                heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2, null);

        paintScoreAndLife(g);

        Toolkit.getDefaultToolkit().sync();
    }

    private void paintImageWithPositionRevised(Graphics g, List<? extends AbstractFlyingObject> objects) {
        if (objects.isEmpty()) return;
        for (AbstractFlyingObject obj : objects) {
            BufferedImage image = obj.getImage();
            assert image != null;
            g.drawImage(image, obj.getLocationX() - image.getWidth() / 2,
                    obj.getLocationY() - image.getHeight() / 2, null);
        }
    }

    private void paintScoreAndLife(Graphics g) {
        int x = 10, y = 25;
        g.setColor(Color.RED);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("SCORE: " + this.score, x, y);
        y += 20;
        g.drawString("LIFE: " + this.heroAircraft.getHp(), x, y);
        y += 20;
        g.drawString("DIFFICULTY: " + getDifficultyName(), x, y);
    }

    public String getDifficulty() {
        return getDifficultyName();
    }
}