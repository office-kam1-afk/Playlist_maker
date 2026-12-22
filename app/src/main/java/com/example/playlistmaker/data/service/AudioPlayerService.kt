package com.example.playlistmaker.data.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.playlistmaker.R
import com.example.playlistmaker.domain.entity.PlayerState
import com.example.playlistmaker.domain.interactor.IAudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioPlayerService : Service(), IAudioPlayer {

    companion object {
        const val CHANNEL_ID = "playlist_maker_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_TRACK_ID = "extra_track_id"
        const val EXTRA_TRACK_NAME = "extra_track_name"
        const val EXTRA_ARTIST_NAME = "extra_artist_name"
        const val EXTRA_PREVIEW_URL = "extra_preview_url"
    }


    inner class AudioPlayerBinder : Binder() {

        fun getService(): IAudioPlayer = this@AudioPlayerService
    }

    private val binder = AudioPlayerBinder()

    private val _state = MutableStateFlow<PlayerState>(PlayerState.Idle)
    override fun getState(): StateFlow<PlayerState> = _state.asStateFlow()

    private var trackId: Long = 0L
    private var trackName: String? = null
    private var artistName: String? = null
    private var previewUrl: String? = null


    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared = false
    private var savedPosition = 0L


    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var progressJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder {

        intent?.let {
            trackId = it.getLongExtra(EXTRA_TRACK_ID, 0L)
            trackName = it.getStringExtra(EXTRA_TRACK_NAME)
            artistName = it.getStringExtra(EXTRA_ARTIST_NAME)
            previewUrl = it.getStringExtra(EXTRA_PREVIEW_URL)
        }
        return binder
    }

    override fun onUnbind(intent: Intent?): Boolean {

        stop()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        stop()
        serviceScope.coroutineContext[Job]?.cancel()
    }


    override fun play() {
        val url = previewUrl
        if (url.isNullOrEmpty()) {
            _state.value = PlayerState.Idle
            return
        }

        if (mediaPlayer == null) {

            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(url)
                    setOnPreparedListener { mp ->
                        isPrepared = true
                        if (savedPosition > 0) mp.seekTo(savedPosition.toInt())
                        mp.start()
                        _state.value = PlayerState.Playing
                        startProgressUpdates()
                    }
                    setOnCompletionListener {
                        _state.value = PlayerState.Completed
                        stopProgressUpdates()

                        hideNotification()
                    }
                    setOnErrorListener { _, _, _ ->
                        _state.value = PlayerState.Idle
                        stopProgressUpdates()
                        true
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                _state.value = PlayerState.Idle
            }
        } else {

            if (!isPrepared) return
            mediaPlayer?.let { mp ->
                if (savedPosition > 0) mp.seekTo(savedPosition.toInt())
                mp.start()
            }
            _state.value = PlayerState.Playing
            startProgressUpdates()
        }
    }

    override fun pause() {
        mediaPlayer?.let { mp ->
            if (!isPrepared) return
            if (mp.isPlaying) {
                savedPosition = mp.currentPosition.toLong()
                mp.pause()
            }
        }
        _state.value = PlayerState.Paused
        stopProgressUpdates()

        hideNotification()
    }

    override fun stop() {
        stopProgressUpdates()
        isPrepared = false
        savedPosition = 0L
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        _state.value = PlayerState.Idle
        hideNotification()
    }

    override fun getCurrentPosition(): Long {
        return mediaPlayer?.currentPosition?.toLong() ?: savedPosition
    }


    override fun showNotification() {
        if (_state.value != PlayerState.Playing) return

        val title = "Playlist Maker"
        val text = "${artistName.orEmpty()} - ${trackName.orEmpty()}"

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_playlist)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(false)
            .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
        )
    }

    override fun hideNotification() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive && _state.value == PlayerState.Playing) {
                delay(300L)

            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
    }


    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Воспроизведение аудио",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Уведомление о текущем треке"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}