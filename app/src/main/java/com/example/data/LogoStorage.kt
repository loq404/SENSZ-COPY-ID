package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

class LogoStorage(private val context: Context) {

    private val logoFile: File
        get() = File(context.filesDir, "sensz_custom_logo.png")

    fun hasCustomLogo(): Boolean = logoFile.exists() && logoFile.length() > 0L

    suspend fun saveLogoFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext false

            val square = cropCenterSquare(decoded, 256)
            FileOutputStream(logoFile).use { out ->
                square.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (square != decoded) {
                decoded.recycle()
            }
            square.recycle()
            true
        }.getOrDefault(false)
    }

    suspend fun clearCustomLogo(): Boolean = withContext(Dispatchers.IO) {
        if (logoFile.exists()) logoFile.delete() else true
    }

    fun loadLogoBitmap(): Bitmap? {
        return if (hasCustomLogo()) {
            runCatching { BitmapFactory.decodeFile(logoFile.absolutePath) }.getOrNull()
        } else {
            runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.img_sensz_logo) }.getOrNull()
        }
    }

    fun loadCircularLogoBitmap(targetSizePx: Int = 192): Bitmap? {
        val raw = loadLogoBitmap() ?: return null
        val square = cropCenterSquare(raw, targetSizePx)
        val output = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = targetSizePx / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        if (square != raw) square.recycle()
        raw.recycle()
        return output
    }

    private fun cropCenterSquare(src: Bitmap, targetSize: Int): Bitmap {
        val size = min(src.width, src.height)
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        val cropped = Bitmap.createBitmap(src, x, y, size, size)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped != src && cropped != scaled) {
            cropped.recycle()
        }
        return scaled
    }
}
