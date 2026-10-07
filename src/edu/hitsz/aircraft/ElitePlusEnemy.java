package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.application.PropEventManager;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.shoot.DirectShoot;
import edu.hitsz.shoot.ScatterShoot;
import edu.hitsz.shoot.Strategy;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class ElitePlusEnemy extends AbstractEnemy {


    @Override
    public int getShootNum(){
        return 3;
    }
    @Override
    public int getPower(){
        return 5;
    }
    @Override
    public int getDirection(){
        return 1;
    }

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp){
        super(locationX, locationY, speedX, speedY, hp);
    }

    @Override
    public void forward(){
        super.forward();
        if(locationY >= Main.WINDOW_HEIGHT){
            vanish();
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        Strategy strategy = new ScatterShoot();
        return strategy.shoot(this);
    }

    @Override
    protected void reactToBomb() {
        decreaseHp(20);
    }

    @Override
    protected void reactToFreeze() {
        final int originalSpeedX = this.speedX;
        final int originalSpeedY = this.speedY;
        this.speedX = originalSpeedX / 2;
        this.speedY = originalSpeedY / 2;
        PropEventManager.getInstance().schedule(() -> {
            if(notValid()) return;
            this.speedY = originalSpeedY;
            this.speedX = originalSpeedX;
        }, 5, TimeUnit.SECONDS);
    }

}