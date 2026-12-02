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
import android.os.Bundle
import android.os.IBinder
import android.util.Log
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
    private var latestStartId = 0

    inner class LocalBinder : Binder() {

        fun getService(): MyService = this@MyService
    }

    private val localBinder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        Log.d("TAG", "Service -> onCreate()")

        player = MediaPlayer()

        player.setOnPreparedListener {
            it.start()
            updateMetadata()
            updateNotification()
            updatePlaybackState(PlaybackState.STATE_PLAYING)
        }

        //Set sự kiệ khi player phát hiết nhạc
        player.setOnCompletionListener {
            stopSelf(latestStartId)
        }

        mediaSession = MediaSession(this, "MediaService")
        updateCallBack()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        Log.d("TAG", "Service -> onStartCommand()")
        latestStartId = startId
            //Lấy uri rồi chạy bài hát
        intent?.data?.let { uri ->
            getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
            loadAndPlay(uri)

        }

        startMusicForeground()
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        Log.d("TAG", "Service -> onBind()")
        return localBinder
    }

    @SuppressLint("ForegroundServiceType")
    private fun startMusicForeground() {
        // Tạo channel cấu hình thông báo
        val channel =
            NotificationChannel("music", "MusicApp", NotificationManager.IMPORTANCE_LOW)
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        // Khởi động Foreground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, buildNotification())
        }

    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d("TAG", "Service -> onUnbind()")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Log.d("TAG", "Service -> onDestroy()")
        player.release()
        mediaSession.release()
        super.onDestroy()
    }
    fun playOrResume() {
        if (!player.isPlaying) {
            player.start()
            updatePlaybackState(PlaybackState.STATE_PLAYING)
            notifyStateChanged()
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
            notifyStateChanged()
        }
    }
    fun updateMetadata() {
        val song = MusicRepository.getCurrentSong()

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, song?.title ?: "Bài hát")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, song?.artist ?: "Ca sĩ")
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
            .addCustomAction(PlaybackState.CustomAction.Builder("ACTION_CLOSE", "Đóng",
                R.drawable.ic_repeat
            ).build())
            .addCustomAction(PlaybackState.CustomAction.Builder("ACTION_CLOSE", "Đóng",
                R.drawable.cancel_svgrepo_com__1_
            ).build())
            .build()
        mediaSession.setPlaybackState(playbackState)
    }

    //Set callback cho các nút bấm ở thông báo
    fun updateCallBack(){
        mediaSession.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = playOrResume()
            override fun onPause() = pause()
            override fun onSeekTo(pos: Long) = seekTo(pos.toInt())
            override fun onSkipToNext() = playNextSong()
            override fun onSkipToPrevious() = playPreviousSong()
            override fun onCustomAction(action: String, extras: Bundle?) {
                pause()
                stopSelf(latestStartId)
            }
        })
    }

    //Sử dụng flow để đồng bôj thời gian chạy với màn hình play
    suspend fun demSo(): Flow<Int> = flow {
        while (player.currentPosition <= player.duration){
            emit(player.currentPosition)
            delay(1000L.milliseconds)
        }
    }

    //Lấy status của player
    fun getPlayStatus(): Boolean = player.isPlaying

    //set nguồn và prepare nhạc
    fun loadAndPlay(uri: Uri){
        player.reset()
        player.setDataSource(this,uri)
        player.prepareAsync()
    }
    fun playNextSong(){
        MusicRepository.getNextSong()?.uri?.let { uri ->
            Log.d("TAG", "abc")
            loadAndPlay(uri)
           MusicRepository.getCurrentSong()?.uri?.let { uri->
               getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
            }
        }
        notifyStateChanged()
    }
    fun playPreviousSong(){
        MusicRepository.getPreviousSong()?.uri?.let {
            Log.d("TAG", "abc")
            loadAndPlay(it)
            MusicRepository.getCurrentSong()?.uri?.let { uri->
                getAlbumArtFromUri(this, uri)?.let { thumbnail = it }
            }
        }
        notifyStateChanged()
    }
    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(1, buildNotification())
    }
    private fun buildNotification(): Notification {
        return Notification.Builder(this, "music")
            .setSmallIcon(R.drawable.ic_ringtone)
            .setLargeIcon(thumbnail)
            .setOngoing(true)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()
    }
    //Gửi broadcast nếu thay đổi phía thông báo
    private fun notifyStateChanged() {
        val intent = Intent("ACTION_STATE_CHANGED").setPackage(packageName)
        sendBroadcast(intent)
    }

    override fun onRebind(intent: Intent?) {
        Log.d("TAG", "Service -> onRebind()")
        super.onRebind(intent)
    }
}
