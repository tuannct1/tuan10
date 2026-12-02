package com.example.tuan10.activity

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.widget.SeekBar
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.tuan10.service.MyService
import com.example.tuan10.R
import com.example.tuan10.broadcast.MyReceiver
import com.example.tuan10.databinding.ActivityMainBinding
import com.example.tuan10.model.getAlbumArtFromUri
import com.example.tuan10.repository.MusicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlayerActivity : AppCompatActivity() {
    private lateinit var binding : ActivityMainBinding
    private var myService : MyService?=  null
    private var countJob : Job? = null
    private val stateReceiver = MyReceiver(::updateUI, ::stop)

    //Tạo connection để khỏi tạo service
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d("TAG", "Activity -> onServiceConnected() ")
            val binder = service as MyService.LocalBinder
            myService = binder.getService()
            startDemSo()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            myService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        //Tạo intentfilet để đón action
        val filter = IntentFilter().apply {
            addAction("ACTION_STATE_CHANGED")
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }

        //Đắng kí 1 receiver để đồng bộ nút bấm vào giao diện khi thay đổi trên thông báo
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        //Set up màn hình lúc start
        setupSongInfo()

        //Bind service
        val intent2 = Intent(this, MyService::class.java)
        bindService(intent2, connection, BIND_AUTO_CREATE)

        //Xử lí sự kiện nút bật phát
        binding.btnPlayPause.setOnClickListener {
            togglePlay()
            updateUI()
        }

        //Set sự kiện thay đổi seekbar để seekto nhạc
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
           }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                myService?.seekTo(seekBar.progress)
            }
        })

        //Test vòng đời
        binding.btnDownload.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }
        binding.btnComment.setOnClickListener {
            onDestroy()
        }

        //Set sự kiện cho nút next bài hát
        binding.btnNext.setOnClickListener {
            myService?.playNextSong()
            setupSongInfo()
        }

        //Set sự kiện cho nút previous bài hát
        binding.btnPrev.setOnClickListener {
            myService?.playPreviousSong()
            setupSongInfo()
        }
    }

    //Set up thông tin khi mở màn hình
    private fun setupSongInfo() {
        val songArtist = MusicRepository.getCurrentSong()?.artist
        val songTitle = MusicRepository.getCurrentSong()?.title
        val songDuration = MusicRepository.getCurrentSong()?.duration ?: 0
        MusicRepository.getCurrentSong()?.uri?.let { uri->
            getAlbumArtFromUri(this, uri)?.let { binding.ivDiscCover.setImageBitmap(it) }
        }
        binding.tvSongTitle.text = songTitle
        binding.tvArtist.text = songArtist
        binding.seekBar.min = 0
        binding.seekBar.max = songDuration
        binding.tvTotalTime.text = formatTime(songDuration)
    }

    //Nhận dữ liệu liên tục từ flow
    private fun startDemSo() {
        countJob = lifecycleScope.launch {
            myService?.demSo()?.collect { so ->
                binding.tvCurrentTime.text = formatTime(so)
                binding.seekBar.progress = so
            }
        }
    }

    //Thay đổi trạng thái phát khi tắt bật
    private fun togglePlay() {
        val service = myService ?: return
        if (service.getPlayStatus()) {
            service.pause()
        } else {
            service.playOrResume()
        }
    }
    fun stop(){
        myService?.pause()
    }

    //Đồng bộ trạng thái tắt bật bài hát ở UI
    private fun updateUI() {
        val service = myService ?: return
        setupSongInfo()
        countJob?.cancel()
        if (service.getPlayStatus()) {
            binding.btnPlayPause.setImageResource(R.drawable.ic_pause)
            startDemSo()
        } else {
            binding.btnPlayPause.setImageResource(R.drawable.ic_play)
        }
    }

    override fun onDestroy() {
        Log.d("TAG", "onDestroyPlayer")
        super.onDestroy()
        countJob?.cancel()
        unregisterReceiver(stateReceiver)
        unbindService(connection)
    }

    //Hàm format time để đổi mini giây thành text đúng định dạng
    private fun formatTime(ms: Int): String {
        val s = ms /1000
        return "%d:%02d".format(s / 60, s % 60)
    }
}