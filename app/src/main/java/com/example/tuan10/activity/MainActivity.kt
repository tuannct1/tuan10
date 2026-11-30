package com.example.tuan10.activity

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tuan10.R
import com.example.tuan10.service.MyService
private var myService : MyService?=  null


class MainActivity : AppCompatActivity() {
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d("TAG", "Activity2 -> onServiceConnected() ")
            val binder = service as MyService.LocalBinder
            myService = binder.getService()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            myService = null
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main3)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val intent2 = Intent(this, MyService::class.java)
        bindService(intent2, connection, BIND_AUTO_CREATE)

    }

    override fun onDestroy() {
        Log.d("TAG", "onDestroyAcitivitTesst")
        unbindService(connection)
        super.onDestroy()
    }
}