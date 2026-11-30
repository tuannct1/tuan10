package com.example.tuan10.activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tuan10.service.MyService
import com.example.tuan10.model.Song
import com.example.tuan10.adapter.MyAdapter
import com.example.tuan10.databinding.ActivityMain2Binding
import com.example.tuan10.repository.MusicRepository
import com.example.tuan10.service.MyService2

class MusicListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMain2Binding
    private lateinit var adapter: MyAdapter
    private var songList: List<Song> = emptyList()
    //Xin quyền hiện thị danh sách bài hát
     private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { permissible ->
            if (permissible) {
                binding.layoutPermission.visibility = View.GONE
                loadAndShowSongs()
            } else {
                binding.layoutPermission.visibility = View.VISIBLE
                Toast.makeText(this, "Cần cấp quyền để hiển thị nhạc trong máy", Toast.LENGTH_SHORT).show()
            }
        }
    //Xin quyền hiện thị thông báo
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { permissible ->
            if (!permissible) {
                Toast.makeText(
                    this,
                    "Bạn sẽ không thấy thông báo điều khiển nhạc",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMain2Binding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //Yêu cầu quyền được gửi thông báo
        requestNotificationPermission()

        //Khởi tạo dapter
        adapter = MyAdapter(
            songList = songList,
            ::openPlayerScreen,
        )
        binding.rvSongs.adapter = adapter

        //Kiểm tra quyền nếu đã có thì load songs lên giao diện
        if (ContextCompat.checkSelfPermission(this, getAudioPermission()) == PackageManager.PERMISSION_GRANTED) {
            binding.layoutPermission.visibility = View.GONE
            loadAndShowSongs()
        }

        //Set sự kiện cho xin quyền
        binding.btnGrantPermission.setOnClickListener {
            requestPermissionLauncher.launch(getAudioPermission())
        }
        //Test vòng đời
        binding.btnSearch.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }
    }
    private fun openPlayerScreen(index: Int) {

        //Tạo intent để start PlayActivity
        val intent = Intent(this, PlayerActivity::class.java)
        MusicRepository.currentIndex = index

        //Tạo intent để start Service
        val intent2 = Intent(this, MyService::class.java).apply {
            data = songList[index].uri
        }

        startForegroundService(intent2)


        startActivity(intent)
    }

    @SuppressLint("SetTextI18n")
    private fun loadAndShowSongs() {
        songList = loadSongsFromDevice()
        adapter.updateSongs(songList)
        binding.tvSongCount.text = "${songList.size} bài hát"
        MusicRepository.songList = songList
    }

    private fun loadSongsFromDevice(): List<Song> {
        val songList = mutableListOf<Song>()
        val collection =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(
                    MediaStore.VOLUME_EXTERNAL
                )
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION
        )

        // Chỉ lấy file nhạc thực sự và có độ dài >= 10 giây (10.000 ms)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Không rõ tên bài hát"
                val rawArtist = cursor.getString(artistCol)
                val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                    "Nghệ sĩ không xác định"
                } else {
                    rawArtist
                }
                val duration = cursor.getInt(durationCol)

                // Tạo Uri chuẩn để MediaPlayer phát được trên mọi đời Android
                val audioUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                songList.add(
                    Song(
                        title = title,
                        artist = artist,
                        uri = audioUri,
                        duration = duration
                    )
                )
            }
        }
        return songList
    }

    //Kiểm tra xem app đã có quyền chưa nếu chưa thì  xin quyền thông báo
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    //Lấy quyến đọc audio theo API
    private fun getAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
}