package edu.hitsz.enemyfactory;

import edu.hitsz.aircraft.AbstractEnemy;

public interface EnemyFactory {
    public abstract AbstractEnemy createEnemy(double speedMutiplier, double hpMulitiplier);
}
