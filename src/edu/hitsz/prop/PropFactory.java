package edu.hitsz.prop;

import edu.hitsz.aircraft.AbstractEnemy;

public class PropFactory {
    public static BaseProp createProp(String type, AbstractEnemy enemy){
        int x = enemy.getLocationX();
        int y = enemy.getLocationY();
        int speedX = 0;
        int speedY = enemy.getSpeedY();   // 继承敌机下落速度，也可改为固定值

        switch (type) {
            case "PropBlood":
                return new PropBlood(x, y, speedX, speedY);
            case "PropBomb":
                return new PropBomb(x, y, speedX, speedY);
            case "PropFreeze":
                return new PropFreeze(x, y, speedX, speedY);
            case "PropBullet":
                return new PropBullet(x, y, speedX, speedY);
            case "PropBulletPlus":
                return new PropBulletPlus(x, y, speedX, speedY);
            default:
                System.err.println("Unknown prop type: " + type);
                return null;
        }
    }
}
