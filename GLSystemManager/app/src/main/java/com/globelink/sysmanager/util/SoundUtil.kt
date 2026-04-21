package com.globelink.sysmanager.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.globelink.sysmanager.R
import timber.log.Timber

class SoundUtil(private val context: Context) {

    private var soundPool: SoundPool? = null
    private var soundFocus = 0
    private var soundClick = 0
    private var soundSuccess = 0
    private var soundError = 0
    private var soundAlert = 0
    private var loaded = false

    var enabled = true

    fun init() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
            .also { sp ->
                sp.setOnLoadCompleteListener { _, _, status ->
                    if (status == 0) loaded = true
                }
                // Only load if raw resources exist
                try {
                    soundFocus = sp.load(context, R.raw.focus, 1)
                    soundClick = sp.load(context, R.raw.click, 1)
                    soundSuccess = sp.load(context, R.raw.success, 1)
                    soundError = sp.load(context, R.raw.error, 1)
                    soundAlert = sp.load(context, R.raw.alert, 1)
                } catch (e: Exception) {
                    Timber.d("Sound files not found, sounds disabled")
                    loaded = false
                }
            }
    }

    fun playFocus() = play(soundFocus, 0.3f)
    fun playClick() = play(soundClick, 0.5f)
    fun playSuccess() = play(soundSuccess, 0.7f)
    fun playError() = play(soundError, 0.6f)
    fun playAlert() = play(soundAlert, 1.0f)

    private fun play(soundId: Int, volume: Float) {
        if (!enabled || !loaded || soundId == 0) return
        soundPool?.play(soundId, volume, volume, 1, 0, 1.0f)
    }

    fun release() {
        soundPool?.release()
        soundPool = null
    }
}
