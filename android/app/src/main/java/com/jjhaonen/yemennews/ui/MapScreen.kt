package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.R
import com.jjhaonen.yemennews.domain.Freshness
import com.jjhaonen.yemennews.domain.MapData
import com.jjhaonen.yemennews.domain.freshness
import com.jjhaonen.yemennews.domain.relativeTime
import com.jjhaonen.yemennews.domain.MapShape
import com.jjhaonen.yemennews.domain.hitTest
import com.jjhaonen.yemennews.domain.lastDay
import com.jjhaonen.yemennews.domain.regionName
import kotlinx.serialization.json.Json

// Map bounds in degrees; x is shrunk by cos(15°) so shapes keep their proportions.
private const val WEST = 40.7f
private const val EAST = 54.8f
private const val NORTH = 19.3f
private const val SOUTH = 11.1f
private const val K = 0.966f
private const val MAP_W = (EAST - WEST) * K
private const val MAP_H = NORTH - SOUTH

private val QUIET = Color(0xFFB9C9BC)
private val MEDIUM = Color(0xFFFFB300)
private val HIGH = Color(0xFFD32F2F)
private val SEA = Color(0xFF9CC7E0)

private fun heat(count: Int, sea: Boolean) = when {
    count >= 5 -> HIGH
    count >= 1 -> MEDIUM
    sea -> SEA
    else -> QUIET
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: NewsViewModel,
    modifier: Modifier = Modifier,
    onOpen: (String) -> Unit,
    onAllNews: (String) -> Unit,
) {
    val context = LocalContext.current
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    val shapes = remember {
        val text = context.resources.openRawResource(R.raw.yemen_map).bufferedReader().use { it.readText() }
        Json.decodeFromString<MapData>(text).regions
    }
    val now = minuteClock()
    val state = freshness(sync.feedUpdatedAt, now)
    // Count the 24 hours before the feed was built, and say so when that is not "now".
    val reference = if (state == Freshness.UNKNOWN) now else sync.feedUpdatedAt
    val byRegion = remember(articles, reference) { lastDay(articles, reference) }
    var selected by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer()
    val outline = MaterialTheme.colorScheme.surface
    val highlight = MaterialTheme.colorScheme.onSurface
    val paths = remember(shapes) { shapes.associate { it.id to it.toPath() } }
    val currentShapes by rememberUpdatedState(shapes)

    Column(modifier) {
        TopAppBar(title = { Text(if (state == Freshness.FRESH) "خريطة آخر 24 ساعة" else "خريطة الأخبار المحفوظة") })
        val age = when (state) {
            Freshness.UNKNOWN -> "تنبيه: وقت تحديث الأخبار غير معروف، وقد لا يكون العدّ دقيقاً."
            Freshness.STALE -> "تنبيه: العدّ لـ24 ساعة قبل آخر نشرة، وهي ${relativeTime(sync.feedUpdatedAt, now)}."
            Freshness.FRESH -> "تحديث النشرة ${relativeTime(sync.feedUpdatedAt, now)}"
        }
        Text(
            age,
            style = MaterialTheme.typography.labelMedium,
            color = if (state == Freshness.FRESH) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(QUIET, "هادئ")
            Legend(MEDIUM, "من 1 إلى 4")
            Legend(HIGH, "5 فأكثر")
        }
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, drag, factor, _ ->
                            val next = (zoom * factor).coerceIn(1f, 8f)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            // Keep the point under the fingers in place while zooming.
                            val moved = (centroid - center) - ((centroid - center) - pan) * (next / zoom) + drag
                            val limit = size.width * next / 2f
                            pan = Offset(moved.x.coerceIn(-limit, limit), moved.y.coerceIn(-limit, limit))
                            zoom = next
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val scale = fit(size.width.toFloat(), size.height.toFloat()) * zoom
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val point = (tap - center - pan) / scale + Offset(MAP_W / 2f, MAP_H / 2f)
                            selected = hitTest(currentShapes, point.x / K + WEST, NORTH - point.y)?.id
                        }
                    },
            ) {
                val scale = fit(size.width, size.height) * zoom
                val origin = center + pan - Offset(MAP_W / 2f, MAP_H / 2f) * scale
                withTransform({
                    translate(origin.x, origin.y)
                    scale(scale, scale, Offset.Zero)
                }) {
                    shapes.forEach { shape ->
                        val path = paths.getValue(shape.id)
                        val count = byRegion[shape.id]?.size ?: 0
                        drawPath(path, heat(count, shape.sea), alpha = if (shape.sea) 0.75f else 1f)
                        drawPath(path, outline, style = Stroke(1.dp.toPx() / scale))
                    }
                    selected?.let { id -> paths[id]?.let { drawPath(it, highlight, style = Stroke(3.dp.toPx() / scale)) } }
                }
                shapes.forEach { shape ->
                    val at = origin + Offset((shape.label[0] - WEST) * K, NORTH - shape.label[1]) * scale
                    val count = byRegion[shape.id]?.size ?: 0
                    if (count > 0) {
                        val radius = 11.dp.toPx()
                        drawCircle(Color.White, radius, at)
                        drawCircle(HIGH, radius, at, style = Stroke(2.dp.toPx()))
                        val text = measurer.measure("$count", TextStyle(Color.Black, 11.sp, FontWeight.Bold))
                        drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f))
                    }
                    if (zoom >= 2f || shape.sea) {
                        val name = measurer.measure(regionName(shape.id), TextStyle(Color(0xFF102027), 10.sp))
                        val top = at + Offset(-name.size.width / 2f, 12.dp.toPx())
                        drawText(name, topLeft = top)
                    }
                }
            }
            Text(
                "كبّر بإصبعين، واضغط على المنطقة. حدود المناطق البحرية تقريبية.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
            )
        }
    }

    selected?.let { id ->
        val news = byRegion[id].orEmpty()
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text(
                    "${regionName(id)}: ${news.size} " + if (state == Freshness.FRESH) "خلال 24 ساعة" else "في آخر نشرة محفوظة", style = MaterialTheme.typography.titleLarge) }
                item {
                    Button({ selected = null; onAllNews(id) }, Modifier.fillMaxWidth()) { Text("فتح كل أخبار المنطقة") }
                }
                if (news.isEmpty()) item { EmptyMessage("لا توجد أخبار لهذه المنطقة خلال آخر 24 ساعة.") }
                items(news.take(10), key = { it.id }) { ArticleCard(it, showImage = false) { selected = null; onOpen(it.id) } }
            }
        }
    }
}

private fun fit(width: Float, height: Float) = minOf(width / MAP_W, height / MAP_H)

private fun MapShape.toPath() = Path().also { path ->
    rings.forEach { ring ->
        for (i in ring.indices step 2) {
            val x = (ring[i] - WEST) * K
            val y = NORTH - ring[i + 1]
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
