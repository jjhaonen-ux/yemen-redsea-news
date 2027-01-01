package com.jjhaonen.yemennews

import android.app.Application
import com.jjhaonen.yemennews.data.AppDatabase
import com.jjhaonen.yemennews.data.FeedRepository

class App : Application() {
    val repository by lazy { FeedRepository(this, AppDatabase.create(this)) }
}
