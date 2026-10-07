package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.PropEventManager;

/**
 * 冰冻道具
 * @author hjj0702
 */
public class PropFreeze extends BaseProp {

    public PropFreeze(int locationX, int locationY, int speedX, int speedY){
        super(locationX, locationY, speedX, speedY);
    }
    @Override
    public void activate(HeroAircraft hero){
        PropEventManager.getInstance().fireFreeze();
        System.out.println("freeze active");
    }
}