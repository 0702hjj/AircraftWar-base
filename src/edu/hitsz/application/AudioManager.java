package edu.hitsz.application;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 音频管理器：统一管理背景音乐、Boss 音乐、音效
 * 支持循环播放与随时停止
 */
public class AudioManager {

    private static volatile AudioManager instance;
    private Clip bgmClip;
    private Clip bossClip;

    // 音效 Clip 映射，便于重复使用
    private final Map<String, Clip> soundEffectClips;

    // 是否静音（可选）
    private boolean muted = false;

    // 背景音乐音量（0.0~1.0），可调节
    private float bgmVolume = 1.0f;
    private float sfxVolume = 1.0f;

    private AudioManager() {
        soundEffectClips = new HashMap<>();
        // 预加载音效
        loadSoundEffect("bullet_hit", "src/videos/bullet_hit.wav");
        loadSoundEffect("bomb_explosion", "src/videos/bomb_explosion.wav");
        loadSoundEffect("get_supply", "src/videos/get_supply.wav");
        loadSoundEffect("game_over", "src/videos/game_over.wav");
    }

    public static AudioManager getInstance() {
        if (instance == null) {
            synchronized (AudioManager.class) {
                if (instance == null) {
                    instance = new AudioManager();
                }
            }
        }
        return instance;
    }

    /**
     * 加载音频文件并返回 Clip
     */
    private Clip loadClip(String filePath) {
        try {
            AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(new File(filePath));
            Clip clip = AudioSystem.getClip();
            clip.open(audioInputStream);
            return clip;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 预加载音效，存入 map
     */
    private void loadSoundEffect(String key, String filePath) {
        Clip clip = loadClip(filePath);
        if (clip != null) {
            soundEffectClips.put(key, clip);
        }
    }

    // ==================== 背景音乐 ====================

    public void playBGM() {
        stopBGM();  // 先停掉旧的
        bgmClip = loadClip("src/videos/bgm.wav");
        if (bgmClip != null) {
            setVolume(bgmClip, bgmVolume);
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);  // 无限循环
            bgmClip.start();
        }
    }

    public void stopBGM() {
        if (bgmClip != null && bgmClip.isRunning()) {
            bgmClip.stop();
            bgmClip.close();
            bgmClip = null;
        }
    }

    // ==================== Boss 专属音乐 ====================

    public void playBossBGM() {
        stopBossBGM();
        bossClip = loadClip("src/videos/bgm_boss.wav");
        if (bossClip != null) {
            setVolume(bossClip, bgmVolume);
            bossClip.loop(Clip.LOOP_CONTINUOUSLY);
            bossClip.start();
        }
    }

    public void stopBossBGM() {
        if (bossClip != null && bossClip.isRunning()) {
            bossClip.stop();
            bossClip.close();
            bossClip = null;
        }
    }

    // ==================== 音效 ====================

    public void playBulletHit() {
        playSoundEffect("bullet_hit");
    }

    public void playBombExplosion() {
        playSoundEffect("bomb_explosion");
    }

    public void playGetSupply() {
        playSoundEffect("get_supply");
    }

    public void playGameOver() {
        playSoundEffect("game_over");
    }

    /**
     * 播放预加载的音效（支持反复触发，会从头播放）
     */
    private void playSoundEffect(String key) {
        Clip clip = soundEffectClips.get(key);
        if (clip == null || muted) {
            return;
        }
        // 如果已经在播放，先停止，然后回到开头再播放
        if (clip.isRunning()) {
            clip.stop();
        }
        clip.setFramePosition(0);
        setVolume(clip, sfxVolume);
        clip.start();
    }

    /**
     * 设置 Clip 的音量（0.0 ~ 1.0）
     */
    private void setVolume(Clip clip, float volume) {
        if (volume < 0f || volume > 1f) return;
        FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        // 将线性音量转换为分贝值：dB = 20 * log10(volume)
        float dB = (volume == 0.0f) ? -80.0f : (float)(20.0 * Math.log10(volume));
        gainControl.setValue(dB);
    }

    // ==================== 全局控制 ====================

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public void setBgmVolume(float volume) {
        this.bgmVolume = volume;
        if (bgmClip != null) setVolume(bgmClip, volume);
        if (bossClip != null) setVolume(bossClip, volume);
    }

    public void setSfxVolume(float volume) {
        this.sfxVolume = volume;
    }

    /**
     * 游戏重置
     */
    public void reset() {
        stopBGM();
        stopBossBGM();
        for (Clip clip : soundEffectClips.values()){
            if(clip != null && clip.isOpen()){
                clip.stop();
                clip.setFramePosition(0);
            }
        }
    }


    /**
     * 游戏退出或重置时调用，释放所有音频资源
     */
    public void shutdown() {
        stopBGM();
        stopBossBGM();
        for (Clip clip : soundEffectClips.values()) {
            if (clip.isRunning()) clip.stop();
            clip.close();
        }
        soundEffectClips.clear();
    }
}