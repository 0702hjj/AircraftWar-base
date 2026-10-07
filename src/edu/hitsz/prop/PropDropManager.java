package edu.hitsz.prop;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.EliteProEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.MobEnemy;

import java.util.LinkedList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class PropDropManager {
    private static final Random random = new Random();

    // 道具类型常量，方便维护
    public static final String PROP_BLOOD = "PropBlood";
    public static final String PROP_BOMB = "PropBomb";
    public static final String PROP_FREEZE = "PropFreeze";
    public static final String PROP_BULLET = "PropBullet";
    public static final String PROP_BULLET_PLUS = "PropBulletPlus";

    // 所有可掉落道具类型数组，用于 Boss 随机抽取
    private static final String[] ALL_PROP_TYPES = {
            PROP_BLOOD, PROP_BOMB, PROP_FREEZE, PROP_BULLET, PROP_BULLET_PLUS
    };

    // 精英敌机掉落概率表：道具类型 -> 概率值（0~1），概率之和可小于1，剩余部分代表不掉落
    private static final Map<Class<?>, Map<String, Double>> DROP_TABLE = new LinkedHashMap<>();

    static {
        // 精英敌机 EliteEnemy
        Map<String, Double> eliteDrop = new LinkedHashMap<>();
        eliteDrop.put(PROP_BLOOD, 0.4);      // 40% 血
        eliteDrop.put(PROP_BULLET_PLUS, 0.05);       // 10% 火力火力
        eliteDrop.put(PROP_BULLET, 0.15);     // 10% 火力
        DROP_TABLE.put(EliteEnemy.class, eliteDrop);

        // 精锐敌机 EliteProEnemy
        Map<String, Double> eliteProDrop = new LinkedHashMap<>();
        eliteProDrop.put(PROP_BLOOD, 0.4);
        eliteProDrop.put(PROP_BOMB, 0.15);
        eliteProDrop.put(PROP_BULLET_PLUS, 0.15);
        eliteProDrop.put(PROP_BULLET, 0.3);
        // 合计 100%，必定掉落一种道具
        DROP_TABLE.put(EliteProEnemy.class, eliteProDrop);

        // 王牌敌机 ElitePlusEnemy
        Map<String, Double> elitePlusDrop = new LinkedHashMap<>();
        elitePlusDrop.put(PROP_BLOOD, 0.3);
        elitePlusDrop.put(PROP_BOMB, 0.2);
        elitePlusDrop.put(PROP_FREEZE, 0.2);
        elitePlusDrop.put(PROP_BULLET, 0.1);
        elitePlusDrop.put(PROP_BULLET_PLUS, 0.2);
        // 合计 100%，必定掉落一种道具
        DROP_TABLE.put(ElitePlusEnemy.class, elitePlusDrop);

        // 如果将来有其他敌机类型，可继续在此添加配置
    }

    /**
     * 根据敌机类型判定掉落道具列表
     * @param enemy 被击毁的敌机
     * @return 生成的道具列表（可能为空）
     */
    public static LinkedList<BaseProp> tryDropProp(AbstractEnemy enemy) {
        LinkedList<BaseProp> propList = new LinkedList<>();

        // 普通敌机不掉落
        if (enemy instanceof MobEnemy) {
            return propList;
        }

        // Boss 敌机固定掉落 3 个随机道具（类型可重复）
        if (enemy instanceof BossEnemy) {
            for (int i = 0; i < 3; i++) {
                String randomType = ALL_PROP_TYPES[random.nextInt(ALL_PROP_TYPES.length)];
                BaseProp prop = PropFactory.createProp(randomType, enemy);
                if (prop != null) {
                    propList.add(prop);
                }
            }
            return propList;
        }

        // 其他敌机按概率表抽取 0 或 1 个道具
        Map<String, Double> dropMap = DROP_TABLE.get(enemy.getClass());
        if (dropMap == null) {
            return propList;   // 未配置的敌机不掉落
        }

        double rand = random.nextDouble();
        double cumulative = 0.0;
        for (Map.Entry<String, Double> entry : dropMap.entrySet()) {
            cumulative += entry.getValue();
            if (rand < cumulative) {
                BaseProp prop = PropFactory.createProp(entry.getKey(), enemy);
                if (prop != null) {
                    propList.add(prop);
                }
                break;   // 最多掉落一个
            }
        }

        return propList;
    }
}