package com.okra.lisbondemo.utils

import android.content.Context
import android.content.SharedPreferences
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

/**
 * プリセット画像をassetsからアプリ内部ストレージにコピーするヘルパー
 * Helper to copy preset images from assets to app internal storage
 * 将预设图片从assets复制到应用内部存储的辅助类
 */
object PresetImageHelper {

    private const val PREFS_NAME = "preset_image_prefs"
    private const val KEY_COPIED = "preset_images_copied"
    private const val PRESET_ASSETS_DIR = "preset_images"
    const val PRESET_INTERNAL_DIR = "preset_images"

    /**
     * 初回起動時にプリセット画像をassetsから内部ストレージにコピー
     * Copy preset images from assets to internal storage on first launch
     * 首次启动时将预设图片从assets复制到内部存储
     */
    fun copyPresetImagesIfNeeded(context: Context) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_COPIED, false)) {
            Timber.d("Preset images already copied, skipping")
            return
        }

        try {
            val assetFiles = context.assets.list(PRESET_ASSETS_DIR)
            if (assetFiles.isNullOrEmpty()) {
                Timber.w("No preset images found in assets/$PRESET_ASSETS_DIR")
                return
            }

            val destDir = File(context.filesDir, PRESET_INTERNAL_DIR)
            if (!destDir.exists()) {
                destDir.mkdirs()
            }

            var copyCount = 0
            for (fileName in assetFiles) {
                val destFile = File(destDir, fileName)
                try {
                    context.assets.open("$PRESET_ASSETS_DIR/$fileName").use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    copyCount++
                    Timber.d("Copied preset image: $fileName -> ${destFile.absolutePath}")
                } catch (e: Exception) {
                    Timber.e(e, "Failed to copy preset image: $fileName")
                }
            }

            if (copyCount > 0) {
                prefs.edit().putBoolean(KEY_COPIED, true).apply()
                Timber.d("Successfully copied $copyCount preset images")
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to copy preset images")
        }
    }

    /**
     * プリセット画像ディレクトリを取得
     * Get preset images directory
     * 获取预设图片目录
     */
    fun getPresetImagesDir(context: Context): File {
        return File(context.filesDir, PRESET_INTERNAL_DIR)
    }

    /**
     * プリセット画像一覧を取得
     * Get list of preset image files
     * 获取预设图片文件列表
     */
    fun getPresetImageFiles(context: Context): List<File> {
        val dir = getPresetImagesDir(context)
        if (!dir.exists() || !dir.isDirectory) {
            return emptyList()
        }
        return dir.listFiles()?.filter { file ->
            file.isFile && isImageFile(file.name)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    private fun isImageFile(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                lower.endsWith(".png") || lower.endsWith(".gif") ||
                lower.endsWith(".bmp") || lower.endsWith(".webp")
    }
}
