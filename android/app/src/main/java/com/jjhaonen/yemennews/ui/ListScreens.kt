package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.domain.Article
import com.jjhaonen.yemennews.domain.search

@Composable
private fun ArticleList(articles: List<Article>, showImages: Boolean, onOpen: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(articles, key = { it.id }) { ArticleCard(it, showImages) { onOpen(it.id) } }
    }
}

@Composable
fun SearchScreen(viewModel: NewsViewModel, modifier: Modifier = Modifier, onOpen: (String) -> Unit) {
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, articles, favorites) { search((articles + favorites).distinctBy { it.id }, query) }

    Column(modifier.statusBarsPadding()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث في الأخبار المخزنة") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
        when {
            query.isBlank() -> EmptyMessage("البحث يعمل بدون إنترنت.")
            results.isEmpty() -> EmptyMessage("لا توجد نتائج.")
            else -> ArticleList(results, !settings.dataSaver, onOpen)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(viewModel: NewsViewModel, modifier: Modifier = Modifier, onOpen: (String) -> Unit) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(modifier) {
        TopAppBar(title = { Text("المحفوظات") })
        if (favorites.isEmpty()) EmptyMessage("احفظ أي خبر لقراءته لاحقاً بدون إنترنت.")
        else ArticleList(favorites, !settings.dataSaver, onOpen)
    }
}
