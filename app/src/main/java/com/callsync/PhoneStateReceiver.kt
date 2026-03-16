package com.callsync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.work.BackoffPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class PhoneStateReceiver : BroadcastReceiver() {

    companion object {
        private const val PREF_NAME       = "phone_state_prefs"
        private const val PREF_PREV_STATE = "prev_phone_state"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_NEW_OUTGOING_CALL -> {
                saveState(context, TelephonyManager.EXTRA_STATE_OFFHOOK)
            }

            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
                val prev  = loadState(context)

                when (state) {
                    TelephonyManager.EXTRA_STATE_RINGING,
                    TelephonyManager.EXTRA_STATE_OFFHOOK -> saveState(context, state)

                    TelephonyManager.EXTRA_STATE_IDLE -> {
                        if (prev == TelephonyManager.EXTRA_STATE_OFFHOOK ||
                            prev == TelephonyManager.EXTRA_STATE_RINGING) {
                            scheduleSyncJob(context)
                        }
                        saveState(context, state)
                    }
                }
            }
        }
    }

    private fun scheduleSyncJob(context: Context) {
        val request = OneTimeWorkRequestBuilder<CallLogSyncWorker>()
            .setInitialDelay(2, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    private fun saveState(ctx: Context, state: String) =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(PREF_PREV_STATE, state).apply()

    private fun loadState(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(PREF_PREV_STATE, TelephonyManager.EXTRA_STATE_IDLE)
            ?: TelephonyManager.EXTRA_STATE_IDLE
}
