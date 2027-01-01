package com.jjhaonen.yemennews

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jjhaonen.yemennews.alerts.handleAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Debug builds only: lets the emulator test the alert path without Firebase. */
class DebugAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = intent.extras?.keySet().orEmpty().associateWith { intent.getStringExtra(it).orEmpty() }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleAlert(context.applicationContext as App, data)
            } finally {
                pending.finish()
            }
        }
    }
}
