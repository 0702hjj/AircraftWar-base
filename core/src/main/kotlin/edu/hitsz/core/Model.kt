package edu.hitsz.core

import kotlin.math.abs

/** 逻辑画布沿用桌面版 512×768，模型无需知道手机像素密度。 */
object World { const val WIDTH = 512f; const val HEIGHT = 768f; const val STEP_MS = 40L }

enum class Sprite(val width: Float, val height: Float) {
    HERO(100f, 83f), MOB(75f, 50f), ELITE(105f, 68f), ELITE_PRO(100f, 83f),
    ELITE_PLUS(105f, 68f), BOSS(300f, 200f), HERO_BULLET(10f, 25f), ENEMY_BULLET(10f, 18f),
    BLOOD(33f, 30f), BOMB(34f, 34f), FREEZE(35f, 35f), FIRE(35f, 33f), FIRE_PLUS(34f, 34f)
}

enum class Difficulty(val label: String) { EASY("简单"), NORMAL("普通"), HARD("困难") }
enum class GameEvent { HIT, SUPPLY, BOMB, BOSS_ENTER, BOSS_LEAVE, GAME_OVER }

/** sealed 限制直接子类型；尺寸由 Sprite 给出，彻底移除 AWT 图片依赖。 */
sealed class FlyingObject(
    var x: Float, var y: Float, var speedX: Float, var speedY: Float, val sprite: Sprite
) {
    var alive = true
        private set
    open val collisionHeight get() = sprite.height
    fun vanish() { alive = false }
    fun collides(other: FlyingObject): Boolean = alive && other.alive &&
        abs(x - other.x) < (sprite.width + other.sprite.width) / 2 &&
        abs(y - other.y) < (collisionHeight + other.collisionHeight) / 2
    open fun forward(nowMs: Long) {
        x += speedX; y += speedY
        val half = sprite.width / 2
        if (x < half || x > World.WIDTH - half) {
            x = x.coerceIn(half, World.WIDTH - half)
            speedX = -speedX
        }
    }
}

abstract class Aircraft(
    x: Float, y: Float, speedX: Float, speedY: Float, sprite: Sprite, val maxHp: Int,
    val power: Int, val direction: Int, val shootNum: Int
) : FlyingObject(x, y, speedX, speedY, sprite) {
    var hp = maxHp
        private set
    override val collisionHeight get() = sprite.height / 2
    abstract val strategy: ShootStrategy
    fun damage(amount: Int) { hp = (hp - amount).coerceAtLeast(0); if (hp == 0) vanish() }
    fun heal(amount: Int) { if (alive) hp = (hp + amount).coerceAtMost(maxHp) }
    fun shoot() = if (alive) strategy.shoot(this) else emptyList()
}

/** 一局一个英雄实例，双人局两个实例，避免全局单例串局。 */
class HeroAircraft(val player: Int = 0) : Aircraft(
    if (player == 0) World.WIDTH / 2 else World.WIDTH * .75f,
    World.HEIGHT - 83f, 0f, 0f, Sprite.HERO, 100, 30, -1, 1
) {
    override var strategy: ShootStrategy = DirectShoot
        private set
    private var fireUntil = 0L
    fun moveTo(x: Float, y: Float) {
        if (!x.isFinite() || !y.isFinite() || !alive) return
        this.x = x.coerceIn(sprite.width / 2, World.WIDTH - sprite.width / 2)
        this.y = y.coerceIn(sprite.height / 2, World.HEIGHT - sprite.height / 2)
    }
    fun upgrade(strategy: ShootStrategy, nowMs: Long) { this.strategy = strategy; fireUntil = nowMs + 20_000 }
    override fun forward(nowMs: Long) { if (nowMs >= fireUntil) strategy = DirectShoot }
}

interface PropObserver {
    fun onBomb()
    fun onFreeze(nowMs: Long)
}

/** 观察者集合只活在当前 GameEngine 内，清理时无需管理进程级调度器。 */
class PropEventManager {
    private val observers = mutableSetOf<PropObserver>()
    fun register(observer: PropObserver) { observers += observer }
    fun unregister(observer: PropObserver) { observers -= observer }
    fun bomb() = observers.toList().forEach { it.onBomb() }
    fun freeze(nowMs: Long) = observers.toList().forEach { it.onFreeze(nowMs) }
}

class EnemyAircraft(
    x: Float, y: Float, speedX: Float, speedY: Float, sprite: Sprite, hp: Int,
    override val strategy: ShootStrategy, shootNum: Int
) : Aircraft(x, y, speedX, speedY, sprite, hp, 5, 1, shootNum), PropObserver {
    private var freezeUntil = 0L
    private var freezeFactor = 1f
    override fun forward(nowMs: Long) {
        val factor = if (nowMs < freezeUntil) freezeFactor else 1f
        // 不修改基础速度，连续拾取冰冻只刷新期限，边缘反弹也不会丢失。
        val baseX = speedX; val baseY = speedY
        speedX *= factor; speedY *= factor
        super.forward(nowMs)
        val reflected = factor != 0f && speedX * baseX < 0
        speedX = if (reflected) -baseX else baseX; speedY = baseY
        if (y > World.HEIGHT + sprite.height / 2) vanish()
    }
    override fun onBomb() = when (sprite) {
        Sprite.BOSS -> Unit
        Sprite.ELITE_PLUS -> damage(20)
        else -> damage(hp)
    }
    override fun onFreeze(nowMs: Long) {
        if (sprite == Sprite.BOSS) return
        val duration = when (sprite) { Sprite.ELITE -> 4_000; Sprite.ELITE_PRO -> 3_000; else -> 5_000 }
        freezeFactor = if (sprite == Sprite.ELITE_PLUS) .5f else 0f
        freezeUntil = nowMs + duration
    }
}

class Bullet(
    x: Float, y: Float, speedX: Float, speedY: Float, val power: Int, val owner: Int
) : FlyingObject(x, y, speedX, speedY, if (owner >= 0) Sprite.HERO_BULLET else Sprite.ENEMY_BULLET), PropObserver {
    private var freezeUntil = 0L
    override fun forward(nowMs: Long) {
        if (nowMs < freezeUntil) return
        x += speedX; y += speedY
        if (x < 0 || x > World.WIDTH || y < 0 || y > World.HEIGHT) vanish()
    }
    override fun onBomb() { if (owner < 0) vanish() }
    override fun onFreeze(nowMs: Long) { if (owner < 0) freezeUntil = nowMs + 5_000 }
}

enum class PropType(val sprite: Sprite) {
    BLOOD(Sprite.BLOOD), BOMB(Sprite.BOMB), FREEZE(Sprite.FREEZE), FIRE(Sprite.FIRE), FIRE_PLUS(Sprite.FIRE_PLUS)
}

class Prop(x: Float, y: Float, val type: PropType) : FlyingObject(x, y, 0f, 5f, type.sprite) {
    override fun forward(nowMs: Long) { super.forward(nowMs); if (y > World.HEIGHT) vanish() }
    fun activate(hero: HeroAircraft, events: PropEventManager, nowMs: Long) = when (type) {
        PropType.BLOOD -> hero.heal(10)
        PropType.BOMB -> events.bomb()
        PropType.FREEZE -> events.freeze(nowMs)
        PropType.FIRE -> hero.upgrade(ScatterShoot, nowMs)
        PropType.FIRE_PLUS -> hero.upgrade(LoopShoot, nowMs)
    }
}

/** data class 表达值，网络端和 UI 得到拷贝，不持有可变游戏实体。 */
data class ObjectState(val sprite: Sprite, val x: Float, val y: Float, val hp: Int = 0, val player: Int = -1)
data class GameSnapshot(
    val frame: Long, val difficulty: Difficulty, val score: Int, val gameOver: Boolean,
    val paused: Boolean, val objects: List<ObjectState>
)
