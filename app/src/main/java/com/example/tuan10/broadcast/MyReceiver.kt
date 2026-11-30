package com.example.tuan10.broadcast

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import com.example.tuan10.activity.PlayerActivity
import com.example.tuan10.service.MyService

class MyReceiver(    private val onStateChanged: () -> Unit,
                     private val stop: () -> Unit
) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "ACTION_STATE_CHANGED" -> onStateChanged()
            AudioManager.ACTION_AUDIO_BECOMING_NOISY->stop()
        }
    }
}