package com.example.nusantarawear_new1.utils

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.DragEvent
import android.view.View
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ImagePickerHelper {

    fun createCameraImageUri(context: Context): Uri? {
        return try {
            val dir = File(context.cacheDir, "camera_photos").apply {
                if (!exists()) mkdirs()
            }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmapToCacheUri(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val dir = File(context.cacheDir, "camera_photos").apply {
                if (!exists()) mkdirs()
            }
            val file = File(dir, "bitmap_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    fun setupDragAndDrop(
        activity: Activity,
        targetView: View,
        onUriDropped: (Uri) -> Unit
    ) {
        targetView.setOnDragListener { view, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> {
                    true
                }
                DragEvent.ACTION_DRAG_ENTERED -> {
                    view.alpha = 0.75f
                    view.scaleX = 0.98f
                    view.scaleY = 0.98f
                    true
                }
                DragEvent.ACTION_DRAG_EXITED,
                DragEvent.ACTION_DRAG_ENDED -> {
                    view.alpha = 1.0f
                    view.scaleX = 1.0f
                    view.scaleY = 1.0f
                    true
                }
                DragEvent.ACTION_DROP -> {
                    view.alpha = 1.0f
                    view.scaleX = 1.0f
                    view.scaleY = 1.0f
                    try {
                        ActivityCompat.requestDragAndDropPermissions(activity, event)
                    } catch (_: Exception) {
                    }
                    val clipData = event.clipData
                    if (clipData != null && clipData.itemCount > 0) {
                        val item = clipData.getItemAt(0)
                        val droppedUri = item.uri ?: item.text?.toString()?.trim()?.let { text ->
                            if (text.startsWith("http://") || text.startsWith("https://") || text.startsWith("content://") || text.startsWith("file://")) {
                                Uri.parse(text)
                            } else {
                                null
                            }
                        }
                        if (droppedUri != null) {
                            onUriDropped(droppedUri)
                            return@setOnDragListener true
                        }
                    }
                    false
                }
                else -> true
            }
        }
    }

    fun findLatestDownloadedImageUri(context: Context, minTimestampMillis: Long = 0L): Uri? {
        // 1. Cek MediaStore Images terlebih dahulu
        try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.DATE_MODIFIED
            )
            val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val modCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                    val id = cursor.getLong(idCol)
                    val modifiedMillis = cursor.getLong(modCol) * 1000L
                    if (minTimestampMillis <= 0L || modifiedMillis >= minTimestampMillis) {
                        return ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 2. Cek MediaStore Downloads (Android Q+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.MIME_TYPE,
                    MediaStore.Downloads.DATE_MODIFIED
                )
                val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                        val mime = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)).orEmpty()
                        val modifiedMillis = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)) * 1000L
                        if (mime.startsWith("image/") && (minTimestampMillis <= 0L || modifiedMillis >= minTimestampMillis)) {
                            return ContentUris.withAppendedId(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                id
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 3. Cek folder Download publik secara langsung (tempat Emulator menyimpan file Drag & Drop)
        try {
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (downloadDir != null && downloadDir.exists() && downloadDir.isDirectory) {
                val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "bmp")
                val latestFile = downloadDir.listFiles()
                    ?.filter { file ->
                        file.isFile &&
                            file.extension.lowercase() in imageExtensions &&
                            (minTimestampMillis <= 0L || file.lastModified() >= minTimestampMillis)
                    }
                    ?.maxByOrNull { it.lastModified() }

                if (latestFile != null && latestFile.canRead()) {
                    return FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        latestFile
                    )
                }
            }
        } catch (_: Exception) {
        }

        return null
    }

    class EmulatorDropWatcher(
        private val context: Context,
        private val onNewImageDetected: (Uri) -> Unit
    ) {
        private val handler = Handler(Looper.getMainLooper())
        private var watchStartTime = System.currentTimeMillis()
        private var lastDetectedUriString: String? = null
        private var isWatching = false

        private val mediaObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                checkForNewlyDroppedImage()
            }
        }

        private val pollRunnable = object : Runnable {
            override fun run() {
                if (!isWatching) return
                checkForNewlyDroppedImage()
                handler.postDelayed(this, 1500L)
            }
        }

        fun start() {
            if (isWatching) return
            isWatching = true
            watchStartTime = System.currentTimeMillis() - 2000L
            try {
                context.contentResolver.registerContentObserver(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    true,
                    mediaObserver
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.registerContentObserver(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        true,
                        mediaObserver
                    )
                }
            } catch (_: Exception) {
            }
            handler.postDelayed(pollRunnable, 1500L)
        }

        fun stop() {
            if (!isWatching) return
            isWatching = false
            handler.removeCallbacks(pollRunnable)
            try {
                context.contentResolver.unregisterContentObserver(mediaObserver)
            } catch (_: Exception) {
            }
        }

        private fun checkForNewlyDroppedImage() {
            val uri = findLatestDownloadedImageUri(context, watchStartTime) ?: return
            val uriStr = uri.toString()
            if (uriStr != lastDetectedUriString) {
                lastDetectedUriString = uriStr
                watchStartTime = System.currentTimeMillis()
                onNewImageDetected(uri)
            }
        }
    }
}

