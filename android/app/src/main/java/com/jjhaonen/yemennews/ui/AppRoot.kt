package com.jjhaonen.yemennews.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.jjhaonen.yemennews.R

enum class Tab(val label: String, val icon: Int) {
    NEWS("الأخبار", R.drawable.ic_news),
    MAP("الخريطة", R.drawable.ic_map),
    SEARCH("البحث", R.drawable.ic_search),
    SAVED("المحفوظات", R.drawable.ic_bookmark),
    SETTINGS("الإعدادات", R.drawable.ic_settings),
}

@Composable
fun AppRoot(viewModel: NewsViewModel, openRequest: String? = null, onRequestHandled: () -> Unit = {}) {
    var tab by rememberSaveable { mutableStateOf(Tab.NEWS) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var regionRequest by rememberSaveable { mutableStateOf<String?>(null) }
    val holder = rememberSaveableStateHolder()

    LaunchedEffect(openRequest) {
        if (openRequest != null) {
            openId = openRequest
            onRequestHandled()
        }
    }

    val id = openId
    if (id != null) {
        BackHandler { openId = null }
        DetailScreen(viewModel, id, onBack = { openId = null })
        return
    }
    BackHandler(enabled = tab != Tab.NEWS) { tab = Tab.NEWS }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        // The holder keeps each tab's scroll position and filters.
        holder.SaveableStateProvider(tab.name) {
            val modifier = Modifier.padding(bottom = padding.calculateBottomPadding()).fillMaxSize()
            when (tab) {
                Tab.NEWS -> HomeScreen(viewModel, modifier, regionRequest, { regionRequest = null }) { openId = it }
                Tab.MAP -> MapScreen(viewModel, modifier, onOpen = { openId = it }) { regionRequest = it; tab = Tab.NEWS }
                Tab.SEARCH -> SearchScreen(viewModel, modifier) { openId = it }
                Tab.SAVED -> SavedScreen(viewModel, modifier) { openId = it }
                Tab.SETTINGS -> SettingsScreen(viewModel, modifier)
            }
        }
    }
}
