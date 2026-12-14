package com.nubiatube.app.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.nubiatube.app.R
import com.nubiatube.app.ui.PlayerActivity

object PlayerHolder {
    private var exo: ExoPlayer? = null
    var currentVideoId: String = ""
    var currentTitle: String = ""
    var currentChannel: String = ""
    var backgroundEnabled: Boolean = true

    fun getOrCreate(context: Context): ExoPlayer {
        val existing = exo
        if (existing != null) return existing
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .also { exo = it }
    }

    fun get(): ExoPlayer? = exo

    fun release() {
        exo?.release()
        exo = null
        currentVideoId = ""
        currentTitle = ""
        currentChannel = ""
    }
}

class BackgroundPlaybackService : Service() {

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateNotification()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        PlayerHolder.get()?.addListener(playerListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = PlayerHolder.get()
        when (intent?.action) {
            ACTION_START -> {
                if (player != null) {
                    player.removeListener(playerListener)
                    player.addListener(playerListener)
                    startForeground(NOTIF_ID, buildNotification())
                } else {
                    stopSelf()
                }
            }
            ACTION_TOGGLE_PLAY -> {
                player?.let {
                    if (it.isPlaying) it.pause() else it.play()
                }
                updateNotification()
            }
            ACTION_REWIND -> {
                player?.let { it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L)) }
            }
            ACTION_FORWARD -> {
                player?.let { it.seekTo(it.currentPosition + 10_000L) }
            }
            ACTION_STOP -> {
                PlayerHolder.get()?.pause()
                stopForeground(true)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val isPlaying = PlayerHolder.get()?.isPlaying == true
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val openIntent = Intent(this, PlayerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("videoId", PlayerHolder.currentVideoId)
            putExtra("resumeExisting", true)
        }
        val openPi = PendingIntent.getActivity(this, 10, openIntent, piFlags)

        fun actionPi(action: String, reqCode: Int): PendingIntent {
            val i = Intent(this, BackgroundPlaybackService::class.java).apply { this.action = action }
            return PendingIntent.getService(this, reqCode, i, piFlags)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_home)
            .setContentTitle(PlayerHolder.currentTitle.ifBlank { "NubiaTube" })
            .setContentText(
                buildString {
                    if (PlayerHolder.currentChannel.isNotBlank()) append(PlayerHolder.currentChannel).append(" • ")
                    append(if (isPlaying) "Воспроизведение в фоне" else "На паузе")
                }
            )
            .setContentIntent(openPi)
            .setOngoing(isPlaying)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "-10с", actionPi(ACTION_REWIND, 11))
            .addAction(0, if (isPlaying) "Пауза" else "Играть", actionPi(ACTION_TOGGLE_PLAY, 12))
            .addAction(0, "+10с", actionPi(ACTION_FORWARD, 13))
            .addAction(0, "Стоп", actionPi(ACTION_STOP, 14))
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Фоновое воспроизведение NubiaTube",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        PlayerHolder.get()?.removeListener(playerListener)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.nubiatube.app.BG_START"
        const val ACTION_TOGGLE_PLAY = "com.nubiatube.app.BG_TOGGLE"
        const val ACTION_REWIND = "com.nubiatube.app.BG_REWIND"
        const val ACTION_FORWARD = "com.nubiatube.app.BG_FORWARD"
        const val ACTION_STOP = "com.nubiatube.app.BG_STOP"

        private const val CHANNEL_ID = "nubiatube_bg_playback"
        private const val NOTIF_ID = 7002

        fun start(context: Context) {
            val i = Intent(context, BackgroundPlaybackService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BackgroundPlaybackService::class.java).apply {
                action = ACTION_STOP
            })
        }
    }
}
