package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.GameIdEntity

object IdParser {
    private val TOKEN_DELIMITER = Regex("[\\s|,;]+")

    val NEON_PALETTE_HEX = listOf(
        "#00E5FF", // Electric Cyan
        "#00FF88", // Neon Emerald
        "#FFD600", // Solar Amber
        "#FF9100", // Blaze Orange
        "#FF4081", // Cyber Rose
        "#B388FF"  // Hyper Violet
    )

    val NEON_PALETTE_NAMES = listOf(
        "Cyan",
        "Mint",
        "Amber",
        "Orange",
        "Rose",
        "Violet"
    )

    val NEON_PALETTE_ARGB: List<Int> = listOf(
        0xFF00E5FF.toInt(),
        0xFF00FF88.toInt(),
        0xFFFFD600.toInt(),
        0xFFFF9100.toInt(),
        0xFFFF4081.toInt(),
        0xFFB388FF.toInt()
    )

    fun parseLines(rawContent: String): List<String> {
        return rawContent
            .replace("\uFEFF", "")
            .split(Regex("\\r?\\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /**
     * Replicates script behavior:
     * var id = daftar[pos].split(/[\s|,;]+/)[0];
     */
    fun extractId(rawLine: String): String {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.split(TOKEN_DELIMITER).firstOrNull().orEmpty().trim()
    }

    fun extractLabel(rawLine: String): String {
        val trimmed = rawLine.trim()
        val id = extractId(trimmed)
        if (id.isEmpty() || trimmed.length <= id.length) return ""
        return trimmed
            .substring(id.length)
            .trimStart(' ', '\t', '|', ',', ';', '-')
            .trim()
    }

    /**
     * Replicates script search & jump logic:
     * - "#n" jumps to 1-based position n
     * - otherwise case-insensitive substring match against the full entry text
     */
    fun findMatchIndex(entries: List<GameIdEntity>, rawQuery: String): Int {
        val query = rawQuery.trim()
        if (query.isEmpty() || entries.isEmpty()) return -1
        return if (query.startsWith("#")) {
            val index = query.substring(1).trim().toIntOrNull()?.minus(1) ?: -1
            if (index in entries.indices) index else -1
        } else {
            val lower = query.lowercase()
            entries.indexOfFirst { it.rawText.lowercase().contains(lower) }
        }
    }

    fun wrapIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        val mod = index % size
        return if (mod < 0) mod + size else mod
    }

    fun clampIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return index.coerceIn(0, size - 1)
    }

    fun textToCopy(rawLine: String, idOnly: Boolean): String {
        return if (idOnly) extractId(rawLine) else rawLine.trim()
    }

    fun copyToClipboard(context: Context, text: String, label: String = "SENSZ Game ID") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    @Suppress("DEPRECATION")
    fun triggerCopyHaptic(context: Context) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(28L)
            }
        }
    }
}
