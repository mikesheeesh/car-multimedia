package com.carmultimedia.app

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Αρχεία dashcam:
 *   .../Android/data/com.carmultimedia.app/files/Movies/Dashcam/         (κανονικές, σβήνονται κυκλικά)
 *   .../Android/data/com.carmultimedia.app/files/Movies/Dashcam/Locked/  (κλειδωμένες, δεν σβήνονται)
 */
object DashcamStorage {
    private const val RESERVE_BYTES = 300L * 1024L * 1024L
    private val nameFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    private val displayFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)

    fun baseDir(c: Context): File {
        val dirs = c.getExternalFilesDirs(Environment.DIRECTORY_MOVIES).toList()
        val sd = if (Prefs.useSdCard(c)) {
            dirs.drop(1).firstOrNull { it != null && Environment.getExternalStorageState(it) == Environment.MEDIA_MOUNTED }
        } else null
        val root = sd ?: dirs.firstOrNull() ?: File(c.filesDir, "Movies")
        return File(root, "Dashcam").apply { mkdirs() }
    }

    fun isOnSdCard(c: Context): Boolean {
        val primary = c.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return false
        return !baseDir(c).absolutePath.startsWith(primary.absolutePath)
    }

    fun lockedDir(c: Context): File = File(baseDir(c), "Locked").apply { mkdirs() }

    fun newSegmentFile(c: Context): File {
        val dir = baseDir(c)
        var f = File(dir, "DC_${nameFormat.format(Date())}.mp4")
        var n = 1
        while (f.exists()) f = File(dir, "DC_${nameFormat.format(Date())}_${n++}.mp4")
        return f
    }

    fun normalFiles(c: Context): List<File> = videos(baseDir(c))
    fun lockedFiles(c: Context): List<File> = videos(lockedDir(c))

    private fun videos(dir: File): List<File> =
        dir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp4") }?.sortedBy { it.lastModified() } ?: emptyList()

    fun isLocked(c: Context, f: File) = f.parentFile?.absolutePath == lockedDir(c).absolutePath

    fun lock(c: Context, f: File): Boolean {
        if (isLocked(c, f)) return true
        return f.renameTo(File(lockedDir(c), f.name))
    }

    fun unlock(c: Context, f: File): Boolean {
        if (!isLocked(c, f)) return true
        return f.renameTo(File(baseDir(c), f.name))
    }

    /** Σβήνει τις παλαιότερες κανονικές εγγραφές ώστε να χωράει το επόμενο αρχείο. */
    fun enforceLimit(c: Context) {
        val dir = baseDir(c)
        val bitrate = if (Prefs.quality(c) == "1080") 8_000_000L else 4_000_000L
        val nextSegment = bitrate / 8 * 60 * Prefs.segmentMinutes(c)
        val limit = (Prefs.maxStorageBytes(c) - nextSegment).coerceAtLeast(nextSegment)
        val files = normalFiles(c).toMutableList()
        var total = files.sumOf { it.length() }
        while (files.isNotEmpty() && (total > limit || dir.usableSpace < RESERVE_BYTES + nextSegment)) {
            val oldest = files.removeAt(0)
            total -= oldest.length()
            oldest.delete()
        }
    }

    fun displayName(f: File): String = try {
        val stamp = f.name.removePrefix("DC_").removeSuffix(".mp4").take(15)
        displayFormat.format(nameFormat.parse(stamp)!!)
    } catch (e: Exception) {
        f.name
    }
}
