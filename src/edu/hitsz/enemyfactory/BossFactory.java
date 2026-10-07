package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class BossFactory implements EnemyFactory{

    @Override
    public AbstractEnemy createEnemy(double speedMultiplier, double hpMultiplier){
        int baseHp = AbstractAircraft.getDefaultMaxHp(BossEnemy.class);
        return new BossEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.BOSS_ENEMY_IMAGE.getWidth())),
                (int)(Main.WINDOW_HEIGHT*0.25),
                10,
                0,
                (int) (baseHp * hpMultiplier)
        );
    }

    public AbstractEnemy createBossWithHpBonus(int hpBonus) {
        int baseHp = AbstractEnemy.getDefaultMaxHp(BossEnemy.class);
        return new BossEnemy(
                (int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.BOSS_ENEMY_IMAGE.getWidth())),
                (int) (Main.WINDOW_HEIGHT * 0.25),
                10,
                0,
                baseHp + hpBonus
        );
    }
}