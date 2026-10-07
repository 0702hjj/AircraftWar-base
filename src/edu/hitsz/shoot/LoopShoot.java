package edu.hitsz.shoot;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

public class LoopShoot implements Strategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        int power = aircraft.getPower();
        int shootNum = aircraft.getShootNum();
        if(shootNum < 20)shootNum = 12;
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY();
        double bulletSpeed = 5.0;          // 子弹基础速率（可调整）
        double startRadius = 20.0;         // 从飞机边缘发射的偏移半径
        double deltaAngle = 2 * Math.PI / shootNum;  // 角度间隔
        BaseBullet bullet;
        for(int i=0; i<shootNum; i++){
            // 子弹发射位置相对飞机位置向前偏移
            // 多个子弹横向分散
            if(aircraft instanceof HeroAircraft){
                bullet = new HeroBullet(
                        (int)(x + startRadius * Math.cos(i * deltaAngle)),
                        (int)(y + startRadius * Math.sin(i * deltaAngle)),
                        (int)(bulletSpeed * Math.cos(i * deltaAngle - Math.PI / 4)),
                        (int)(bulletSpeed * Math.sin(i * deltaAngle - Math.PI / 4)),
                        power
                );
            }else{
                bullet = new EnemyBullet(
                        (int)(x + startRadius * Math.cos(i * deltaAngle)),
                        (int)(y + startRadius * Math.sin(i * deltaAngle)),
                        (int)(bulletSpeed * Math.cos(i * deltaAngle - Math.PI / 4)),
                        (int)(bulletSpeed * Math.sin(i * deltaAngle - Math.PI / 4)),
                        power
                );
            }
            res.add(bullet);
        }
        return res;
    }
}
