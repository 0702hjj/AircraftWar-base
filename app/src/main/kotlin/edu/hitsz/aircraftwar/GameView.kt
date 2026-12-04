package edu.hitsz.aircraftwar

import android.content.Context
import android.annotation.SuppressLint
import android.graphics.*
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import edu.hitsz.core.*
import edu.hitsz.network.LanSession
import edu.hitsz.network.PlayerInput
import kotlin.math.min

/** 主线程更新和绘图共享同一个所有者，网络回调由 Activity 切回主线程。 */
@SuppressLint("ViewConstructor") // 由 Activity 注入游戏实例构造，不从 XML 创建。
class GameView(
    context: Context, private val engine: GameEngine?, initialDifficulty: Difficulty,
    private val session: LanSession?, private val localPlayer: Int, sound: Boolean,
    private val onGameOver: (GameSnapshot) -> Unit
) : View(context), Choreographer.FrameCallback {
    private val audio = AudioController(context, sound)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rect = RectF()
    private val teammateFilter = LightingColorFilter(Color.CYAN, 0)
    private val bitmaps = mapOf(
        Sprite.HERO to R.drawable.hero, Sprite.MOB to R.drawable.mob, Sprite.ELITE to R.drawable.elite,
        Sprite.ELITE_PRO to R.drawable.elite_pro, Sprite.ELITE_PLUS to R.drawable.elite_plus, Sprite.BOSS to R.drawable.boss,
        Sprite.HERO_BULLET to R.drawable.bullet_hero, Sprite.ENEMY_BULLET to R.drawable.bullet_enemy,
        Sprite.BLOOD to R.drawable.prop_blood, Sprite.BOMB to R.drawable.prop_bomb, Sprite.FREEZE to R.drawable.prop_freeze,
        Sprite.FIRE to R.drawable.prop_bullet, Sprite.FIRE_PLUS to R.drawable.prop_bullet_plus
    ).mapValues { BitmapFactory.decodeResource(resources, it.value) }
    private val backgrounds = mapOf(
        Difficulty.EASY to R.drawable.background_easy,
        Difficulty.NORMAL to R.drawable.background_normal,
        Difficulty.HARD to R.drawable.background_hard
    ).mapValues { BitmapFactory.decodeResource(resources, it.value) }
    private var snapshot = engine?.snapshot() ?: GameSnapshot(0, initialDifficulty, 0, false, false, emptyList())
    private var lifeLabel = lifeText(snapshot)
    private var active = false
    private var disposed = false
    private var resultShown = false
    private var lastNanos = 0L
    private var accumulator = 0L
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var pointer = -1
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var desiredX = 0f
    private var desiredY = 0f
    private var sequence = 0L
    private var lastNetworkNanos = 0L
    val paused get() = snapshot.paused
    init { isFocusable = true; contentDescription = "飞机大战，拖动手指移动自己的飞机，自动射击" }
    fun resume() {
        if (active || disposed) return
        active = true; lastNanos = 0; lastNetworkNanos = 0
        if (!snapshot.paused && !snapshot.gameOver) audio.resume()
        Choreographer.getInstance().postFrameCallback(this)
    }
    fun pause() {
        active = false; pointer = -1; accumulator = 0; audio.pause()
        Choreographer.getInstance().removeFrameCallback(this)
    }
    fun togglePause(): Boolean {
        val localEngine = engine ?: return false
        localEngine.paused = !localEngine.paused
        displayState(localEngine.snapshot())
        if (snapshot.paused) audio.pause() else audio.resume()
        session?.sendSnapshot(snapshot)
        invalidate(); return true
    }
    fun receiveInput(input: PlayerInput) { engine?.moveHero(1, input.x, input.y) }
    fun receiveSnapshot(state: GameSnapshot) {
        val wasPaused = snapshot.paused
        displayState(state)
        if (state.paused || state.gameOver) audio.pause() else if (wasPaused && active) audio.resume()
        invalidate(); checkResult()
    }
    override fun doFrame(frameTimeNanos: Long) {
        if (!active || disposed) return
        if (lastNanos != 0L) accumulator += min((frameTimeNanos - lastNanos) / 1_000_000, 200L)
        lastNanos = frameTimeNanos
        if (engine != null) {
            while (accumulator >= World.STEP_MS) { engine.step(); accumulator -= World.STEP_MS }
            if (snapshot.frame != engine.frame) { displayState(engine.snapshot()); audio.events(engine.drainEvents()) }
            if (session != null && frameTimeNanos - lastNetworkNanos >= 100_000_000) {
                session.sendSnapshot(snapshot); lastNetworkNanos = frameTimeNanos
            }
        } else accumulator = 0
        invalidate(); checkResult()
        Choreographer.getInstance().postFrameCallback(this)
    }
    private fun checkResult() {
        if (snapshot.gameOver && !resultShown) {
            resultShown = true
            session?.takeIf { it.isHost }?.sendSnapshot(snapshot)
            onGameOver(snapshot)
        }
    }
    private fun displayState(state: GameSnapshot) { snapshot = state; lifeLabel = lifeText(state) }
    private fun lifeText(state: GameSnapshot) = state.objects.filter { it.sprite == Sprite.HERO }
        .joinToString("    ") { "${if (it.player == localPlayer) "你" else "队友"} HP ${it.hp}" }
    private fun drawObject(canvas: Canvas, state: ObjectState) {
        val sprite = state.sprite
        rect.set(state.x - sprite.width / 2, state.y - sprite.height / 2,
            state.x + sprite.width / 2, state.y + sprite.height / 2)
        paint.colorFilter = if (sprite == Sprite.HERO && state.player != localPlayer) teammateFilter else null
        bitmaps[sprite]?.let { canvas.drawBitmap(it, null, rect, paint) }
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scale = min(w / World.WIDTH, h / World.HEIGHT).coerceAtLeast(.01f)
        offsetX = (w - World.WIDTH * scale) / 2; offsetY = (h - World.HEIGHT * scale) / 2
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(12, 19, 32))
        canvas.save(); canvas.translate(offsetX, offsetY); canvas.scale(scale, scale)
        canvas.clipRect(0f, 0f, World.WIDTH, World.HEIGHT)
        val scroll = (snapshot.frame % World.HEIGHT.toLong()).toFloat()
        paint.color = Color.WHITE; paint.colorFilter = null
        backgrounds[snapshot.difficulty]?.let { background ->
            rect.set(0f, scroll - World.HEIGHT, World.WIDTH, scroll)
            canvas.drawBitmap(background, null, rect, paint)
            rect.set(0f, scroll, World.WIDTH, scroll + World.HEIGHT)
            canvas.drawBitmap(background, null, rect, paint)
        }
        snapshot.objects.forEach { if (it.sprite != Sprite.HERO) drawObject(canvas, it) }
        snapshot.objects.forEach { if (it.sprite == Sprite.HERO) drawObject(canvas, it) }
        paint.colorFilter = null; paint.color = Color.argb(180, 0, 0, 0)
        canvas.drawRect(0f, 0f, World.WIDTH, 86f, paint)
        paint.color = Color.WHITE; paint.textSize = 20f
        canvas.drawText("${snapshot.difficulty.label}    得分 ${snapshot.score}", 12f, 28f, paint)
        canvas.drawText(lifeLabel, 12f, 55f, paint)
        paint.textSize = 15f
        canvas.drawText("拖动移动 · 自动射击 · 拾取道具增强火力", 12f, 77f, paint)
        if (snapshot.paused) {
            paint.color = Color.argb(170, 0, 0, 0); canvas.drawRect(0f, 0f, World.WIDTH, World.HEIGHT, paint)
            paint.color = Color.WHITE; paint.textSize = 30f; canvas.drawText("已暂停", 200f, 384f, paint)
        }
        canvas.restore()
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (snapshot.paused || snapshot.gameOver) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hero = snapshot.objects.firstOrNull { it.sprite == Sprite.HERO && it.player == localPlayer } ?: return true
                pointer = event.getPointerId(0)
                lastTouchX = event.x; lastTouchY = event.y
                desiredX = hero.x; desiredY = hero.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointer)
                if (index < 0) return true
                val x = event.getX(index); val y = event.getY(index)
                desiredX = (desiredX + (x - lastTouchX) / scale).coerceIn(50f, World.WIDTH - 50f)
                desiredY = (desiredY + (y - lastTouchY) / scale).coerceIn(41.5f, World.HEIGHT - 41.5f)
                lastTouchX = x; lastTouchY = y
                if (engine != null) engine.moveHero(localPlayer, desiredX, desiredY)
                else session?.sendInput(PlayerInput(sequence++, desiredX, desiredY))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { pointer = -1; performClick() }
            MotionEvent.ACTION_POINTER_UP -> if (event.getPointerId(event.actionIndex) == pointer) pointer = -1
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
    fun dispose() { if (!disposed) { pause(); disposed = true; audio.release() } }
}
