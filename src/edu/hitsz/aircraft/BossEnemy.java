package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.shoot.LoopShoot;
import edu.hitsz.shoot.Strategy;

import java.util.List;

public class BossEnemy extends AbstractEnemy {
    

    @Override
    public int getShootNum(){
        return 20;
    }
    @Override
    public int getPower(){
        return 5;
    }
    @Override
    public int getDirection(){
        return 0;
    }

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp){
        super(locationX, locationY, speedX, speedY, hp);
    }



    @Override
    public List<BaseBullet> shoot() {
        Strategy strategy = new LoopShoot();
        return strategy.shoot(this);
    }

    @Override
    protected void reactToBomb() {}

    @Override
    protected void reactToFreeze() {}

}