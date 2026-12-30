package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.example.data.GeneratedMediaAsset
import com.example.data.MediaAspectRatio
import com.example.data.MediaAssetType
import com.example.data.VideoStoryboardScene
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "MediaCreatorEngine"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
private const val IMAGE_GEN_TIMEOUT_MS = 65_000L
private const val MEDIA_DIR_NAME = "generated_media"
private const val MEDIA_INDEX_FILE = "media_index.json"
private const val VIDEO_FPS = 24
private const val SCENE_DURATION_SEC = 2.5f
private const val CROSSFADE_FRAMES = 10

object MediaCreatorEngine {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun mediaDir(context: Context): File =
        File(context.filesDir, MEDIA_DIR_NAME).apply { mkdirs() }

    fun loadAssets(context: Context): List<GeneratedMediaAsset> {
        val indexFile = File(mediaDir(context), MEDIA_INDEX_FILE)
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val filePath = obj.optString("filePath")
                    if (filePath.isBlank() || !File(filePath).exists()) continue
                    add(
                        GeneratedMediaAsset(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            type = MediaAssetType.fromRaw(obj.optString("type")),
                            title = obj.optString("title").ifBlank { "Nexora Nexi Media" },
                            prompt = obj.optString("prompt"),
                            filePath = filePath,
                            mimeType = obj.optString("mimeType").ifBlank { "image/png" },
                            aspectRatio = MediaAspectRatio.fromRaw(obj.optString("aspectRatio")),
                            agentName = obj.optString("agentName").ifBlank { "Nexora Nexi" },
                            durationSec = obj.optInt("durationSec", 0),
                            sceneCount = obj.optInt("sceneCount", 1),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read media index", e)
            emptyList()
        }
    }

    private fun persistAssetsIndex(context: Context, assets: List<GeneratedMediaAsset>) {
        val arr = JSONArray()
        assets.take(40).forEach { asset ->
            arr.put(
                JSONObject()
                    .put("id", asset.id)
                    .put("type", asset.type.raw)
                    .put("title", asset.title)
                    .put("prompt", asset.prompt)
                    .put("filePath", asset.filePath)
                    .put("mimeType", asset.mimeType)
                    .put("aspectRatio", asset.aspectRatio.raw)
                    .put("agentName", asset.agentName)
                    .put("durationSec", asset.durationSec)
                    .put("sceneCount", asset.sceneCount)
                    .put("createdAtMs", asset.createdAtMs)
            )
        }
        File(mediaDir(context), MEDIA_INDEX_FILE).writeText(arr.toString())
    }

    fun deleteAsset(context: Context, assetId: String): List<GeneratedMediaAsset> {
        val current = loadAssets(context)
        val target = current.firstOrNull { it.id == assetId }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
        }
        val remaining = current.filterNot { it.id == assetId }
        persistAssetsIndex(context, remaining)
        return remaining
    }

    private suspend fun synthesizeBitmap(
        prompt: String,
        aspectRatio: MediaAspectRatio,
        agentName: String,
        agentRoleContext: String,
        referenceBitmap: Bitmap? = null,
    ): Bitmap {
        val styledPrompt = buildString {
            append(prompt.trim())
            append(". Framing: ${aspectRatio.promptCue}.")
            if (agentRoleContext.isNotBlank()) {
                append(" Creative direction inspired by $agentName ($agentRoleContext).")
            }
            append(" Crisp high-resolution aesthetic, clean lighting, zero garbled text.")
        }

        val response = try {
            withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                if (referenceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(referenceBitmap)
                            text(styledPrompt)
                        }
                    )
                } else {
                    imageModel.generateContent(styledPrompt)
                }
            }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Image generation timed out after 65s. Please retry.", e)
        } catch (e: QuotaExceededException) {
            throw IllegalStateException("Image quota or billing limit reached. Check Firebase Blaze plan.", e)
        } catch (e: CancellationException) {
            throw e
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by Gemini ($IMAGE_MODEL_NAME).")
    }

    suspend fun generateImageAsset(
        context: Context,
        title: String,
        prompt: String,
        aspectRatio: MediaAspectRatio,
        agentName: String,
        agentRoleContext: String,
        referenceBitmap: Bitmap? = null,
        onProgress: (String, Float) -> Unit = { _, _ -> },
    ): GeneratedMediaAsset = withContext(Dispatchers.IO) {
        onProgress("Synthesizing image…", 0.35f)
        val bitmap = synthesizeBitmap(
            prompt = prompt,
            aspectRatio = aspectRatio,
            agentName = agentName,
            agentRoleContext = agentRoleContext,
            referenceBitmap = referenceBitmap,
        )
        onProgress("Saving PNG…", 0.85f)
        val cropped = cropBitmapToAspect(bitmap, aspectRatio.videoWidth, aspectRatio.videoHeight)
        val id = UUID.randomUUID().toString()
        val outFile = File(mediaDir(context), "img_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        if (cropped !== bitmap) cropped.recycle()

        val asset = GeneratedMediaAsset(
            id = id,
            type = MediaAssetType.IMAGE,
            title = title.trim().ifBlank { prompt.trim().take(48) },
            prompt = prompt.trim(),
            filePath = outFile.absolutePath,
            mimeType = "image/png",
            aspectRatio = aspectRatio,
            agentName = agentName.ifBlank { "Nexora Nexi" },
            durationSec = 0,
            sceneCount = 1,
            createdAtMs = System.currentTimeMillis(),
        )
        val updated = listOf(asset) + loadAssets(context)
        persistAssetsIndex(context, updated)
        onProgress("Done", 1f)
        asset
    }

    suspend fun generateVideoReelAsset(
        context: Context,
        title: String,
        prompt: String,
        scenes: List<VideoStoryboardScene>,
        aspectRatio: MediaAspectRatio,
        agentName: String,
        agentRoleContext: String,
        referenceBitmap: Bitmap? = null,
        onProgress: (String, Float) -> Unit = { _, _ -> },
    ): GeneratedMediaAsset = withContext(Dispatchers.IO) {
        val safeScenes = scenes.take(3).ifEmpty {
            listOf(
                VideoStoryboardScene(prompt, title.take(40)),
                VideoStoryboardScene("$prompt, dynamic close-up detail shot", ""),
                VideoStoryboardScene("$prompt, dramatic finale wide shot", ""),
            )
        }

        val sceneBitmaps = mutableListOf<Bitmap>()
        try {
            safeScenes.forEachIndexed { idx, scene ->
                val stepProgress = 0.15f + (idx.toFloat() / safeScenes.size) * 0.55f
                onProgress("Scene ${idx + 1}/${safeScenes.size}…", stepProgress)
                val rawBitmap = synthesizeBitmap(
                    prompt = scene.visualPrompt,
                    aspectRatio = aspectRatio,
                    agentName = agentName,
                    agentRoleContext = agentRoleContext,
                    referenceBitmap = if (idx == 0) referenceBitmap else null,
                )
                val fitted = cropBitmapToAspect(rawBitmap, aspectRatio.videoWidth, aspectRatio.videoHeight)
                if (fitted !== rawBitmap) rawBitmap.recycle()
                sceneBitmaps.add(fitted)
            }

            onProgress("Encoding MP4…", 0.78f)
            val id = UUID.randomUUID().toString()
            val outFile = File(mediaDir(context), "reel_${System.currentTimeMillis()}.mp4")
            encodeSlideshowMp4(
                scenes = safeScenes,
                bitmaps = sceneBitmaps,
                width = aspectRatio.videoWidth,
                height = aspectRatio.videoHeight,
                outputFile = outFile,
                onEncodeProgress = { frac ->
                    onProgress("Encoding MP4…", 0.78f + frac * 0.2f)
                }
            )

            val durationSec = ((safeScenes.size * SCENE_DURATION_SEC) + 0.5f).toInt().coerceAtLeast(3)
            val asset = GeneratedMediaAsset(
                id = id,
                type = MediaAssetType.VIDEO,
                title = title.trim().ifBlank { prompt.trim().take(48) },
                prompt = prompt.trim(),
                filePath = outFile.absolutePath,
                mimeType = "video/mp4",
                aspectRatio = aspectRatio,
                agentName = agentName.ifBlank { "Nexora Nexi" },
                durationSec = durationSec,
                sceneCount = safeScenes.size,
                createdAtMs = System.currentTimeMillis(),
            )
            val updated = listOf(asset) + loadAssets(context)
            persistAssetsIndex(context, updated)
            onProgress("Done", 1f)
            asset
        } finally {
            sceneBitmaps.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun cropBitmapToAspect(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val srcRatio = source.width.toFloat() / source.height.coerceAtLeast(1)
        val dstRatio = targetWidth.toFloat() / targetHeight.coerceAtLeast(1)
        val cropRect = if (srcRatio > dstRatio) {
            val newW = (source.height * dstRatio).toInt().coerceIn(1, source.width)
            val left = (source.width - newW) / 2
            Rect(left, 0, left + newW, source.height)
        } else {
            val newH = (source.width / dstRatio).toInt().coerceIn(1, source.height)
            val top = (source.height - newH) / 2
            Rect(0, top, source.width, top + newH)
        }
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, cropRect, Rect(0, 0, targetWidth, targetHeight), paint)
        return out
    }

    private fun encodeSlideshowMp4(
        scenes: List<VideoStoryboardScene>,
        bitmaps: List<Bitmap>,
        width: Int,
        height: Int,
        outputFile: File,
        onEncodeProgress: (Float) -> Unit,
    ) {
        val framesPerScene = (VIDEO_FPS * SCENE_DURATION_SEC).toInt().coerceAtLeast(36)
        val totalFrames = bitmaps.size * framesPerScene
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 1_800_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var inputSurface: android.view.Surface? = null

        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                height * 0.72f,
                0f,
                height.toFloat(),
                Color.TRANSPARENT,
                Color.argb(200, 6, 8, 22),
                Shader.TileMode.CLAMP,
            )
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 14, 18, 42)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(190, 6, 229, 212)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (width * 0.044f).coerceIn(20f, 32f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                encoder.signalEndOfInputStream()
            }
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val activeMuxer = muxer ?: throw IllegalStateException("Muxer not created")
                    if (!muxerStarted) {
                        trackIndex = activeMuxer.addTrack(encoder.outputFormat)
                        activeMuxer.start()
                        muxerStarted = true
                    }
                } else if (outIndex >= 0) {
                    val encodedData = encoder.getOutputBuffer(outIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer?.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val surface = inputSurface!!
            for (frameIdx in 0 until totalFrames) {
                val sceneIdx = (frameIdx / framesPerScene).coerceAtMost(bitmaps.lastIndex)
                val localFrame = frameIdx % framesPerScene
                val sceneProgress = localFrame.toFloat() / framesPerScene.coerceAtLeast(1)
                val bmp = bitmaps[sceneIdx]
                val nextBmp = bitmaps.getOrNull(sceneIdx + 1)
                val caption = scenes.getOrNull(sceneIdx)?.caption.orEmpty().trim()

                val canvas = try {
                    surface.lockHardwareCanvas()
                } catch (_: Throwable) {
                    surface.lockCanvas(null)
                }
                try {
                    canvas.drawColor(Color.rgb(6, 7, 26))

                    // Smooth Ken Burns zoom + pan
                    val zoom = if (sceneIdx % 2 == 0) 1.0f + 0.10f * sceneProgress else 1.10f - 0.10f * sceneProgress
                    val panX = if (sceneIdx % 2 == 0) -0.025f * width * sceneProgress else 0.025f * width * (1f - sceneProgress)
                    val drawW = width * zoom
                    val drawH = height * zoom
                    val left = (width - drawW) / 2f + panX
                    val top = (height - drawH) / 2f
                    bmpPaint.alpha = 255
                    canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), bmpPaint)

                    // Smooth crossfade to next scene near the end of current scene
                    val fadeStart = framesPerScene - CROSSFADE_FRAMES
                    if (nextBmp != null && localFrame >= fadeStart) {
                        val alphaFrac = ((localFrame - fadeStart + 1).toFloat() / CROSSFADE_FRAMES).coerceIn(0f, 1f)
                        bmpPaint.alpha = (alphaFrac * 255).toInt()
                        canvas.drawBitmap(nextBmp, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), bmpPaint)
                        bmpPaint.alpha = 255
                    }

                    // Bottom gradient + crisp caption pill
                    canvas.drawRect(0f, height * 0.72f, width.toFloat(), height.toFloat(), overlayPaint)
                    if (caption.isNotBlank()) {
                        val clipped = caption.take(38)
                        val textWidth = textPaint.measureText(clipped)
                        val pillW = (textWidth + 44f).coerceAtMost(width * 0.90f)
                        val pillH = textPaint.textSize + 28f
                        val cx = width / 2f
                        val pillBottom = height - (height * 0.07f)
                        val pillRect = RectF(cx - pillW / 2f, pillBottom - pillH, cx + pillW / 2f, pillBottom)
                        canvas.drawRoundRect(pillRect, 24f, 24f, pillPaint)
                        canvas.drawRoundRect(pillRect, 24f, 24f, borderPaint)
                        val textY = pillRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                        canvas.drawText(clipped, cx, textY, textPaint)
                    }
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
                if (frameIdx % 12 == 0) {
                    onEncodeProgress(frameIdx.toFloat() / totalFrames.coerceAtLeast(1))
                }
            }

            drainEncoder(endOfStream = true)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }
}
