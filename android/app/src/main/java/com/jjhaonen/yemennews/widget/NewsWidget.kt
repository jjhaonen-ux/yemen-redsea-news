package com.jjhaonen.yemennews.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.jjhaonen.yemennews.App
import com.jjhaonen.yemennews.MainActivity
import com.jjhaonen.yemennews.alerts.EXTRA_ARTICLE_ID
import com.jjhaonen.yemennews.domain.regionName
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NewsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as App).repository
        val articles = repository.articles.first()
        val top = articles.filter { it.breaking }.ifEmpty { articles }.take(3)
        val hot = repository.stats.first().take(3).joinToString(" • ") { "${regionName(it.regionId)} ${it.count}" }
        val white = ColorProvider(Color.White)
        val line = TextStyle(color = white, fontSize = 13.sp, textAlign = TextAlign.Right)
        // An absolute time stays true even when the widget is not redrawn.
        val stamp = repository.feedUpdatedAt.takeIf { it > 0 }
            ?.let { "النشرة: " + SimpleDateFormat("d/M HH:mm", Locale.US).format(Date(it)) }
            ?: "وقت النشرة غير معروف"
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Color(0xFF0E4D64)).padding(12.dp)) {
                val title = if (top.any { it.breaking }) "عاجل" else "آخر الأخبار"
                Text(title, GlanceModifier.fillMaxWidth(), TextStyle(color = ColorProvider(Color(0xFFFFB300)), fontWeight = FontWeight.Bold, textAlign = TextAlign.Right))
                Text(stamp, GlanceModifier.fillMaxWidth(), TextStyle(color = white, fontSize = 11.sp, textAlign = TextAlign.Right))
                if (top.isEmpty()) Text("افتح التطبيق لتحميل الأخبار", GlanceModifier.fillMaxWidth(), line)
                top.forEach { article ->
                    val open = Intent(context, MainActivity::class.java)
                        .setAction(article.id) // makes each row's intent distinct
                        .putExtra(EXTRA_ARTICLE_ID, article.id)
                    Text(
                        article.title,
                        GlanceModifier.fillMaxWidth().padding(top = 6.dp).clickable(actionStartActivity(open)),
                        line,
                        maxLines = 2,
                    )
                }
                if (hot.isNotEmpty()) Text("الأسخن: $hot", GlanceModifier.fillMaxWidth().padding(top = 8.dp), TextStyle(color = white, fontSize = 11.sp, textAlign = TextAlign.Right))
            }
        }
    }
}

class NewsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NewsWidget()
}
