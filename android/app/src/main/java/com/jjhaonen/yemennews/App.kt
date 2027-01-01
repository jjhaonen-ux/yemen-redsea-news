package com.jjhaonen.yemennews

import android.app.Application
import androidx.glance.appwidget.updateAll
import com.jjhaonen.yemennews.alerts.Alerts
import com.jjhaonen.yemennews.alerts.SyncWorker
import com.jjhaonen.yemennews.widget.NewsWidget
import com.jjhaonen.yemennews.data.AppDatabase
import com.jjhaonen.yemennews.data.FeedRepository
import com.jjhaonen.yemennews.data.SettingsStore

class App : Application() {
    val repository by lazy {
        FeedRepository(this, AppDatabase.create(this)) { runCatching { NewsWidget().updateAll(this) } }
    }
    val settings by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        Alerts.createChannels(this)
        SyncWorker.schedule(this)
        Alerts.syncTopics(this, settings.settings.value)
    }
}
