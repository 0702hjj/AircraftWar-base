package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.shoot.DirectShoot;
import edu.hitsz.shoot.Strategy;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * 英雄飞机，游戏玩家操控
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {

    private volatile Strategy shootStrategy;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private ScheduledFuture<?> recoveryTask;

    private volatile static HeroAircraft instance;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new DirectShoot();
    }

    public static HeroAircraft getInstance(int locationX, int locationY, int speedX, int speedY, int hp){
        if(instance == null){
            synchronized (HeroAircraft.class) {
                if (instance == null) {
                    instance = new HeroAircraft(locationX, locationY, speedX, speedY, hp);
                }
            }
        }
        return instance;
    }

    public void setTimedShootStrategy(Strategy strategy, long durationSeconds) {
        setShootStrategy(strategy);
        if(recoveryTask != null && !recoveryTask.isDone()) {
            recoveryTask.cancel(false);
        }
        recoveryTask = scheduler.schedule(() -> setShootStrategy(new DirectShoot()),durationSeconds, TimeUnit.SECONDS);
    }

    public void reset(int locationX,int locationY){
        this.locationX = locationX;
        this.locationY = locationY;
        this.hp = maxHp;
        if(recoveryTask != null && !recoveryTask.isDone()) {
            recoveryTask.cancel(false);
        }
        setShootStrategy(new DirectShoot());
    }

//    //每次射击发射子弹数量
//    //子弹威力
//    //子弹射击方向 (向上发射：-1，向下发射：1)

    @Override
    public int getShootNum(){
        return  1;
    }
    @Override
    public int getPower(){
        return 30;
    }
    @Override
    public int getDirection(){
        return -1;
    }

    public void setShootStrategy(Strategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }


    @Override
    public void forward() {
        // 英雄机由鼠标控制，不通过forward函数移动
    }


    @Override
    public List<BaseBullet> shoot(){
        return shootStrategy.shoot(this);
    }

}
