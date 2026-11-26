package com.example.utils

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.View
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class CapturedSkyPhoto(
    val uri: Uri,
    val displayName: String
)

object SkySnapshotCapturer {

    fun Context.findActivity(): Activity? {
        var current = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    suspend fun captureAndSaveSkyDisplay(
        context: Context,
        rootView: View,
        captureRectInWindow: android.graphics.RectF?
    ): Result<CapturedSkyPhoto> {
        val activity = context.findActivity()
        val rect = computeTargetRect(rootView, captureRectInWindow)
        if (rect.width() <= 0 || rect.height() <= 0) {
            return Result.failure(IllegalStateException("Display bounds not ready yet."))
        }

        val bitmap = captureRectBitmap(activity, rootView, rect)
            ?: return Result.failure(IllegalStateException("Unable to capture display frame."))

        return withContext(Dispatchers.IO) {
            saveBitmapToGallery(context, bitmap)
        }
    }

    private fun computeTargetRect(
        rootView: View,
        boundsF: android.graphics.RectF?
    ): Rect {
        return if (boundsF != null && boundsF.width() > 4f && boundsF.height() > 4f) {
            Rect(
                boundsF.left.roundToInt().coerceAtLeast(0),
                boundsF.top.roundToInt().coerceAtLeast(0),
                boundsF.right.roundToInt().coerceAtMost(rootView.width.coerceAtLeast(boundsF.right.roundToInt())),
                boundsF.bottom.roundToInt().coerceAtMost(rootView.height.coerceAtLeast(boundsF.bottom.roundToInt()))
            )
        } else {
            val loc = IntArray(2)
            rootView.getLocationInWindow(loc)
            Rect(loc[0], loc[1], loc[0] + rootView.width, loc[1] + rootView.height)
        }
    }

    private suspend fun captureRectBitmap(
        activity: Activity?,
        rootView: View,
        rect: Rect
    ): Bitmap? {
        val width = rect.width().coerceAtLeast(1)
        val height = rect.height().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val copied = suspendCancellableCoroutine<Boolean> { cont ->
                try {
                    PixelCopy.request(
                        activity.window,
                        rect,
                        bitmap,
                        { copyResult ->
                            cont.resume(copyResult == PixelCopy.SUCCESS)
                        },
                        Handler(Looper.getMainLooper())
                    )
                } catch (_: Exception) {
                    cont.resume(false)
                }
            }
            if (copied) return bitmap
        }

        // Software fallback for API 24-25 or if PixelCopy isn't supported
        return try {
            val fullBitmap = Bitmap.createBitmap(
                rootView.width.coerceAtLeast(1),
                rootView.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(fullBitmap)
            rootView.draw(canvas)
            val safeLeft = rect.left.coerceIn(0, (fullBitmap.width - 1).coerceAtLeast(0))
            val safeTop = rect.top.coerceIn(0, (fullBitmap.height - 1).coerceAtLeast(0))
            val safeW = rect.width().coerceAtMost(fullBitmap.width - safeLeft).coerceAtLeast(1)
            val safeH = rect.height().coerceAtMost(fullBitmap.height - safeTop).coerceAtLeast(1)
            val cropped = Bitmap.createBitmap(fullBitmap, safeLeft, safeTop, safeW, safeH)
            if (cropped !== fullBitmap) fullBitmap.recycle()
            cropped
        } catch (_: Exception) {
            null
        }
    }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Result<CapturedSkyPhoto> {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "AetherSky_$timestamp.png"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AetherSky")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("MediaStore insert failed."))

                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        return Result.failure(IllegalStateException("Bitmap compression failed."))
                    }
                } ?: return Result.failure(IllegalStateException("Could not open output stream."))

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success(CapturedSkyPhoto(uri = uri, displayName = filename))
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "AetherSky"
                ).apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                Result.success(CapturedSkyPhoto(uri = uri, displayName = filename))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap.recycle()
        }
    }
}
