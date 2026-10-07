package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class EliteFactory implements EnemyFactory{

    @Override
    public AbstractEnemy createEnemy(double speedMultiplier, double hpMultiplier){
        int baseSpeedY = 10;
        int baseHp = AbstractAircraft.getDefaultMaxHp(EliteEnemy.class);
        return new EliteEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.ELITE_ENEMY_IMAGE.getWidth())),
                (int) (Main.WINDOW_HEIGHT *0.05),
                0,
                (int) (baseSpeedY * speedMultiplier),
                (int) (baseHp * speedMultiplier)
        );
    }
}
