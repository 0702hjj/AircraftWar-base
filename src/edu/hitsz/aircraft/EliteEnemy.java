package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.application.PropEventManager;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.shoot.DirectShoot;
import edu.hitsz.shoot.Strategy;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 精英敌机
 * 可射击、掉落道具
 * @author hjj0702
 */


public class EliteEnemy extends AbstractEnemy {



    @Override
    public int getShootNum(){
        return 1;
    }
    @Override
    public int getPower(){
        return 5;
    }
    @Override
    public int getDirection(){
        return 1;
    }

    public EliteEnemy(int locationX, int locationY, int speedX, int speedY, int hp){
        super(locationX, locationY, speedX, speedY, hp);
    }

    @Override
    public  void forward(){
        super.forward();
        if(locationY >= Main.WINDOW_HEIGHT ) {
            vanish();
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        Strategy strategy = new DirectShoot();
        return strategy.shoot(this);
    }

    @Override
    protected void reactToFreeze() {
        final int originalSpeedX = this.speedX;
        final int originalSpeedY = this.speedY;
        this.speedX = 0;
        this.speedY = 0;
        PropEventManager.getInstance().schedule(() -> {
            if(notValid()) return;
            this.speedX = originalSpeedX;
            this.speedY = originalSpeedY;
        },4,TimeUnit.SECONDS);
    }

}
