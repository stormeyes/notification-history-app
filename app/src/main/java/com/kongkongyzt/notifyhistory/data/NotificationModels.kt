package com.kongkongyzt.notifyhistory.data

data class CapturedNotification(
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val channelId: String?,
    val postedAt: Long
)

data class NotificationRecord(
    val id: Long,
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val channelId: String?,
    val postedAt: Long,
    val removedAt: Long?
) {
    val isActive: Boolean
        get() = removedAt == null
}
