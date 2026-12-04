package edu.hitsz.core

import kotlin.random.Random

fun interface EnemyFactory {
    fun create(random: Random, speed: Float, hp: Float): EnemyAircraft
}

/** 参数化工厂复用五种敌机的构造流程，差异通过类型安全的枚举配置。 */
class ConfiguredEnemyFactory(private val sprite: Sprite, private val bossBonus: Int = 0) : EnemyFactory {
    override fun create(random: Random, speed: Float, hp: Float): EnemyAircraft {
        val half = sprite.width / 2
        val x = half + random.nextFloat() * (World.WIDTH - sprite.width)
        val vx = when (sprite) { Sprite.ELITE_PRO -> 2f; Sprite.ELITE_PLUS -> 4f; Sprite.BOSS -> 10f; else -> 0f }
        val vy = when (sprite) { Sprite.BOSS -> 0f; Sprite.ELITE_PRO, Sprite.ELITE_PLUS -> 5f; else -> 10f }
        val strategy = when (sprite) { Sprite.BOSS -> LoopShoot; Sprite.ELITE_PLUS -> ScatterShoot; else -> DirectShoot }
        val num = when (sprite) { Sprite.MOB -> 0; Sprite.ELITE_PRO -> 2; Sprite.ELITE_PLUS -> 3; Sprite.BOSS -> 20; else -> 1 }
        return EnemyAircraft(x, if (sprite == Sprite.BOSS) World.HEIGHT * .25f else World.HEIGHT * .05f,
            vx * if (sprite == Sprite.BOSS) 1f else speed, vy * speed, sprite,
            if (sprite == Sprite.BOSS) 300 + bossBonus else (30 * hp).toInt(), strategy, num)
    }
}

object PropDropManager {
    fun drop(enemy: EnemyAircraft, random: Random): List<Prop> {
        if (enemy.sprite == Sprite.MOB) return emptyList()
        if (enemy.sprite == Sprite.BOSS) return List(3) { i ->
            Prop((enemy.x + (i - 1) * 38).coerceIn(20f, World.WIDTH - 20), enemy.y,
                PropType.values()[random.nextInt(5)])
        }
        val table = when (enemy.sprite) {
            Sprite.ELITE -> listOf(PropType.BLOOD to .4f, PropType.FIRE_PLUS to .05f, PropType.FIRE to .15f)
            Sprite.ELITE_PRO -> listOf(PropType.BLOOD to .4f, PropType.BOMB to .15f, PropType.FIRE_PLUS to .15f, PropType.FIRE to .3f)
            else -> listOf(PropType.BLOOD to .3f, PropType.BOMB to .2f, PropType.FREEZE to .2f, PropType.FIRE to .1f, PropType.FIRE_PLUS to .2f)
        }
        val choice = random.nextFloat()
        var cumulative = 0f
        for ((type, probability) in table) {
            cumulative += probability
            if (choice < cumulative) return listOf(Prop(enemy.x, enemy.y, type))
        }
        return emptyList()
    }
}
