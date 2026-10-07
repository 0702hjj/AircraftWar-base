package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.EliteProEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class EliteProFactory implements EnemyFactory{

    @Override
    public AbstractEnemy createEnemy(double speedMultiplier, double hpMultiplier){
        int baseSpeedX = 2;
        int baseSpeedY = 5;
        int baseHp = AbstractAircraft.getDefaultMaxHp(EliteProEnemy.class);
        return new EliteProEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.ELITE_PRO_ENEMY_IMAGE.getWidth())),
                (int) (Main.WINDOW_HEIGHT *0.05),
                (int)(baseSpeedX * speedMultiplier),
                (int)(baseSpeedY * speedMultiplier),
                (int)(baseHp * hpMultiplier)
        );
    }
}
