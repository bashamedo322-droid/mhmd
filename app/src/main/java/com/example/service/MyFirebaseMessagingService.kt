package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.ui.NotificationStore
import com.example.ui.viewmodel.NotificationAlert
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.text.SimpleDateFormat
import java.util.*

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "New token generated: $token")
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "Nexora HR"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: "New notification alert"
        val type = remoteMessage.data["type"] ?: "info"
        val tabToOpen = remoteMessage.data["tab_to_open"] ?: "dashboard"

        Log.d("FCM", "Message received: $title - $body")

        val titleAr = remoteMessage.data["title_ar"] ?: title
        val titleEn = remoteMessage.data["title_en"] ?: title
        val messageAr = remoteMessage.data["message_ar"] ?: body
        val messageEn = remoteMessage.data["message_en"] ?: body

        val newAlert = NotificationAlert(
            id = UUID.randomUUID().toString(),
            titleAr = titleAr,
            titleEn = titleEn,
            messageAr = messageAr,
            messageEn = messageEn,
            timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            type = type,
            actionableTab = tabToOpen
        )

        // Save persistent notification
        NotificationStore.addNotification(applicationContext, newAlert)

        // Show system drawer notification
        showNotification(title, body, tabToOpen)

        // Trigger local broadcast to let the active UI update immediately
        val broadcastIntent = Intent("com.example.UPDATE_NOTIFICATIONS")
        sendBroadcast(broadcastIntent)
    }

    private fun showNotification(title: String, body: String, tabToOpen: String) {
        val channelId = "nexora_hr_alerts"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Nexora HR Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Channels for receiving Nexora HR notifications"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("tab_to_open", tabToOpen)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}
