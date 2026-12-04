package edu.hitsz.aircraftwar

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import edu.hitsz.core.GameEvent

/** 资源归属于一个游戏 View；离开游戏释放，Activity 暂停时停止音乐。 */
class AudioController(private val context: Context, private val enabled: Boolean) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val loaded = mutableSetOf<Int>()
    private val sounds = mapOf(
        GameEvent.HIT to pool.load(context, R.raw.bullet_hit, 1),
        GameEvent.SUPPLY to pool.load(context, R.raw.get_supply, 1),
        GameEvent.BOMB to pool.load(context, R.raw.bomb_explosion, 1),
        GameEvent.GAME_OVER to pool.load(context, R.raw.game_over, 1)
    )
    private var music: MediaPlayer? = null
    private var boss = false
    init { pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded += id } }
    fun resume() {
        if (!enabled) return
        if (music == null) music = MediaPlayer.create(context, if (boss) R.raw.bgm_boss else R.raw.bgm)?.apply { isLooping = true }
        music?.start()
    }
    fun pause() { music?.pause() }
    fun events(events: List<GameEvent>) {
        if (!enabled) return
        events.forEach { event ->
            when (event) {
                GameEvent.BOSS_ENTER, GameEvent.BOSS_LEAVE -> {
                    boss = event == GameEvent.BOSS_ENTER
                    music?.release(); music = null; resume()
                }
                GameEvent.GAME_OVER -> pause()
                else -> Unit
            }
            sounds[event]?.takeIf { it in loaded }?.let { pool.play(it, .7f, .7f, 1, 0, 1f) }
        }
    }
    fun release() { music?.release(); music = null; pool.release() }
}
