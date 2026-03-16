package com.callsync

import android.content.Context
import android.provider.CallLog
import androidx.work.Worker
import androidx.work.WorkerParameters

class CallLogSyncWorker(
    private val ctx: Context,
    params: WorkerParameters
) : Worker(ctx, params) {

    override fun doWork(): Result {
        val serverUrl = PrefsHelper.getServerUrl(ctx)
        if (serverUrl.isEmpty()) return Result.failure()

        val lastId = PrefsHelper.getLastSyncedId(ctx)

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DURATION,
            CallLog.Calls.DATE
        )

        val cursor = ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null, null,
            "${CallLog.Calls.DATE} DESC"
        ) ?: return Result.retry()

        cursor.use { c ->
            if (!c.moveToFirst()) return Result.success()

            val id       = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls._ID))
            val number   = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)) ?: "Unknown"
            val typeInt  = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.TYPE))
            val duration = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DURATION))
            val dateMs   = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DATE))

            // Duplicate guard — already sent this one
            if (id == lastId) return Result.success()

            val type = when (typeInt) {
                CallLog.Calls.INCOMING_TYPE -> "incoming"
                CallLog.Calls.OUTGOING_TYPE -> "outgoing"
                CallLog.Calls.MISSED_TYPE   -> "missed"
                CallLog.Calls.REJECTED_TYPE -> "missed"
                else                        -> "unknown"
            }

            val success = ApiClient.postCallLog(
                serverUrl, number, type, duration, dateMs / 1000L
            )

            return if (success) {
                PrefsHelper.setLastSyncedId(ctx, id)
                Result.success()
            } else {
                Result.retry()
            }
        }
    }
}
