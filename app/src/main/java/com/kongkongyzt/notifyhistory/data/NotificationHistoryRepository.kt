package com.kongkongyzt.notifyhistory.data

import android.content.Context

class NotificationHistoryRepository private constructor(context: Context) {
    private val dbHelper = NotificationHistoryDatabaseHelper(context.applicationContext)

    fun upsertPosted(notification: CapturedNotification) {
        dbHelper.upsertPosted(notification)
    }

    fun markRemoved(notificationKey: String, removedAt: Long) {
        dbHelper.markRemoved(notificationKey, removedAt)
    }

    fun getRecentRecords(limit: Int = DEFAULT_LIMIT): List<NotificationRecord> {
        return dbHelper.getRecentRecords(limit)
    }

    fun clearAll() {
        dbHelper.clearAll()
    }

    companion object {
        private const val DEFAULT_LIMIT = 500

        @Volatile
        private var instance: NotificationHistoryRepository? = null

        fun getInstance(context: Context): NotificationHistoryRepository {
            return instance ?: synchronized(this) {
                instance ?: NotificationHistoryRepository(context).also { instance = it }
            }
        }
    }
}
