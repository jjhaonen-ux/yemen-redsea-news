package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.R
import com.jjhaonen.yemennews.domain.relativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(viewModel: NewsViewModel, id: String, onBack: () -> Unit) {
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val saved = favorites.any { it.id == id }
    val article = articles.firstOrNull { it.id == id } ?: favorites.firstOrNull { it.id == id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الخبر") },
                navigationIcon = { IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "رجوع") } },
                actions = {
                    if (article != null) {
                        IconButton({ viewModel.setFavorite(article, !saved) }) {
                            Icon(
                                painterResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                                if (saved) "إزالة من المحفوظات" else "حفظ",
                            )
                        }
                        IconButton({ shareArticle(context, article) }) { Icon(painterResource(R.drawable.ic_share), "مشاركة") }
                    }
                },
            )
        },
    ) { padding ->
        if (article == null) {
            EmptyMessage("جارٍ التحميل…", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!settings.dataSaver) NewsImage(article.image)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (article.breaking) Badge("عاجل", breaking = true)
                if (article.regionName.isNotEmpty()) Badge(article.regionName)
                if (article.category.isNotEmpty() && article.category != article.regionName) Badge(article.category)
            }
            Text(article.title, style = MaterialTheme.typography.titleLarge)
            Text(
                "${article.source} • ${relativeTime(article.publishedAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
            )
            Text(
                article.summary.ifEmpty { "لا يوجد ملخص. افتح الخبر الأصلي للتفاصيل." },
                style = MaterialTheme.typography.bodyLarge,
            )
            Button({ openArticle(context, article.url) }, Modifier.fillMaxWidth()) { Text("فتح الخبر الأصلي") }
            if (article.related.isNotEmpty()) {
                Text("غطّته عدة مصادر", style = MaterialTheme.typography.titleMedium)
                article.related.forEach { other ->
                    OutlinedButton({ openArticle(context, other.url) }, Modifier.fillMaxWidth()) { Text(other.source) }
                }
            }
        }
    }
}
