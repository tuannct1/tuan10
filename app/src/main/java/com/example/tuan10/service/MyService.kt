package com.example.tuan10.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.tuan10.R
import com.example.tuan10.model.getAlbumArtFromUri
import com.example.tuan10.repository.MusicRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

class MyService : Service() {
    private lateinit var player: MediaPlayer
    private lateinit var mediaSession: MediaSession
    private lateinit var thumbnail: Bitmap

    inner class LocalBinder : Binder() {
        fun getService(): MyService = this@MyService
    }

    private val localBinder = LocalBinder()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()
        player = MediaPlayer()
        player.setOnPreparedListener {
            it.start()
            updateMetadata()
            updateNotification()
            updatePlaybackState(PlaybackState.STATE_PLAYING)
        }
        mediaSession = MediaSession(this, "MediaService")
        updateCallBack()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.data?.let { uri ->   // nạp bài: mỗi lần chọn bài
             getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
        }

        startMusicForeground()
        when (intent?.action) {
            //Lấy uri rồi chạy bài hát
            "LOAD" -> intent.data?.let { uri ->
                loadAndPlay(uri)
            }

            "PAUSE" -> {
                pause()
            }

            "PLAY" -> {
                playOrResume()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder = localBinder

    @RequiresApi(Build.VERSION_CODES.O)
    @SuppressLint("ForegroundServiceType")
    private fun startMusicForeground() {
        // Tạo channel cấu hình thông báo
            val channel =
                NotificationChannel("music", "MusicApp", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)

        // Tạo thông báo

        // Khởi động Foreground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, buildNotification())
        }
    }

    override fun onDestroy() {
        player.release()
        mediaSession.release()
        super.onDestroy()
    }
    fun playOrResume() {
        if (!player.isPlaying) {
            player.start()
            updatePlaybackState(PlaybackState.STATE_PLAYING)
        }
    }
    fun seekTo(number : Int){
            player.seekTo(number)
        if(player.isPlaying){
            updatePlaybackState(PlaybackState.STATE_PLAYING)
        }
        else{
            updatePlaybackState(PlaybackState.STATE_PAUSED)
        }

    }
    fun pause() {
        if (player.isPlaying) {
            player.pause()
            updatePlaybackState(PlaybackState.STATE_PAUSED)
        }
    }
    fun updateMetadata() {
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, "TITLE từ metadata")
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, "Tên bài hát")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "Tên ca sĩ")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, player.duration.toLong())
            .build()
        mediaSession.setMetadata(metadata)
    }
    fun updatePlaybackState(state : Int){
        val speed = if (state == PlaybackState.STATE_PLAYING) 1f else 0f
        val playbackState = PlaybackState.Builder()
            .setState(state, player.currentPosition.toLong(), speed)
            .setActions(
                PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SEEK_TO or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_SKIP_TO_NEXT
            )
            .build()
        mediaSession.setPlaybackState(playbackState)
    }
    fun updateCallBack(){
        mediaSession.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = playOrResume()
            override fun onPause() = pause()
            override fun onSeekTo(pos: Long) = seekTo(pos.toInt())
            override fun onSkipToNext() = playNextSong()
            override fun onSkipToPrevious() = playPreviousSong()
        })
    }
    suspend fun demSo(): Flow<Int> = flow {
        while (player.currentPosition <= player.duration){
            emit(player.currentPosition)
            delay(1000L.milliseconds)
        }
    }
    fun getPlayStatus(): Boolean = player.isPlaying
    fun loadAndPlay(uri: Uri){
        player.reset()
        player.setDataSource(this,uri)
        player.prepareAsync()
    }
    fun playNextSong(){
        MusicRepository.getNextSong()?.uri?.let {
            Log.d("TAG", "abc")
            loadAndPlay(it)
           MusicRepository.getCurrentSong()?.uri?.let { uri->
               getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
            }
        }
    }
    fun playPreviousSong(){
        MusicRepository.getPreviousSong()?.uri?.let {
            Log.d("TAG", "abc")
            loadAndPlay(it)
            MusicRepository.getCurrentSong()?.uri?.let { uri->
                getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
            }
        }
    }
    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(1, buildNotification())
    }
    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildNotification(): Notification {
        val song = MusicRepository.getCurrentSong()
        return Notification.Builder(this, "music")
            .setSmallIcon(R.drawable.ic_launcher_background)
            .setContentTitle(song?.title ?: "Bài hát")
            .setContentText(song?.artist ?: "Ca sĩ")
            .setLargeIcon(thumbnail)
            .setOngoing(true)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()
    }
}
