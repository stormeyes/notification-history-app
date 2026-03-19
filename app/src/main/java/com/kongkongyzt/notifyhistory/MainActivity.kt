package com.kongkongyzt.notifyhistory

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.kongkongyzt.notifyhistory.data.NotificationHistoryRepository
import com.kongkongyzt.notifyhistory.databinding.ActivityMainBinding
import com.kongkongyzt.notifyhistory.notifications.NotificationCaptureService
import com.kongkongyzt.notifyhistory.ui.NotificationHistoryAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val repository by lazy { NotificationHistoryRepository.getInstance(applicationContext) }
    private val adapter = NotificationHistoryAdapter()

    private var receiverRegistered = false

    private val historyUpdatedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshHistory()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupList()
        setupActions()
    }

    override fun onStart() {
        super.onStart()
        registerHistoryReceiver()
    }

    override fun onResume() {
        super.onResume()
        updateAccessState()
        NotificationCaptureService.requestRebindIfPossible(this)
        refreshHistory()
    }

    override fun onStop() {
        unregisterHistoryReceiver()
        super.onStop()
    }

    private fun setupList() {
        binding.notificationList.layoutManager = LinearLayoutManager(this)
        binding.notificationList.adapter = adapter
        binding.notificationList.setHasFixedSize(true)
    }

    private fun setupActions() {
        binding.openAccessButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        binding.refreshButton.setOnClickListener {
            updateAccessState()
            refreshHistory()
        }

        binding.clearButton.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_dialog_title)
                .setMessage(R.string.clear_dialog_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.clear_dialog_confirm) { _, _ ->
                    clearHistory()
                }
                .show()
        }
    }

    private fun updateAccessState() {
        val accessEnabled = isNotificationAccessEnabled()
        binding.statusValueView.text = getString(
            if (accessEnabled) {
                R.string.status_enabled
            } else {
                R.string.status_disabled
            }
        )
        binding.statusValueView.setTextColor(
            ContextCompat.getColor(
                this,
                if (accessEnabled) {
                    R.color.status_active_fg
                } else {
                    R.color.status_removed_fg
                }
            )
        )
    }

    private fun refreshHistory() {
        lifecycleScope.launch {
            val records = withContext(Dispatchers.IO) {
                repository.getRecentRecords()
            }
            adapter.submitList(records)
            binding.historySummaryView.text =
                getString(R.string.history_count_value, records.size)
            binding.emptyStateView.isVisible = records.isEmpty()
        }
    }

    private fun clearHistory() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                repository.clearAll()
            }
            refreshHistory()
            Snackbar.make(binding.root, R.string.history_cleared, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabledListeners.split(':').any { it.contains(packageName) }
    }

    private fun registerHistoryReceiver() {
        if (receiverRegistered) {
            return
        }
        val intentFilter = IntentFilter(NotificationCaptureService.ACTION_HISTORY_UPDATED)
        ContextCompat.registerReceiver(
            this,
            historyUpdatedReceiver,
            intentFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun unregisterHistoryReceiver() {
        if (!receiverRegistered) {
            return
        }
        unregisterReceiver(historyUpdatedReceiver)
        receiverRegistered = false
    }
}
