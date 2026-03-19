package com.kongkongyzt.notifyhistory.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.kongkongyzt.notifyhistory.R
import com.kongkongyzt.notifyhistory.data.NotificationRecord
import com.kongkongyzt.notifyhistory.databinding.ItemNotificationEntryBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class NotificationHistoryAdapter :
    ListAdapter<NotificationRecord, NotificationHistoryAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemNotificationEntryBinding.inflate(inflater, parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemNotificationEntryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: NotificationRecord) {
            val context = binding.root.context

            binding.appNameView.text = item.appName
            binding.packageNameView.text =
                context.getString(R.string.package_template, item.packageName)
            binding.titleView.text = item.title.ifBlank {
                context.getString(R.string.no_title_placeholder)
            }

            binding.messageView.isVisible = item.body.isNotBlank()
            binding.messageView.text = item.body

            binding.channelView.isVisible = !item.channelId.isNullOrBlank()
            binding.channelView.text = context.getString(
                R.string.channel_template,
                item.channelId.orEmpty()
            )

            binding.timeView.text = formatTimestamp(item.postedAt)
            binding.statusView.text = if (item.isActive) {
                context.getString(R.string.status_active)
            } else {
                context.getString(
                    R.string.status_removed_at,
                    formatTimestamp(item.removedAt ?: item.postedAt)
                )
            }

            val backgroundColor = if (item.isActive) {
                R.color.status_active_bg
            } else {
                R.color.status_removed_bg
            }
            val foregroundColor = if (item.isActive) {
                R.color.status_active_fg
            } else {
                R.color.status_removed_fg
            }
            binding.statusView.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, backgroundColor)
            )
            binding.statusView.setTextColor(ContextCompat.getColor(context, foregroundColor))
        }

        private fun formatTimestamp(timestamp: Long): String {
            return DateTimeFormatterHolder.formatter.format(
                Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
            )
        }
    }

    private object DateTimeFormatterHolder {
        val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern(
            "yyyy-MM-dd HH:mm:ss",
            Locale.getDefault()
        )
    }

    private object DiffCallback : DiffUtil.ItemCallback<NotificationRecord>() {
        override fun areItemsTheSame(
            oldItem: NotificationRecord,
            newItem: NotificationRecord
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: NotificationRecord,
            newItem: NotificationRecord
        ): Boolean {
            return oldItem == newItem
        }
    }
}
