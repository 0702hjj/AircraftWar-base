package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class MobFactory implements EnemyFactory{


    @Override
    public AbstractEnemy createEnemy(double speedMultiplier, double hpMultiplier){
        int baseSpeedY = 10;
        int baseHp = AbstractAircraft.getDefaultMaxHp(MobEnemy.class);
        return new MobEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Main.WINDOW_HEIGHT *0.05),
                0,
                (int)(baseSpeedY * speedMultiplier),
                (int)(baseHp * hpMultiplier)
        );
    }
}
