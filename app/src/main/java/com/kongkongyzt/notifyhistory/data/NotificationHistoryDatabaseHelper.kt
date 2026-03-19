package com.kongkongyzt.notifyhistory.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NotificationHistoryDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NOTIFICATION_HISTORY (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_NOTIFICATION_KEY TEXT NOT NULL UNIQUE,
                $COLUMN_PACKAGE_NAME TEXT NOT NULL,
                $COLUMN_APP_NAME TEXT NOT NULL,
                $COLUMN_TITLE TEXT NOT NULL DEFAULT '',
                $COLUMN_BODY TEXT NOT NULL DEFAULT '',
                $COLUMN_CHANNEL_ID TEXT,
                $COLUMN_POSTED_AT INTEGER NOT NULL,
                $COLUMN_REMOVED_AT INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX $INDEX_POSTED_AT
            ON $TABLE_NOTIFICATION_HISTORY ($COLUMN_POSTED_AT DESC)
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP INDEX IF EXISTS $INDEX_POSTED_AT")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NOTIFICATION_HISTORY")
        onCreate(db)
    }

    fun upsertPosted(notification: CapturedNotification) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_PACKAGE_NAME, notification.packageName)
            put(COLUMN_APP_NAME, notification.appName)
            put(COLUMN_TITLE, notification.title)
            put(COLUMN_BODY, notification.body)
            put(COLUMN_CHANNEL_ID, notification.channelId)
            put(COLUMN_POSTED_AT, notification.postedAt)
            putNull(COLUMN_REMOVED_AT)
        }

        val rowsUpdated = db.update(
            TABLE_NOTIFICATION_HISTORY,
            values,
            "$COLUMN_NOTIFICATION_KEY = ?",
            arrayOf(notification.notificationKey)
        )

        if (rowsUpdated == 0) {
            values.put(COLUMN_NOTIFICATION_KEY, notification.notificationKey)
            db.insert(TABLE_NOTIFICATION_HISTORY, null, values)
        }
    }

    fun markRemoved(notificationKey: String, removedAt: Long) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_REMOVED_AT, removedAt)
        }
        db.update(
            TABLE_NOTIFICATION_HISTORY,
            values,
            "$COLUMN_NOTIFICATION_KEY = ?",
            arrayOf(notificationKey)
        )
    }

    fun getRecentRecords(limit: Int): List<NotificationRecord> {
        val db = readableDatabase
        val query = """
            SELECT
                $COLUMN_ID,
                $COLUMN_NOTIFICATION_KEY,
                $COLUMN_PACKAGE_NAME,
                $COLUMN_APP_NAME,
                $COLUMN_TITLE,
                $COLUMN_BODY,
                $COLUMN_CHANNEL_ID,
                $COLUMN_POSTED_AT,
                $COLUMN_REMOVED_AT
            FROM $TABLE_NOTIFICATION_HISTORY
            ORDER BY $COLUMN_POSTED_AT DESC, $COLUMN_ID DESC
            LIMIT ?
        """.trimIndent()

        return db.rawQuery(query, arrayOf(limit.toString())).use { cursor ->
            buildList {
                val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
                val keyIndex = cursor.getColumnIndexOrThrow(COLUMN_NOTIFICATION_KEY)
                val packageIndex = cursor.getColumnIndexOrThrow(COLUMN_PACKAGE_NAME)
                val appNameIndex = cursor.getColumnIndexOrThrow(COLUMN_APP_NAME)
                val titleIndex = cursor.getColumnIndexOrThrow(COLUMN_TITLE)
                val bodyIndex = cursor.getColumnIndexOrThrow(COLUMN_BODY)
                val channelIndex = cursor.getColumnIndexOrThrow(COLUMN_CHANNEL_ID)
                val postedAtIndex = cursor.getColumnIndexOrThrow(COLUMN_POSTED_AT)
                val removedAtIndex = cursor.getColumnIndexOrThrow(COLUMN_REMOVED_AT)

                while (cursor.moveToNext()) {
                    add(
                        NotificationRecord(
                            id = cursor.getLong(idIndex),
                            notificationKey = cursor.getString(keyIndex),
                            packageName = cursor.getString(packageIndex),
                            appName = cursor.getString(appNameIndex),
                            title = cursor.getString(titleIndex),
                            body = cursor.getString(bodyIndex),
                            channelId = cursor.getString(channelIndex),
                            postedAt = cursor.getLong(postedAtIndex),
                            removedAt = cursor.getLongOrNull(removedAtIndex)
                        )
                    )
                }
            }
        }
    }

    fun clearAll() {
        writableDatabase.delete(TABLE_NOTIFICATION_HISTORY, null, null)
    }

    private fun android.database.Cursor.getLongOrNull(index: Int): Long? {
        return if (isNull(index)) null else getLong(index)
    }

    companion object {
        private const val DATABASE_NAME = "notification_history.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_NOTIFICATION_HISTORY = "notification_history"
        private const val COLUMN_ID = "_id"
        private const val COLUMN_NOTIFICATION_KEY = "notification_key"
        private const val COLUMN_PACKAGE_NAME = "package_name"
        private const val COLUMN_APP_NAME = "app_name"
        private const val COLUMN_TITLE = "title"
        private const val COLUMN_BODY = "body"
        private const val COLUMN_CHANNEL_ID = "channel_id"
        private const val COLUMN_POSTED_AT = "posted_at"
        private const val COLUMN_REMOVED_AT = "removed_at"

        private const val INDEX_POSTED_AT = "idx_notification_history_posted_at"
    }
}
