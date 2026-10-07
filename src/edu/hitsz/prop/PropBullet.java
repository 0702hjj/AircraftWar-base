package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.shoot.ScatterShoot;
import edu.hitsz.shoot.Strategy;

/**
 * 火力道具
 * @author hjj0702
 */
public class PropBullet extends BaseProp {

    public PropBullet(int locationX, int locationY, int speedX, int speedY){
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft hero){
        Strategy shootStrategy = new ScatterShoot();
//        hero.setShootStrategy(shootStrategy);
        hero.setTimedShootStrategy(shootStrategy, 20);
    }
}
