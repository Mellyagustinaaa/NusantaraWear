package com.example.nusantarawear_new1.utils

import android.content.Context
import android.media.MediaPlayer
import com.example.nusantarawear_new1.R

object SoundManager {

    private const val PREFS_NAME = "nusantarawear_sound_prefs"
    private const val KEY_SOUND_ENABLED = "key_sound_enabled"

    private var mediaPlayer: MediaPlayer? = null
    private var isSoundEnabled: Boolean = true

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isSoundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    }

    fun isEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isSoundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        return isSoundEnabled
    }

    fun toggleSound(context: Context): Boolean {
        val appContext = context.applicationContext
        val newState = !isEnabled(appContext)
        isSoundEnabled = newState
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, newState)
            .apply()

        if (newState) {
            startOrResume(appContext)
        } else {
            pause()
        }
        return newState
    }

    fun startOrResume(context: Context) {
        val appContext = context.applicationContext
        if (!isEnabled(appContext)) return

        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer.create(appContext, R.raw.nusantara)?.apply {
                    isLooping = true
                    setVolume(0.65f, 0.65f)
                }
            }
            if (mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
            }
        } catch (_: Exception) {
        }
    }

    fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}

