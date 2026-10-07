package edu.hitsz.prop;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.shoot.LoopShoot;
import edu.hitsz.shoot.Strategy;

/**
 * 火力道具
 * @author hjj0702
 */
public class PropBulletPlus extends BaseProp {

    public PropBulletPlus(int locationX, int locationY, int speedX, int speedY){
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft hero){
        Strategy shootStrategy = new LoopShoot();
        hero.setTimedShootStrategy(shootStrategy, 20);
        //        hero.setShootStrategy(shootStrategy);
    }
}