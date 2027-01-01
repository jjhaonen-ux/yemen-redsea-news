package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.domain.Filter
import com.jjhaonen.yemennews.domain.Freshness
import com.jjhaonen.yemennews.domain.freshness
import com.jjhaonen.yemennews.domain.REGIONS
import com.jjhaonen.yemennews.domain.applyFilter
import com.jjhaonen.yemennews.domain.regionName
import com.jjhaonen.yemennews.domain.relativeTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: NewsViewModel,
    modifier: Modifier = Modifier,
    regionRequest: String? = null,
    onRequestHandled: () -> Unit = {},
    onOpen: (String) -> Unit,
) {
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var region by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val shown = remember(articles, filter, region, settings) {
        applyFilter(articles, filter, region, settings.favoriteRegions, settings.favoriteSources)
    }
    // The map asks for one region's list.
    LaunchedEffect(regionRequest) {
        if (regionRequest != null) {
            region = regionRequest
            list.scrollToItem(0)
            onRequestHandled()
        }
    }
    val toTop = { scope.launch { list.scrollToItem(0) }; Unit }

    Column(modifier) {
        TopAppBar(title = { Text("أخبار اليمن والبحر الأحمر", style = MaterialTheme.typography.titleLarge) })
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val hasMine = settings.favoriteRegions.isNotEmpty() || settings.favoriteSources.isNotEmpty()
            items(Filter.entries.filter { it != Filter.MINE || hasMine }) { item ->
                FilterChip(
                    selected = region == null && filter == item,
                    onClick = { filter = item; region = null; toTop() },
                    label = { Text(item.label) },
                )
            }
            item {
                Box {
                    FilterChip(
                        selected = region != null,
                        onClick = { menu = true },
                        label = { Text(region?.let { regionName(it) } ?: "المحافظات ▾") },
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        val counts = remember(articles) { articles.groupingBy { it.regionId }.eachCount() }
                        REGIONS.filter { !it.sea }.sortedByDescending { counts[it.id] ?: 0 }.forEach {
                            DropdownMenuItem(
                                text = { Text("${it.name} (${counts[it.id] ?: 0})") },
                                onClick = { region = it.id; menu = false; toTop() },
                            )
                        }
                    }
                }
            }
        }
        SyncStatus(sync)
        NoticeBanners(viewModel)
        PullToRefreshBox(isRefreshing = sync.loading, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (shown.isEmpty() && !sync.loading) {
                    item { EmptyMessage(if (articles.isEmpty()) "لا توجد أخبار. اسحب للتحديث." else "لا توجد أخبار في هذا القسم الآن.") }
                }
                items(shown, key = { it.id }) { ArticleCard(it, !settings.dataSaver) { onOpen(it.id) } }
            }
        }
    }
}

/** The age of the news comes from the feed itself; the connection time is shown apart from it. */
@Composable
private fun SyncStatus(sync: SyncState) {
    val now = minuteClock()
    val state = freshness(sync.feedUpdatedAt, now)
    val news = when (state) {
        Freshness.UNKNOWN -> "تنبيه: وقت تحديث الأخبار غير معروف"
        Freshness.STALE -> "تنبيه: الأخبار قديمة، آخر تحديث للنشرة ${relativeTime(sync.feedUpdatedAt, now)}"
        Freshness.FRESH -> "تحديث النشرة ${relativeTime(sync.feedUpdatedAt, now)}"
    }
    val link = when {
        sync.failed -> "لا يوجد اتصال، تعرض الأخبار المحفوظة. اسحب للمحاولة."
        sync.checkedAt > 0 -> "آخر اتصال بالخادم ${relativeTime(sync.checkedAt, now)}"
        else -> "لم يتم الاتصال بعد"
    }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(
            news,
            style = MaterialTheme.typography.labelMedium,
            color = if (state == Freshness.FRESH) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
        )
        Text(
            link,
            style = MaterialTheme.typography.labelSmall,
            color = if (sync.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
        )
    }
}
