package com.jjhaonen.yemennews.alerts

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.jjhaonen.yemennews.App
import com.jjhaonen.yemennews.domain.SEA_IDS
import kotlinx.coroutines.runBlocking

/** Data keys match backend/fcm_sender.py. */
suspend fun handleAlert(app: App, data: Map<String, String>) {
    val id = data["id"].orEmpty()
    val title = data["title"].orEmpty()
    if (id.isEmpty() || title.isEmpty()) return
    // Store the story first: the alert can arrive before the published feed has it.
    app.repository.addFromAlert(data)
    Alerts.show(
        app, app.settings.settings.value, id, title,
        data["source"].orEmpty(), data["region_name"].orEmpty(), data["region_id"] in SEA_IDS,
    )
}

class NewsMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        // Already on a background thread; finish before the service is released.
        runBlocking { handleAlert(application as App, message.data) }
    }

    override fun onNewToken(token: String) {
        Alerts.syncTopics(this, (application as App).settings.settings.value)
    }
}
