package com.example.tuan10.broadcast

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.tuan10.activity.PlayerActivity
import com.example.tuan10.service.MyService

class MyReceiver(    private val onStateChanged: () -> Unit
) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "ACTION_STATE_CHANGED" -> onStateChanged()
        }
    }
}