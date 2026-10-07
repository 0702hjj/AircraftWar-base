package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.AudioManager;
import edu.hitsz.application.PropEventManager;

/**
 * 炸弹道具
 * @author hjj0702
 */
public class PropBomb extends BaseProp {

    public PropBomb(int locationX, int locationY, int speedX, int speedY){
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft hero){
        AudioManager.getInstance().playBombExplosion();
        PropEventManager.getInstance().fireBomb();
        System.out.println("Bomb active");
    }
}