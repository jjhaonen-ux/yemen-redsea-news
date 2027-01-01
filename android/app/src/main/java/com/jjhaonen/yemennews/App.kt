package com.jjhaonen.yemennews

import android.app.Application
import com.jjhaonen.yemennews.data.AppDatabase
import com.jjhaonen.yemennews.data.FeedRepository
import com.jjhaonen.yemennews.data.SettingsStore

class App : Application() {
    val repository by lazy { FeedRepository(this, AppDatabase.create(this)) }
    val settings by lazy { SettingsStore(this) }
}
