package com.example.ui.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R

class SoundManager(context: Context) {
    private val soundPool: SoundPool
    private val sounds = mutableMapOf<String, Int>()

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        
        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(audioAttributes)
            .build()

        sounds["correct_letter"] = soundPool.load(context, R.raw.correct_letter, 1)
        sounds["wrong_letter"] = soundPool.load(context, R.raw.wrong_letter, 1)
        sounds["word_complete"] = soundPool.load(context, R.raw.word_complete, 1)
        sounds["level_complete"] = soundPool.load(context, R.raw.level_complete, 1)
        sounds["star_earned"] = soundPool.load(context, R.raw.star_earned, 1)
        sounds["coin_earned"] = soundPool.load(context, R.raw.coin_earned, 1)
    }

    // Aynı (veya aynı gruptaki) ses tekrar çalınınca öncekini kesip üst üste binmeyi önler.
    private val activeStreams = mutableMapOf<String, Int>()
    private val answerGroup = setOf("word_complete", "wrong_letter")

    fun playSound(soundKey: String) {
        val soundId = sounds[soundKey]
        if (soundId != null && soundId != 0) {
            val toStop = if (soundKey in answerGroup) answerGroup else setOf(soundKey)
            toStop.forEach { key -> activeStreams.remove(key)?.let { soundPool.stop(it) } }
            val streamId = soundPool.play(soundId, 1.0f, 1.0f, 0, 0, 1.0f)
            if (streamId != 0) activeStreams[soundKey] = streamId
        }
    }

    fun release() {
        soundPool.release()
    }
}
