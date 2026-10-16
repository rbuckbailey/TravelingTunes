package com.travelingtunes.app.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log

class WmaAudioPlayer(
    private val context: Context,
    private val onCompletionListener: () -> Unit,
    private val onErrorListener: (Throwable) -> Unit
) {
    companion object {
        private const val TAG = "WmaAudioPlayer"
    }

    private var mediaPlayer: MediaPlayer? = null
    var isPlaying = false
        private set

    fun play(uri: Uri): Boolean {
        stop()
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    this@WmaAudioPlayer.isPlaying = false
                    onCompletionListener()
                }
                setOnErrorListener { _, what, extra ->
                    this@WmaAudioPlayer.isPlaying = false
                    Log.e(TAG, "WMA MediaPlayer error: what=$what, extra=$extra")
                    onErrorListener(RuntimeException("WMA MediaPlayer error: what=$what, extra=$extra"))
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            isPlaying = true
            Log.i(TAG, "Native WMA MediaPlayer started playing uri: $uri")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start native WMA MediaPlayer for uri: $uri", e)
            onErrorListener(e)
            false
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                }
            }
            isPlaying = false
        } catch (e: Exception) {
            Log.w(TAG, "Error pausing WMA MediaPlayer", e)
        }
    }

    fun resume(): Boolean {
        return try {
            mediaPlayer?.let {
                it.start()
                isPlaying = true
                true
            } ?: false
        } catch (e: Exception) {
            Log.w(TAG, "Error resuming WMA MediaPlayer", e)
            false
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping WMA MediaPlayer", e)
        } finally {
            mediaPlayer = null
            isPlaying = false
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            mediaPlayer?.seekTo(positionMs.toInt())
        } catch (e: Exception) {
            Log.w(TAG, "Error seeking WMA MediaPlayer", e)
        }
    }

    val currentPositionMs: Long
        get() = try {
            mediaPlayer?.currentPosition?.toLong()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
        }

    val durationMs: Long
        get() = try {
            mediaPlayer?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
        }
}
