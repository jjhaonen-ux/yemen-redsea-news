package com.jjhaonen.yemennews

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.LaunchedEffect
import com.jjhaonen.yemennews.alerts.Alerts
import com.jjhaonen.yemennews.alerts.EXTRA_ARTICLE_ID
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jjhaonen.yemennews.data.ThemeMode
import com.jjhaonen.yemennews.ui.AppRoot
import com.jjhaonen.yemennews.ui.AppTheme
import com.jjhaonen.yemennews.ui.NewsViewModel

class MainActivity : ComponentActivity() {
    /** Story to open, from a notification or the widget. */
    private val requested = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_ARTICLE_ID)?.let { requested.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as App
        if (savedInstanceState == null) requested.value = intent.getStringExtra(EXTRA_ARTICLE_ID)
        setContent {
            val viewModel = viewModel { NewsViewModel(app.repository, app.settings) }
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val openRequest by requested.collectAsStateWithLifecycle()
            LaunchedEffect(settings.alerts, settings.favoritesOnly, settings.favoriteRegions) {
                Alerts.syncTopics(app, settings)
            }
            AppTheme(dark) { AppRoot(viewModel, openRequest) { requested.value = null } }
        }
    }
}
