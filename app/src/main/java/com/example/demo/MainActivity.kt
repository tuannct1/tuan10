package com.example.demo

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tuan10.databinding.ActivityMain4Binding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMain4Binding
    private var foregroundService: ForegroundService? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as ForegroundService.LocalBinder
            foregroundService = binder.getService()
            binding.tvResult.text = "Trạng thái: Đã kết nối ForegroundService"
            Log.d("DEMO_UI", "Activity -> onServiceConnected()")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            foregroundService = null
            binding.tvResult.text = "Trạng thái: Mất kết nối đột ngột"
            Log.d("DEMO_UI", "Activity -> onServiceDisconnected()")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMain4Binding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        // 1. Background Service
        binding.btnStartBg.setOnClickListener { startBackgroundDemo() }
        binding.btnStopBg.setOnClickListener { stopBackgroundDemo() }

        // 2. Foreground Service
        binding.btnStartFg.setOnClickListener { startForegroundDemo() }
        binding.btnStopFg.setOnClickListener { stopForegroundDemo() }

        // 3. Bound Service & Tương tác
        binding.btnBind.setOnClickListener { bindServiceDemo() }
        binding.btnUnbind.setOnClickListener { unbindServiceDemo() }
        binding.btnCallMethod.setOnClickListener { interactWithService() }
    }

    private fun startBackgroundDemo() {
        val intent = Intent(this, BackgroundService::class.java).apply {
            putExtra("EXTRA_MSG", "Xin chào từ MainActivity")
        }
        startService(intent)
        binding.tvResult.text = "Đã gửi lệnh startService(BackgroundService)"
    }

    private fun stopBackgroundDemo() {
        val intent = Intent(this, BackgroundService::class.java)
        stopService(intent)
        binding.tvResult.text = "Đã gửi lệnh stopService(BackgroundService)"
    }

    private fun startForegroundDemo() {
        val intent = Intent(this, ForegroundService::class.java)
        ContextCompat.startForegroundService(this, intent)
        binding.tvResult.text = "Đã gửi lệnh startForegroundService()"
    }

    private fun stopForegroundDemo() {
        val intent = Intent(this, ForegroundService::class.java)
        stopService(intent)
        binding.tvResult.text = "Đã gửi lệnh stopService(ForegroundService)"
    }

    private fun bindServiceDemo() {
            val intent = Intent(this, ForegroundService::class.java)
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)

    }

    private fun unbindServiceDemo() {
            unbindService(serviceConnection)
            foregroundService = null
            binding.tvResult.text = "Trạng thái: Đã gọi unbindService()"
            Log.d("DEMO_UI", "Activity -> Đã gọi unbindService()")

    }

    private fun interactWithService() {
        if ( foregroundService != null) {
            val result = foregroundService!!.fetchDataFromService()
            binding.tvResult.text = result
            Toast.makeText(this, result, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Chưa Bind tới Service!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStop() {
        super.onStop()
        unbindServiceDemo()
    }
}