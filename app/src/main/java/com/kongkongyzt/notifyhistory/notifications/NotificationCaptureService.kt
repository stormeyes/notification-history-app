package com.kongkongyzt.notifyhistory.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.kongkongyzt.notifyhistory.data.CapturedNotification
import com.kongkongyzt.notifyhistory.data.NotificationHistoryRepository
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class NotificationCaptureService : NotificationListenerService() {
    private val repository by lazy { NotificationHistoryRepository.getInstance(applicationContext) }
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        if (statusBarNotification.packageName == packageName) {
            return
        }

        ioExecutor.execute {
            repository.upsertPosted(buildCapturedNotification(statusBarNotification))
            notifyHistoryUpdated()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        if (statusBarNotification.packageName == packageName) {
            return
        }

        ioExecutor.execute {
            repository.markRemoved(
                notificationKey = statusBarNotification.key,
                removedAt = System.currentTimeMillis()
            )
            notifyHistoryUpdated()
        }
    }

    override fun onListenerConnected() {
        notifyHistoryUpdated()
    }

    override fun onDestroy() {
        ioExecutor.shutdown()
        super.onDestroy()
    }

    private fun buildCapturedNotification(sbn: StatusBarNotification): CapturedNotification {
        val notification = sbn.notification
        val title = resolveTitle(notification)
        val body = resolveBody(notification, title)

        return CapturedNotification(
            notificationKey = sbn.key,
            packageName = sbn.packageName,
            appName = resolveAppName(sbn.packageName),
            title = title,
            body = body,
            channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notification.channelId
            } else {
                null
            },
            postedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }

    private fun resolveTitle(notification: Notification): String {
        val extras = notification.extras
        val titleCandidates = listOf(
            extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE),
            extras.getCharSequence(Notification.EXTRA_TITLE_BIG),
            extras.getCharSequence(Notification.EXTRA_TITLE)
        )
        return titleCandidates
            .mapNotNull { it?.toString()?.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
            .truncate(MAX_TITLE_LENGTH)
    }

    private fun resolveBody(notification: Notification, title: String): String {
        val extras = notification.extras
        val bodyCandidates = linkedSetOf<String>()

        fun addCandidate(value: CharSequence?) {
            val normalized = value
                ?.toString()
                ?.lineSequence()
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.joinToString("\n")
                ?.trim()
                .orEmpty()
            if (normalized.isNotEmpty() && normalized != title) {
                bodyCandidates += normalized
            }
        }

        addCandidate(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
        addCandidate(extras.getCharSequence(Notification.EXTRA_TEXT))
        addCandidate(extras.getCharSequence(Notification.EXTRA_SUB_TEXT))
        addCandidate(extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT))

        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        lines
            ?.filterIsInstance<CharSequence>()
            ?.forEach(::addCandidate)

        return bodyCandidates.joinToString("\n").truncate(MAX_BODY_LENGTH)
    }

    private fun resolveAppName(packageName: String): String {
        return runCatching {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        }.getOrDefault(packageName)
    }

    private fun notifyHistoryUpdated() {
        sendBroadcast(Intent(ACTION_HISTORY_UPDATED).setPackage(packageName))
    }

    private fun String.truncate(maxLength: Int): String {
        return if (length <= maxLength) this else take(maxLength)
    }

    companion object {
        const val ACTION_HISTORY_UPDATED =
            "com.kongkongyzt.notifyhistory.ACTION_HISTORY_UPDATED"

        private const val MAX_TITLE_LENGTH = 300
        private const val MAX_BODY_LENGTH = 4_000

        fun requestRebindIfPossible(service: NotificationListenerService) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(ComponentName(service, NotificationCaptureService::class.java))
                }
            }
        }

        fun requestRebindIfPossible(context: android.content.Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(ComponentName(context, NotificationCaptureService::class.java))
                }
            }
        }
    }
}
