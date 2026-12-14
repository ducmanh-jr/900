package com.englishlearning.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.englishlearning.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class GameSfx {
    COIN,
    RANK_UP,
    CHEST,
    ERROR
}

@Singleton
class GameSoundManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("toeic990_game_audio", Context.MODE_PRIVATE)
    var soundEnabled: Boolean
        get() = prefs.getBoolean("sfx_enabled", true)
        set(value) {
            prefs.edit().putBoolean("sfx_enabled", value).apply()
        }

    private val soundPool: SoundPool
    private val soundIds = mutableMapOf<GameSfx, Int>()

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        runCatching { soundIds[GameSfx.COIN] = soundPool.load(context, R.raw.sfx_coin, 1) }
        runCatching { soundIds[GameSfx.RANK_UP] = soundPool.load(context, R.raw.sfx_rank_up, 1) }
        runCatching { soundIds[GameSfx.CHEST] = soundPool.load(context, R.raw.sfx_chest, 1) }
        runCatching { soundIds[GameSfx.ERROR] = soundPool.load(context, R.raw.sfx_error, 1) }
    }

    fun play(sfx: GameSfx, volume: Float = 0.7f) {
        if (!soundEnabled) return
        val sid = soundIds[sfx] ?: return
        runCatching {
            soundPool.play(sid, volume, volume, 1, 0, 1.0f)
        }
    }
}
