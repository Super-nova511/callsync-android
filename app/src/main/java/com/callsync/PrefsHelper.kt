package com.callsync

import android.content.Context

object PrefsHelper {
    private const val PREFS_NAME  = "callsync_prefs"
    private const val KEY_LAST_ID = "last_synced_call_id"
    private const val KEY_SERVER  = "server_url"

    fun getLastSyncedId(ctx: Context): Long =
        prefs(ctx).getLong(KEY_LAST_ID, -1L)

    fun setLastSyncedId(ctx: Context, id: Long) =
        prefs(ctx).edit().putLong(KEY_LAST_ID, id).apply()

    fun getServerUrl(ctx: Context): String =
        prefs(ctx).getString(KEY_SERVER, "") ?: ""

    fun setServerUrl(ctx: Context, url: String) =
        prefs(ctx).edit().putString(KEY_SERVER, url.trimEnd('/')).apply()

    fun isServerConfigured(ctx: Context): Boolean =
        getServerUrl(ctx).isNotEmpty()

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
