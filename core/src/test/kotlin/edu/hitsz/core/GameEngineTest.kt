package edu.hitsz.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {
    @Test fun `暂停不消耗游戏时间且重开没有共享状态`() {
        val game = GameEngine(Difficulty.EASY)
        game.heroes[0].upgrade(ScatterShoot, 0)
        game.paused = true
        repeat(1000) { game.step() }
        assertEquals(0L, game.elapsedMs)
        assertSame(ScatterShoot, game.heroes[0].strategy)
        val next = GameEngine(Difficulty.EASY)
        assertSame(DirectShoot, next.heroes[0].strategy)
        assertNotSame(game.heroes[0], next.heroes[0])
    }
    @Test fun `连续冰冻恢复基础速度且不提前解冻`() {
        val enemy = ConfiguredEnemyFactory(Sprite.ELITE).create(Random(1), 1f, 1f)
        val original = enemy.y
        enemy.onFreeze(0); enemy.forward(3000)
        enemy.onFreeze(3000); enemy.forward(4000)
        assertEquals(original, enemy.y)
        enemy.forward(7000)
        assertEquals(original + 10, enemy.y)
        assertEquals(10f, enemy.speedY)
    }
    @Test fun `限时火力按游戏时间恢复并可刷新期限`() {
        val hero = HeroAircraft()
        hero.upgrade(ScatterShoot, 0); assertEquals(5, hero.shoot().size)
        hero.upgrade(LoopShoot, 19_000); hero.forward(20_000)
        assertEquals(12, hero.shoot().size)
        hero.forward(39_000); assertEquals(1, hero.shoot().size)
    }
    @Test fun `未发射子弹仍检查飞机碰撞且结束事件只发一次`() {
        val game = GameEngine(Difficulty.EASY, random = Random(2))
        game.heroes[0].upgrade(ShootStrategy { emptyList() }, 0)
        repeat(25) { game.step() }
        val enemy = game.snapshot().objects.first { it.sprite != Sprite.HERO }
        game.moveHero(0, enemy.x, enemy.y + 10)
        game.step()
        assertTrue(game.gameOver)
        assertEquals(1, game.drainEvents().count { it == GameEvent.GAME_OVER })
        repeat(5) { game.step() }
        assertTrue(game.drainEvents().isEmpty())
    }
    @Test fun `工厂血量倍率独立于速度倍率且 Boss 免疫炸弹`() {
        val enemy = ConfiguredEnemyFactory(Sprite.ELITE).create(Random(0), 2f, 3f)
        assertEquals(90, enemy.hp); assertEquals(20f, enemy.speedY)
        val boss = ConfiguredEnemyFactory(Sprite.BOSS, 100).create(Random(0), 2f, 3f)
        boss.onBomb(); boss.onFreeze(0)
        assertEquals(400, boss.hp); assertTrue(boss.alive)
        assertEquals(20, boss.shoot().size)
    }
    @Test fun `移动限幅并拒绝非有限坐标回血不超上限`() {
        val hero = HeroAircraft()
        hero.moveTo(-100f, 1000f)
        assertEquals(50f, hero.x); assertEquals(World.HEIGHT - 41.5f, hero.y)
        hero.moveTo(Float.NaN, 100f); assertEquals(50f, hero.x)
        hero.damage(3); hero.heal(10); assertEquals(100, hero.hp)
    }
    @Test fun `相同随机种子和输入产生相同快照`() {
        val first = GameEngine(Difficulty.HARD, 2, Random(42))
        val second = GameEngine(Difficulty.HARD, 2, Random(42))
        repeat(1500) {
            first.step(); second.step()
            assertEquals(first.snapshot(), second.snapshot())
        }
    }
}
