package com.jjhaonen.yemennews.ui

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjhaonen.yemennews.alerts.Alerts

@Composable
fun NoticeBanners(viewModel: NewsViewModel) {
    val context = LocalContext.current
    val update by viewModel.update.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val prefs = remember { context.getSharedPreferences("alerts", Context.MODE_PRIVATE) }
    var ask by remember { mutableStateOf(settings.alerts && !Alerts.allowed(context) && !prefs.getBoolean("asked", false)) }
    val done = {
        prefs.edit().putBoolean("asked", true).apply()
        ask = false
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { done() }

    update?.let { next ->
        Banner("تحديث جديد متاح: ${next.versionName}", "تنزيل") { openArticle(context, next.apkUrl) }
    }
    if (ask) {
        Banner("هل تريد تنبيهاً عند الأخبار العاجلة؟", "تفعيل", dismiss = done) {
            if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else done()
        }
    }
}

@Composable
private fun Banner(text: String, action: String, dismiss: (() -> Unit)? = null, onAction: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            dismiss?.let { TextButton(it) { Text("لا") } }
            TextButton(onAction) { Text(action) }
        }
    }
}
