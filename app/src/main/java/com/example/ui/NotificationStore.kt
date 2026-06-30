package com.example.ui

import android.content.Context
import com.example.ui.viewmodel.NotificationAlert
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object NotificationStore {
    private const val PREFS_NAME = "nexora_notifications"
    private const val KEY_NOTIFS = "notifications_list"

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, NotificationAlert::class.java)
    private val adapter = moshi.adapter<List<NotificationAlert>>(listType)

    fun getNotifications(context: Context): List<NotificationAlert> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_NOTIFS, null) ?: return emptyList()
        return try {
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveNotifications(context: Context, notifications: List<NotificationAlert>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = adapter.toJson(notifications)
        prefs.edit().putString(KEY_NOTIFS, json).apply()
    }

    fun addNotification(context: Context, notification: NotificationAlert) {
        val current = getNotifications(context).toMutableList()
        current.add(0, notification)
        saveNotifications(context, current)
    }

    fun clearAll(context: Context) {
        saveNotifications(context, emptyList())
    }

    fun removeNotification(context: Context, id: String) {
        val current = getNotifications(context).filter { it.id != id }
        saveNotifications(context, current)
    }
}
