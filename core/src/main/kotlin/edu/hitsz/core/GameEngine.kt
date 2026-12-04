package edu.hitsz.core

import kotlin.random.Random

/** 主线程持有并调用；固定步进内不读系统时间，测试和暂停都可预测。 */
class GameEngine(val difficulty: Difficulty, players: Int = 1, private val random: Random = Random.Default) {
    init { require(players in 1..2) }
    val heroes = List(players) { HeroAircraft(it) }
    private val enemies = mutableListOf<EnemyAircraft>()
    private val bullets = mutableListOf<Bullet>()
    private val props = mutableListOf<Prop>()
    private val propEvents = PropEventManager()
    private val events = mutableListOf<GameEvent>()
    var frame = 0L
        private set
    var score = 0
        private set
    var gameOver = false
        private set
    var paused = false
    private var bossThreshold = 500
    private var bossesKilled = 0
    private var spawnCounter = 0
    private var heroCounter = 0
    private var enemyCounter = 0
    private var bossAlive = false
    val elapsedMs get() = frame * World.STEP_MS

    fun moveHero(player: Int, x: Float, y: Float) { heroes.getOrNull(player)?.moveTo(x, y) }

    fun step() {
        if (paused || gameOver) return
        frame++
        val stages = when (difficulty) { Difficulty.EASY -> 0; Difficulty.NORMAL -> (frame / 500).toInt(); Difficulty.HARD -> (frame / 400).toInt() }
        val speed = when (difficulty) { Difficulty.EASY -> 1f; Difficulty.NORMAL -> (1 + stages * .1f).coerceAtMost(2f); Difficulty.HARD -> (1 + stages * .15f).coerceAtMost(2.5f) }
        val hp = when (difficulty) { Difficulty.EASY -> 1f; Difficulty.NORMAL -> (1 + stages * .15f).coerceAtMost(2.5f); Difficulty.HARD -> (1 + stages * .2f).coerceAtMost(3f) }
        val spawnCycle = when (difficulty) { Difficulty.EASY -> 25; Difficulty.NORMAL -> (20 - stages * 2).coerceAtLeast(10); Difficulty.HARD -> (18 - stages * 2).coerceAtLeast(8) }
        val shootCycle = when (difficulty) { Difficulty.EASY -> 18; Difficulty.NORMAL -> 20; Difficulty.HARD -> (18 - stages).coerceAtLeast(10) }
        if (++spawnCounter >= spawnCycle) {
            spawnCounter = 0
            if (!bossAlive && difficulty != Difficulty.EASY && score >= bossThreshold) {
                addEnemy(ConfiguredEnemyFactory(Sprite.BOSS, if (difficulty == Difficulty.HARD) bossesKilled * 100 else 0).create(random, speed, hp))
                bossAlive = true; events += GameEvent.BOSS_ENTER
            } else if (!bossAlive && enemies.size < if (difficulty == Difficulty.HARD) (5 + frame / 1200).coerceAtMost(10).toInt() else 5) {
                val choice = random.nextFloat()
                val type = when { choice < .5 -> Sprite.MOB; choice < .75 -> Sprite.ELITE; choice < .875 -> Sprite.ELITE_PRO; else -> Sprite.ELITE_PLUS }
                addEnemy(ConfiguredEnemyFactory(type).create(random, speed, hp))
            }
        }
        heroes.forEach { it.forward(elapsedMs) }
        if (++heroCounter >= shootCycle) { heroCounter = 0; heroes.forEach { bullets += it.shoot() } }
        if (++enemyCounter >= if (difficulty == Difficulty.EASY) 22 else shootCycle) {
            enemyCounter = 0
            enemies.forEach { enemy -> enemy.shoot().forEach { bullet -> bullets += bullet; propEvents.register(bullet) } }
        }
        bullets.forEach { it.forward(elapsedMs) }; enemies.forEach { it.forward(elapsedMs) }; props.forEach { it.forward(elapsedMs) }
        checkCollisions()
        cleanUp()
        if (heroes.any { !it.alive }) { gameOver = true; events += GameEvent.GAME_OVER }
    }

    private fun addEnemy(enemy: EnemyAircraft) { enemies += enemy; propEvents.register(enemy) }
    private fun destroyed(enemy: EnemyAircraft) {
        // hp==0 表示被击毁；越界和撞机不走奖励流程。每个实体只结算一次。
        score += if (enemy.sprite == Sprite.MOB) 10 else 20
        props += PropDropManager.drop(enemy, random)
        if (enemy.sprite == Sprite.BOSS) {
            bossAlive = false; bossesKilled++; bossThreshold += 500; events += GameEvent.BOSS_LEAVE
        }
    }
    private fun checkCollisions() {
        for (bullet in bullets) {
            if (!bullet.alive) continue
            if (bullet.owner < 0) {
                heroes.firstOrNull { it.collides(bullet) }?.let { it.damage(bullet.power); bullet.vanish() }
            } else {
                enemies.firstOrNull { it.collides(bullet) }?.let { enemy ->
                    enemy.damage(bullet.power); bullet.vanish(); events += GameEvent.HIT
                    if (!enemy.alive) destroyed(enemy)
                }
            }
        }
        // 飞机相撞独立于子弹数量，修复原 Game.java 中嵌套循环造成的漏判。
        for (enemy in enemies) {
            heroes.firstOrNull { it.collides(enemy) }?.let { hero -> hero.damage(hero.hp); enemy.vanish() }
        }
        for (prop in props.toList()) {
            heroes.firstOrNull { it.collides(prop) }?.let { hero ->
                val before = enemies.filter { it.alive }
                prop.activate(hero, propEvents, elapsedMs); prop.vanish()
                events += if (prop.type == PropType.BOMB) GameEvent.BOMB else GameEvent.SUPPLY
                before.filter { !it.alive }.forEach { destroyed(it) }
            }
        }
    }
    private fun cleanUp() {
        enemies.filter { !it.alive }.forEach { propEvents.unregister(it) }
        bullets.filter { !it.alive }.forEach { propEvents.unregister(it) }
        enemies.removeAll { !it.alive }; bullets.removeAll { !it.alive }; props.removeAll { !it.alive }
    }
    fun drainEvents(): List<GameEvent> = events.toList().also { events.clear() }
    fun snapshot() = GameSnapshot(frame, difficulty, score, gameOver, paused,
        buildList {
            heroes.forEach { add(ObjectState(it.sprite, it.x, it.y, it.hp, it.player)) }
            enemies.forEach { add(ObjectState(it.sprite, it.x, it.y, it.hp)) }
            bullets.forEach { add(ObjectState(it.sprite, it.x, it.y, player = it.owner)) }
            props.forEach { add(ObjectState(it.sprite, it.x, it.y)) }
        })
}
