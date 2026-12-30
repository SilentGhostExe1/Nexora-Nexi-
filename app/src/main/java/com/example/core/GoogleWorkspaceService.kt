package com.example.core

import android.app.Activity
import android.content.IntentSender
import android.util.Base64
import android.util.Log
import com.example.data.WorkspaceEmail
import com.example.data.WorkspaceEvent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed interface GoogleAuthRequestResult {
    data class Authorized(val accessToken: String) : GoogleAuthRequestResult
    data class NeedsConsent(val intentSender: IntentSender) : GoogleAuthRequestResult
    data class Failed(val message: String) : GoogleAuthRequestResult
}

object GoogleWorkspaceService {
    private const val TAG = "GoogleWorkspace"

    val SCOPES: List<Scope> = listOf(
        Scope("https://www.googleapis.com/auth/gmail.send"),
        Scope("https://www.googleapis.com/auth/gmail.readonly"),
        Scope("https://www.googleapis.com/auth/calendar.events"),
    )

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun requestWorkspaceAuthorization(activity: Activity): GoogleAuthRequestResult {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(SCOPES)
                .build()
            val result = Identity.getAuthorizationClient(activity).authorize(request).await()
            val pendingIntent = result.pendingIntent
            if (result.hasResolution() && pendingIntent != null) {
                GoogleAuthRequestResult.NeedsConsent(pendingIntent.intentSender)
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    GoogleAuthRequestResult.Authorized(token)
                } else {
                    GoogleAuthRequestResult.Failed("Google did not return an access token.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "OAuth authorization failed", e)
            GoogleAuthRequestResult.Failed(e.localizedMessage ?: "Google authorization failed")
        }
    }

    suspend fun fetchRecentEmails(
        accessToken: String,
        maxResults: Int = 5,
    ): Result<List<WorkspaceEmail>> = withContext(Dispatchers.IO) {
        runCatching {
            val listReq = Request.Builder()
                .url("https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=$maxResults&labelIds=INBOX")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val ids = httpClient.newCall(listReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gmail API ${resp.code}: ${extractGoogleError(body)}")
                }
                val root = JSONObject(body)
                val arr = root.optJSONArray("messages") ?: return@use emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                        if (id.isNotBlank()) add(id)
                    }
                }
            }

            ids.mapNotNull { id ->
                val detailReq = Request.Builder()
                    .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/$id?format=metadata&metadataHeaders=From&metadataHeaders=Subject&metadataHeaders=Date")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                httpClient.newCall(detailReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val headers = obj.optJSONObject("payload")?.optJSONArray("headers")
                    var from = ""
                    var subject = ""
                    var date = ""
                    if (headers != null) {
                        for (j in 0 until headers.length()) {
                            val h = headers.optJSONObject(j) ?: continue
                            when (h.optString("name")) {
                                "From" -> from = h.optString("value")
                                "Subject" -> subject = h.optString("value")
                                "Date" -> date = h.optString("value")
                            }
                        }
                    }
                    WorkspaceEmail(
                        id = id,
                        from = from.ifBlank { "Unknown" },
                        subject = subject.ifBlank { "(No subject)" },
                        snippet = obj.optString("snippet"),
                        date = date.take(16),
                    )
                }
            }
        }
    }

    suspend fun sendEmail(
        accessToken: String,
        to: String,
        subject: String,
        bodyText: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTo = to.replace("\r", "").replace("\n", "").trim()
            val cleanSubject = subject.replace("\r", "").replace("\n", "").trim()
            require(cleanTo.isNotBlank() && cleanTo.contains('@')) {
                "Invalid recipient email address."
            }
            val encodedSubject = Base64.encodeToString(
                cleanSubject.toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP,
            )
            val mime = buildString {
                append("To: ").append(cleanTo).append("\r\n")
                append("Subject: =?UTF-8?B?").append(encodedSubject).append("?=\r\n")
                append("MIME-Version: 1.0\r\n")
                append("Content-Type: text/plain; charset=UTF-8\r\n")
                append("\r\n")
                append(bodyText)
            }
            val rawBase64 = Base64.encodeToString(
                mime.toByteArray(StandardCharsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            val payload = JSONObject().put("raw", rawBase64).toString()
            val req = Request.Builder()
                .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gmail send ${resp.code}: ${extractGoogleError(respBody)}")
                }
            }
        }
    }

    suspend fun fetchUpcomingEvents(
        accessToken: String,
        maxResults: Int = 5,
    ): Result<List<WorkspaceEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            val iso = isoFormatter().format(Date())
            val encodedMin = URLEncoder.encode(iso, "UTF-8")
            val req = Request.Builder()
                .url("https://www.googleapis.com/calendar/v3/calendars/primary/events?timeMin=$encodedMin&maxResults=$maxResults&singleEvents=true&orderBy=startTime")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Calendar API ${resp.code}: ${extractGoogleError(body)}")
                }
                val items = JSONObject(body).optJSONArray("items") ?: return@use emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val startObj = obj.optJSONObject("start")
                        val rawStart = startObj?.optString("dateTime").orEmpty()
                            .ifBlank { startObj?.optString("date").orEmpty() }
                        add(
                            WorkspaceEvent(
                                id = obj.optString("id"),
                                summary = obj.optString("summary").ifBlank { "(Event)" },
                                startText = formatShortDate(rawStart),
                                location = obj.optString("location"),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun createCalendarEvent(
        accessToken: String,
        summary: String,
        description: String,
        startOffsetHours: Int = 1,
        durationMinutes: Int = 60,
    ): Result<WorkspaceEvent> = withContext(Dispatchers.IO) {
        runCatching {
            val startCal = Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, startOffsetHours.coerceIn(0, 720))
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, durationMinutes.coerceIn(15, 480))
            }
            val fmt = isoFormatter()
            val startIso = fmt.format(startCal.time)
            val endIso = fmt.format(endCal.time)
            val tz = TimeZone.getDefault().id

            val payload = JSONObject().apply {
                put("summary", summary.trim().ifBlank { "Nexora Nexi Event" })
                put("description", description.trim())
                put("start", JSONObject().put("dateTime", startIso).put("timeZone", tz))
                put("end", JSONObject().put("dateTime", endIso).put("timeZone", tz))
            }.toString()

            val req = Request.Builder()
                .url("https://www.googleapis.com/calendar/v3/calendars/primary/events")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Calendar create ${resp.code}: ${extractGoogleError(respBody)}")
                }
                val obj = JSONObject(respBody)
                WorkspaceEvent(
                    id = obj.optString("id"),
                    summary = obj.optString("summary").ifBlank { summary },
                    startText = formatShortDate(startIso),
                    location = obj.optString("location"),
                )
            }
        }
    }

    private fun isoFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }

    private fun formatShortDate(raw: String): String {
        if (raw.length <= 10) return raw
        return raw.replace('T', ' ').take(16)
    }

    private fun extractGoogleError(body: String): String {
        return try {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { body.take(140) }
        } catch (_: Exception) {
            body.take(140)
        }
    }
}
