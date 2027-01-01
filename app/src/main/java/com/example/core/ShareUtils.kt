package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

private const val PREFS_MEETING_LINKS = "syncmuse_meeting_links"

object LegalLinks {
    const val HOME_URL = "https://silentghostexe1.github.io/Nexora-Nexi-/"
    const val PRIVACY_URL = "https://silentghostexe1.github.io/Nexora-Nexi-/privacy.html"
    const val TERMS_URL = "https://silentghostexe1.github.io/Nexora-Nexi-/terms.html"
    const val DELETE_ACCOUNT_URL = "https://silentghostexe1.github.io/Nexora-Nexi-/delete-account.html"
}

object ShareUtils {
    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun getFileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareText(context: Context, subject: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, subject)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.e("ShareUtils", "Failed to launch share sheet", e)
        }
    }

    /**
     * Shares a Photo Picker or FileProvider media URI (image or MP4 video) together with caption text
     * to a target app package (e.g. Instagram, Facebook, WhatsApp, X) or the Android share sheet.
     */
    fun shareMediaWithApp(
        context: Context,
        packageName: String?,
        mimeType: String,
        mediaUri: Uri,
        captionText: String,
        chooserTitle: String,
    ): Boolean {
        if (captionText.isNotBlank()) {
            copyToClipboard(context, chooserTitle.ifBlank { "Nexora Nexi" }, captionText)
        }
        val safeMime = mimeType.ifBlank { "image/*" }
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = safeMime
            putExtra(Intent.EXTRA_STREAM, mediaUri)
            if (captionText.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, captionText)
                putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            }
            clipData = ClipData.newRawUri(chooserTitle, mediaUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!packageName.isNullOrBlank()) {
            val targeted = Intent(baseIntent).apply { setPackage(packageName) }
            try {
                context.startActivity(targeted)
                return true
            } catch (e: Exception) {
                Log.w("ShareUtils", "Target app $packageName unavailable for media share; falling back to chooser", e)
            }
        }
        val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e("ShareUtils", "Failed to share media", e)
            false
        }
    }

    /**
     * Resolves a local file path or content:// URI into a shareable Uri (FileProvider for local files).
     */
    fun resolveShareableUri(context: Context, pathOrUri: String): Uri? {
        if (pathOrUri.isBlank()) return null
        return try {
            if (pathOrUri.startsWith("content://", ignoreCase = true)) {
                Uri.parse(pathOrUri)
            } else {
                val file = if (pathOrUri.startsWith("file://", ignoreCase = true)) {
                    File(Uri.parse(pathOrUri).path.orEmpty())
                } else {
                    File(pathOrUri)
                }
                if (file.exists()) getFileProviderUri(context, file) else null
            }
        } catch (e: Exception) {
            Log.w("ShareUtils", "Could not resolve shareable URI", e)
            null
        }
    }

    /**
     * Safely decodes a downsampled Bitmap from a content:// Photo Picker URI or local file path.
     */
    fun decodeSampledBitmap(context: Context, pathOrUri: String, maxDimensionPx: Int = 1024): Bitmap? {
        if (pathOrUri.isBlank()) return null
        return try {
            val uri = if (pathOrUri.startsWith("content://", ignoreCase = true) ||
                pathOrUri.startsWith("file://", ignoreCase = true)
            ) {
                Uri.parse(pathOrUri)
            } else {
                Uri.fromFile(File(pathOrUri))
            }
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var inSampleSize = 1
            val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxSide / inSampleSize > maxDimensionPx) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w("ShareUtils", "Failed to decode bitmap", e)
            null
        }
    }

    fun normalizeHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val uri = Uri.parse(candidate)
            val scheme = uri.scheme?.lowercase()
            if (scheme == "https" && !uri.host.isNullOrBlank() && uri.host!!.contains('.')) {
                uri.toString()
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun openSafeUrl(context: Context, rawUrl: String): Boolean {
        val safeUrl = normalizeHttpsUrl(rawUrl) ?: return false
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(viewIntent)
            true
        } catch (e: Exception) {
            Log.e("ShareUtils", "No browser available to open meeting URL", e)
            false
        }
    }

    fun openGoogleMeet(context: Context): Boolean =
        openSafeUrl(context, "https://meet.google.com/new")

    fun openWhereby(context: Context): Boolean =
        openSafeUrl(context, "https://whereby.com/")

    fun saveMeetingLink(context: Context, meetingId: String, url: String) {
        context.getSharedPreferences(PREFS_MEETING_LINKS, Context.MODE_PRIVATE)
            .edit()
            .putString(meetingId, url.trim())
            .apply()
    }

    fun loadMeetingLink(context: Context, meetingId: String): String =
        context.getSharedPreferences(PREFS_MEETING_LINKS, Context.MODE_PRIVATE)
            .getString(meetingId, "")
            .orEmpty()

    fun openEmailDraft(context: Context, to: String, subject: String, body: String): Boolean {
        val mailUri = Uri.parse("mailto:${Uri.encode(to.trim())}")
        val intent = Intent(Intent.ACTION_SENDTO, mailUri).apply {
            putExtra(Intent.EXTRA_EMAIL, if (to.isNotBlank()) arrayOf(to.trim()) else emptyArray())
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("ShareUtils", "No email app for SENDTO; falling back to share", e)
            shareText(context, subject.ifBlank { "Nexora Nexi" }, body)
            true
        }
    }

    fun openCalendarEventDraft(
        context: Context,
        title: String,
        description: String,
        startOffsetHours: Int = 1,
        durationMinutes: Int = 60,
    ): Boolean {
        val safeOffsetHours = startOffsetHours.coerceAtLeast(0)
        val safeDurationMinutes = durationMinutes.coerceAtLeast(15)
        val startMillis = System.currentTimeMillis() + safeOffsetHours * 3_600_000L
        val endMillis = startMillis + safeDurationMinutes * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Nexora Nexi" })
            if (description.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, description)
            }
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("ShareUtils", "No calendar app for ACTION_INSERT; falling back to share", e)
            shareText(context, title.ifBlank { "Nexora Nexi" }, description)
            true
        }
    }

    fun openSmsDraft(context: Context, recipient: String, body: String): Boolean {
        val safeNumber = recipient.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$safeNumber")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("ShareUtils", "No SMS app available", e)
            shareText(context, "SMS", body)
            true
        }
    }

    fun openWhatsAppDraft(context: Context, text: String): Boolean {
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directIntent)
            true
        } catch (_: Exception) {
            val encoded = Uri.encode(text)
            openSafeUrl(context, "https://api.whatsapp.com/send?text=$encoded")
        }
    }

    fun openXPostDraft(context: Context, text: String): Boolean {
        val encoded = Uri.encode(text)
        return openSafeUrl(context, "https://twitter.com/intent/tweet?text=$encoded")
    }

    fun openFacebookShare(context: Context, text: String): Boolean {
        copyToClipboard(context, "Facebook", text)
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.facebook.katana")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directIntent)
            true
        } catch (_: Exception) {
            shareText(context, "Facebook", text)
            true
        }
    }

    fun openInstagramShare(context: Context, text: String): Boolean {
        copyToClipboard(context, "Instagram", text)
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.instagram.android")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directIntent)
            true
        } catch (_: Exception) {
            shareText(context, "Instagram", text)
            true
        }
    }

    fun openBufferPublish(context: Context, text: String): Boolean {
        copyToClipboard(context, "Buffer", text)
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("org.buffer.android")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directIntent)
            true
        } catch (_: Exception) {
            openSafeUrl(context, "https://publish.buffer.com")
        }
    }
}
