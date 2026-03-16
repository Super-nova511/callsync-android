package com.callsync

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

    fun postCallLog(
        serverUrl: String,
        number: String,
        type: String,
        duration: Long,
        timestamp: Long
    ): Boolean {
        return try {
            val body = JSONObject().apply {
                put("number",    number)
                put("type",      type)
                put("duration",  duration)
                put("timestamp", timestamp)
            }.toString()

            val request = Request.Builder()
                .url("$serverUrl/api/calllogs")
                .post(body.toRequestBody(JSON_TYPE))
                .build()

            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            false
        }
    }
}
