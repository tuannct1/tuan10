package com.example.demo

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class BackgroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.d("DEMO_BG", "1. BackgroundService -> onCreate() (Khởi tạo 1 lần)")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val message = intent?.getStringExtra("EXTRA_MSG") ?: "Không có dữ liệu"
        Log.d("DEMO_BG", "2. BackgroundService -> onStartCommand() | Nhận: $message")

        // Trả về START_NOT_STICKY để không tự khởi động lại nếu bị hệ thống tắt
        return START_NOT_STICKY
    }

    // Không dùng cơ chế Bound nên trả về null
    override fun onBind(intent: Intent): IBinder? = null

    override fun onDestroy() {
        Log.d("DEMO_BG", "3. BackgroundService -> onDestroy() (Dọn dẹp tài nguyên)")
        super.onDestroy()
    }
}