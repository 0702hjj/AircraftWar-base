package edu.hitsz.aircraft;

import edu.hitsz.application.PropEventManager;
import edu.hitsz.application.PropObserver;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.prop.BaseProp;
import edu.hitsz.prop.PropFactory;

import java.util.List;

public abstract class AbstractEnemy extends AbstractAircraft implements PropObserver {



    public AbstractEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY,hp);
        PropEventManager.getInstance().register(this);
    }

    @Override
    public void onBomb() {
        reactToBomb();
    }

    @Override
    public void onFreeze(){
        reactToFreeze();
    }

    protected void reactToBomb() {
        vanish();
    }

    protected void reactToFreeze() {
        this.speedX = 0;
        this.speedY = 0;
    }

    @Override
    public void vanish() {
        super.vanish();
        PropEventManager.getInstance().unregister(this);
    }

    public BaseProp prop(String type, AbstractEnemy enemy){
        PropFactory propFactory = new PropFactory();
        return propFactory.createProp(type, enemy);
    }

}
