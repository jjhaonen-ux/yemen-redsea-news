package com.jjhaonen.yemennews.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.domain.Article
import com.jjhaonen.yemennews.domain.relativeTime

fun openArticle(context: Context, url: String) {
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
    } catch (_: ActivityNotFoundException) {
        // No browser installed; nothing to open the link with.
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("أخبار اليمن والبحر الأحمر", style = MaterialTheme.typography.titleLarge) }) }) { padding ->
        PullToRefreshBox(isRefreshing = sync.loading, onRefresh = viewModel::refresh, modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val updated = if (sync.lastSync > 0) "آخر تحديث ${relativeTime(sync.lastSync)}" else "لم يتم التحديث بعد"
                    Text(
                        if (sync.failed) "لا يوجد اتصال، تعرض الأخبار المحفوظة. $updated" else updated,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sync.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    )
                }
                if (articles.isEmpty() && !sync.loading) {
                    item { Box(Modifier.fillParentMaxSize(0.6f), Alignment.Center) { Text("لا توجد أخبار. اسحب للتحديث.") } }
                }
                items(articles, key = { it.id }) { ArticleCard(it) { openArticle(context, it.url) } }
            }
        }
    }
}

@Composable
fun Badge(text: String, breaking: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (breaking) colors.onError else colors.onSecondaryContainer,
        modifier = Modifier
            .background(if (breaking) colors.error else colors.secondaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun ArticleCard(article: Article, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (article.breaking) Badge("عاجل", breaking = true)
                if (article.regionName.isNotEmpty()) Badge(article.regionName)
            }
            Text(article.title, style = MaterialTheme.typography.titleMedium)
            if (article.summary.isNotEmpty()) {
                Text(article.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
            val more = if (article.related.isNotEmpty()) " • +${article.related.size} مصادر" else ""
            Text(
                "${article.source} • ${relativeTime(article.publishedAt)}$more",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
