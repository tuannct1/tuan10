package com.example.demo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.tuan10.R

class ForegroundService : Service() {

    // Khởi tạo Binder làm cầu nối giao tiếp với Activity
    inner class LocalBinder : Binder() {
        fun getService(): ForegroundService = this@ForegroundService
    }

    private val localBinder = LocalBinder()
    private var requestCount = 0

    override fun onCreate() {
        super.onCreate()
        Log.d("DEMO_FG", "1. ForegroundService -> onCreate()")
        createNotificationChannel()
    }

    // Kích hoạt khi Activity gọi startForegroundService()
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("DEMO_FG", "2. ForegroundService -> onStartCommand()")

        val notification = NotificationCompat.Builder(this, "demo_fg_channel")
            .setContentTitle("Foreground Service")
            .setContentText("Đang chạy tác vụ nền...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, notification)
        }

        return START_NOT_STICKY
    }

    // Kích hoạt khi Activity gọi bindService()
    override fun onBind(intent: Intent): IBinder {
        Log.d("DEMO_FG", "3. ForegroundService -> onBind()")
        return localBinder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d("DEMO_FG", "4. ForegroundService -> onUnbind()")
        return true // Trả về true để cho phép kích hoạt onRebind() ở lần bind sau
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        Log.d("DEMO_FG", "5. ForegroundService -> onRebind()")
    }

    override fun onDestroy() {
        Log.d("DEMO_FG", "6. ForegroundService -> onDestroy()")
        super.onDestroy()
    }

    // Hàm nghiệp vụ để Activity gọi trực tiếp sau khi Bind thành công
    fun fetchDataFromService(): String {
        requestCount++
        return "Phản hồi từ Service (lần #$requestCount)"
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "demo_fg_channel",
            "Demo Foreground Channel",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}