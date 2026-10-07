package edu.hitsz.bullet;

import edu.hitsz.application.PropEventManager;
import edu.hitsz.application.PropObserver;

import java.util.concurrent.TimeUnit;

/**
 * 敌机子弹
 * @Author hitsz
 */
public class EnemyBullet extends BaseBullet implements PropObserver {

    public EnemyBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
        PropEventManager.getInstance().register(this);
    }

    @Override
    public void onBomb() {
        vanish();
    }

    @Override
    public void onFreeze() {
        setFrozen(true);
        PropEventManager.getInstance().schedule(() -> {
            if(notValid()) return;
            setFrozen(false);
        }, 5, TimeUnit.SECONDS);
    }

    @Override
    public void vanish() {
        super.vanish();
        PropEventManager.getInstance().unregister(this);
    }

}
