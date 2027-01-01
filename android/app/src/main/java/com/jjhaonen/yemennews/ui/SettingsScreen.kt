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
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.jjhaonen.yemennews.alerts.Alerts
import com.jjhaonen.yemennews.data.Settings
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
            AlertSettings(settings) { viewModel.updateSettings(it) }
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

@Composable
private fun AlertSettings(settings: Settings, update: ((Settings) -> Settings) -> Unit) {
    val context = LocalContext.current
    Text("التنبيهات", style = MaterialTheme.typography.titleMedium)
    if (!Alerts.configured(context)) {
        Text("التنبيهات الفورية غير مفعّلة في هذه النسخة (ينقصها إعداد Firebase).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    ToggleRow("تنبيهات العاجل", settings.alerts) { on -> update { it.copy(alerts = on) } }
    if (settings.alerts) {
        ToggleRow("محافظاتي المفضلة فقط", settings.favoritesOnly) { on -> update { it.copy(favoritesOnly = on) } }
        ToggleRow("ساعات الهدوء (تنبيه بدون صوت)", settings.quietHours) { on -> update { it.copy(quietHours = on) } }
        if (settings.quietHours) {
            HourRow("من الساعة", settings.quietFrom) { hour -> update { it.copy(quietFrom = hour) } }
            HourRow("إلى الساعة", settings.quietTo) { hour -> update { it.copy(quietTo = hour) } }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun HourRow(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        TextButton({ onChange((hour + 23) % 24) }) { Text("−") }
        Text("%02d:00".format(hour))
        TextButton({ onChange((hour + 1) % 24) }) { Text("+") }
    }
}
