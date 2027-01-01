package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.data.ThemeMode
import com.jjhaonen.yemennews.domain.REGIONS

private fun Set<String>.toggle(value: String) = if (value in this) this - value else this + value

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: NewsViewModel, modifier: Modifier = Modifier) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val sources = remember(articles, settings.favoriteSources) {
        // Only outlets with several stories, plus any already chosen.
        val common = articles.groupingBy { it.source }.eachCount().filter { it.value >= 3 }.keys
        (common + settings.favoriteSources).sorted()
    }
    Column(modifier) {
        TopAppBar(title = { Text("الإعدادات") })
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("المظهر", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.theme == mode,
                        onClick = { viewModel.updateSettings { it.copy(theme = mode) } },
                        label = { Text(mode.label) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("وضع توفير البيانات", style = MaterialTheme.typography.titleMedium)
                    Text("إخفاء صور الأخبار", style = MaterialTheme.typography.bodySmall)
                }
                Switch(settings.dataSaver, { on -> viewModel.updateSettings { it.copy(dataSaver = on) } })
            }
            Text("محافظاتي المفضلة", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REGIONS.forEach { region ->
                    FilterChip(
                        selected = region.id in settings.favoriteRegions,
                        onClick = { viewModel.updateSettings { it.copy(favoriteRegions = it.favoriteRegions.toggle(region.id)) } },
                        label = { Text(region.name) },
                    )
                }
            }
            Text("مصادري المفضلة", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sources.forEach { source ->
                    FilterChip(
                        selected = source in settings.favoriteSources,
                        onClick = { viewModel.updateSettings { it.copy(favoriteSources = it.favoriteSources.toggle(source)) } },
                        label = { Text(source) },
                    )
                }
            }
        }
    }
}
