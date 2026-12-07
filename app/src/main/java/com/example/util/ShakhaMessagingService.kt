package com.example.util

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class ShakhaMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "শাখা বার্তা"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["message"]
            ?: return
        val urgent = remoteMessage.data["urgent"]?.equals("true", ignoreCase = true) ?: true

        NotificationHelper.showNoticeNotification(
            context = applicationContext,
            title = title,
            message = body,
            urgent = urgent
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token refreshed")
        subscribeToUrgentTopic()
    }

    companion object {
        private const val TAG = "ShakhaFCM"
        const val TOPIC_URGENT_ALERTS = "shakha_urgent_alerts"

        fun subscribeToUrgentTopic() {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(TOPIC_URGENT_ALERTS)
                .addOnSuccessListener {
                    Log.d(TAG, "Subscribed to FCM topic: $TOPIC_URGENT_ALERTS")
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to subscribe to FCM topic: ${e.message}")
                }
        }
    }
}
