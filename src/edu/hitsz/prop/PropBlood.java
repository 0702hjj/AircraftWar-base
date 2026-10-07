package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 回血道具
 * @author hjj0702
 */
public class PropBlood extends BaseProp{

    public PropBlood(int locationX, int locationY, int speedX, int speedY){
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft hero){
        int maxHp = hero.getMaxHp();
        int hp = hero.getHp();
        if(hp == maxHp){
        } else if (hp <= maxHp - 10){
            hero.decreaseHp(-10);
        } else {
            hero.decreaseHp(hp - maxHp);
        }
    }


}
