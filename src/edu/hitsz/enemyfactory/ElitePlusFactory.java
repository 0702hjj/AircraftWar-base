
package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.EliteProEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class ElitePlusFactory implements EnemyFactory{

    @Override
    public AbstractEnemy createEnemy(double speedMultiplier,double hpMultiplier){
        int baseSpeedX = 4;
        int baseSpeedY = 5;
        int baseHp = AbstractAircraft.getDefaultMaxHp(ElitePlusEnemy.class);
        return new ElitePlusEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.ELITE_PLUS_ENEMY_IMAGE.getWidth())),
                (int) (Main.WINDOW_HEIGHT *0.05),
                (int) (baseSpeedX * speedMultiplier),
                (int) (baseSpeedY * speedMultiplier),
                (int) (baseHp * hpMultiplier)
        );
    }
}