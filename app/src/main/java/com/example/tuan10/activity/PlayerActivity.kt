package com.example.tuan10.activity

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.widget.SeekBar
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.tuan10.service.MyService
import com.example.tuan10.R
import com.example.tuan10.databinding.ActivityMainBinding
import com.example.tuan10.model.getAlbumArtFromUri
import com.example.tuan10.repository.MusicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlayerActivity : AppCompatActivity() {
    private var myService : MyService?=  null
    private var countJob : Job? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MyService.LocalBinder
            myService = binder.getService()
            startDemSo()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            myService = null
        }
    }
    private lateinit var binding : ActivityMainBinding
    @RequiresApi(Build.VERSION_CODES.O)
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
        //Set up view lúc start
        setupSongInfo()
        //Bind service
        val intent2 = Intent(this, MyService::class.java)
        bindService(intent2, connection, BIND_AUTO_CREATE)


        //Xử lí sự kiện nút bật phát
        binding.btnPlayPause.setOnClickListener {
            val service = myService ?: return@setOnClickListener
            if(service.getPlayStatus()){
                service.pause()
                binding.btnPlayPause.setImageResource(R.drawable.ic_play)
                countJob?.cancel()
            }
            else{
                service.playOrResume()
                binding.btnPlayPause.setImageResource(R.drawable.ic_pause)
                startDemSo()
            }
        }

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
           }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                myService?.seekTo(seekBar.progress)
            }
        })
        binding.btnNext.setOnClickListener {
            myService?.playNextSong()
            setupSongInfo()
        }
        binding.btnPrev.setOnClickListener {
            myService?.playPreviousSong()
            setupSongInfo()
        }
    }
    private fun formatTime(ms: Int): String {
        val s = ms /1000
        return "%d:%02d".format(s / 60, s % 60)
    }

    @RequiresApi(Build.VERSION_CODES.O)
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
    private fun startDemSo() {
        countJob = lifecycleScope.launch {
            myService?.demSo()?.collect { so ->
                binding.tvCurrentTime.text = formatTime(so)
                binding.seekBar.progress = so
            }
        }
    }
}