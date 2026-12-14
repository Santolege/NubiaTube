package com.nubiatube.app.stream

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.nubiatube.app.R
import com.nubiatube.app.ui.StreamStudioActivity
import com.pedro.common.ConnectChecker
import com.pedro.encoder.TimestampMode
import com.pedro.library.rtmp.RtmpDisplay

class ScreenStreamService : Service(), ConnectChecker {

    private var rtmpDisplay: RtmpDisplay? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                @Suppress("DEPRECATION")
                val data = intent.getParcelableExtra<Intent>(EXTRA_DATA)
                val fullUrl = intent.getStringExtra(EXTRA_URL) ?: ""
                val width = intent.getIntExtra(EXTRA_WIDTH, 1280)
                val height = intent.getIntExtra(EXTRA_HEIGHT, 720)
                val fps = intent.getIntExtra(EXTRA_FPS, 30)
                val vBitrate = intent.getIntExtra(EXTRA_V_BITRATE, 2500 * 1024)
                val aBitrate = intent.getIntExtra(EXTRA_A_BITRATE, 128 * 1024)

                startForeground(NOTIF_ID, buildNotification("Идёт трансляция экрана…"))

                if (data != null && fullUrl.isNotBlank()) {
                    startScreenStream(resultCode, data, fullUrl, width, height, fps, vBitrate, aBitrate)
                }
            }
            ACTION_STOP -> {
                stopScreenStream()
                stopForeground(true)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startScreenStream(
        resultCode: Int,
        data: Intent,
        fullUrl: String,
        width: Int,
        height: Int,
        fps: Int,
        vBitrate: Int,
        aBitrate: Int
    ) {
        try {
            val display = RtmpDisplay(this, true, this)
            display.setTimestampMode(TimestampMode.BUFFER, TimestampMode.BUFFER)
            display.setIntentResult(resultCode, data)
            val dpi = resources.displayMetrics.densityDpi
            val prepared = display.prepareAudio(MediaRecorder.AudioSource.VOICE_RECOGNITION, aBitrate, 44100, true, false, false) &&
                display.prepareVideo(width, height, fps, vBitrate, 0, dpi)
            if (prepared) {
                rtmpDisplay = display
                isStreamingScreen = true
                display.startStream(fullUrl)
            } else {
                isStreamingScreen = false
                stopSelf()
            }
        } catch (_: Exception) {
            isStreamingScreen = false
            stopSelf()
        }
    }

    private fun stopScreenStream() {
        runCatching {
            if (rtmpDisplay?.isStreaming == true) {
                rtmpDisplay?.stopStream()
            }
        }
        rtmpDisplay = null
        isStreamingScreen = false
    }

    override fun onDestroy() {
        stopScreenStream()
        super.onDestroy()
    }

    override fun onConnectionStarted(url: String) {}
    override fun onConnectionSuccess() {
        updateNotification("● В ЭФИРЕ (трансляция экрана)")
    }

    override fun onConnectionFailed(reason: String) {
        updateNotification("Ошибка подключения: $reason")
        stopScreenStream()
        stopSelf()
    }

    override fun onNewBitrate(bitrate: Long) {}
    override fun onDisconnect() {
        isStreamingScreen = false
    }

    override fun onAuthError() {}
    override fun onAuthSuccess() {}

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Стрим экрана NubiaTube",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, StreamStudioActivity::class.java)
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val openPi = PendingIntent.getActivity(this, 0, openIntent, piFlags)

        val stopIntent = Intent(this, ScreenStreamService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(this, 1, stopIntent, piFlags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NubiaTube Live")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_live)
            .setContentIntent(openPi)
            .addAction(0, "Остановить эфир", stopPi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    companion object {
        @Volatile
        var isStreamingScreen: Boolean = false

        const val ACTION_START = "com.nubiatube.app.SCREEN_STREAM_START"
        const val ACTION_STOP = "com.nubiatube.app.SCREEN_STREAM_STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"
        const val EXTRA_URL = "url"
        const val EXTRA_WIDTH = "width"
        const val EXTRA_HEIGHT = "height"
        const val EXTRA_FPS = "fps"
        const val EXTRA_V_BITRATE = "v_bitrate"
        const val EXTRA_A_BITRATE = "a_bitrate"

        private const val CHANNEL_ID = "nubiatube_screen_stream"
        private const val NOTIF_ID = 7001
    }
}
