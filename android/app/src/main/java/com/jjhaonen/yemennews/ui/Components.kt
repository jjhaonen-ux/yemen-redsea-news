package com.jjhaonen.yemennews.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jjhaonen.yemennews.R
import com.jjhaonen.yemennews.domain.Article
import com.jjhaonen.yemennews.domain.relativeTime

fun openArticle(context: Context, url: String) {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
    } catch (_: ActivityNotFoundException) {
        // No browser installed; nothing to open the link with.
    }
}

/** *bold* renders in WhatsApp; other apps show the asterisks around the headline. */
fun shareArticle(context: Context, article: Article) {
    val text = buildString {
        if (article.breaking) append("عاجل | ")
        append("*").append(article.title).append("*\n\n")
        if (article.summary.isNotEmpty()) append(article.summary).append("\n\n")
        append("المصدر: ").append(article.source).append('\n').append(article.url)
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "مشاركة الخبر"))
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

/** Shows a drawn placeholder while loading, when there is no image and when the site's image fails. */
@Composable
fun NewsImage(url: String, modifier: Modifier = Modifier) {
    val placeholder = painterResource(R.drawable.placeholder)
    AsyncImage(
        model = url.ifEmpty { null },
        contentDescription = null,
        placeholder = placeholder,
        error = placeholder,
        fallback = placeholder,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(10.dp)),
    )
}

@Composable
fun ArticleCard(article: Article, showImage: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showImage) NewsImage(article.image)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (article.breaking) Badge("عاجل", breaking = true)
                if (article.regionName.isNotEmpty()) Badge(article.regionName)
            }
            Text(article.title, style = MaterialTheme.typography.titleMedium)
            if (article.summary.isNotEmpty()) {
                Text(article.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val more = if (article.related.isNotEmpty()) " • مصادر أخرى: ${article.related.size}" else ""
            Text(
                "${article.source} • ${relativeTime(article.publishedAt)}$more",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.outline)
    }
}

/** Current time, refreshed every minute so ages on screen keep counting while it stays open. */
@Composable
fun minuteClock(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000)
        }
    }
    return now
}
