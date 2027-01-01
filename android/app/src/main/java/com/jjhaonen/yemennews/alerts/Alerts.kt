package com.jjhaonen.yemennews.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.jjhaonen.yemennews.MainActivity
import com.jjhaonen.yemennews.R
import com.jjhaonen.yemennews.data.Settings
import com.jjhaonen.yemennews.domain.REGIONS
import com.jjhaonen.yemennews.domain.isQuiet
import com.jjhaonen.yemennews.domain.wantedTopics
import java.util.Calendar

const val EXTRA_ARTICLE_ID = "article_id"

object Alerts {
    private const val FRONT = "front"
    private const val SEA = "sea"
    private const val QUIET = "quiet"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(FRONT, "عاجل الجبهات", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(SEA, "عاجل بحري", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(QUIET, "ساعات الهدوء (بدون صوت)", NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** False until the build includes google-services.json. */
    fun configured(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    fun syncTopics(context: Context, settings: Settings) {
        if (!configured(context)) return
        val wanted = wantedTopics(settings.alerts, settings.favoritesOnly, settings.favoriteRegions)
        val all = listOf("breaking_all") + REGIONS.map { "region_${it.id}" }
        val messaging = FirebaseMessaging.getInstance()
        // Both calls are idempotent and queued by Firebase while offline.
        all.forEach { if (it in wanted) messaging.subscribeToTopic(it) else messaging.unsubscribeFromTopic(it) }
    }

    /** Shows one breaking story once. Returns false if it was already shown or alerts are off. */
    fun show(context: Context, settings: Settings, id: String, title: String, source: String, regionName: String, sea: Boolean): Boolean {
        if (!settings.alerts || !allowed(context)) return false
        val prefs = context.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        val seen = prefs.getString("seen", "").orEmpty().split(',').filter { it.isNotEmpty() }
        if (id in seen) return false
        prefs.edit().putString("seen", (seen + id).takeLast(100).joinToString(",")).apply()
        createChannels(context)
        val quiet = settings.quietHours &&
            isQuiet(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), settings.quietFrom, settings.quietTo)
        val open = PendingIntent.getActivity(
            context,
            id.hashCode(),
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ARTICLE_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, if (quiet) QUIET else if (sea) SEA else FRONT)
            .setSmallIcon(R.drawable.ic_news)
            .setContentTitle(if (regionName.isEmpty()) "عاجل" else "عاجل | $regionName")
            .setContentText(title)
            .setSubText(source)
            .setStyle(NotificationCompat.BigTextStyle().bigText(title))
            .setSilent(quiet)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
        return true
    }
}
