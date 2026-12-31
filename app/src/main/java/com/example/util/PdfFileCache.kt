package com.example.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads remote PDFs (including Google Drive share links with confirm tokens)
 * into app cache so native Android PdfRenderer can display real scrollable pages
 * with page-anchored highlights.
 */
object PdfFileCache {

    private const val MAX_BYTES = 60L * 1024L * 1024L // 60 MB safety cap

    private fun hashUrl(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(28)
    }

    suspend fun fetchPdfFile(context: Context, rawUrl: String): File? = withContext(Dispatchers.IO) {
        val urlStr = rawUrl.trim()
        if (urlStr.isBlank()) return@withContext null
        val dir = File(context.applicationContext.cacheDir, "pdf_cache").apply { mkdirs() }
        val target = File(dir, "${hashUrl(urlStr)}.pdf")
        if (target.exists() && isValidPdfFile(target)) {
            return@withContext target
        }

        val candidates = buildList {
            val driveId = GoogleDriveUtils.extractDriveFileId(urlStr)
            if (driveId != null) {
                add("https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t")
                add("https://drive.google.com/uc?export=download&id=$driveId")
            }
            add(urlStr)
        }.distinct()

        for (candidate in candidates) {
            val downloaded = downloadTo(candidate, target)
            if (downloaded && isValidPdfFile(target)) {
                return@withContext target
            }
            runCatching { target.delete() }
        }
        null
    }

    private fun downloadTo(urlString: String, target: File): Boolean {
        return runCatching {
            var currentUrl = urlString
            var redirects = 0
            while (redirects < 6) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android) SuperRAS/1.0")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) return false
                    currentUrl = loc
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    return false
                }
                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    // Check if Drive returned a confirm link inside HTML
                    val html = conn.inputStream.bufferedReader().use { it.readText().take(24_000) }
                    conn.disconnect()
                    val confirmMatch = Regex("""confirm=([a-zA-Z0-9_-]+)""").find(html)
                    val uuidMatch = Regex("""name="uuid"\s+value="([^"]+)"""").find(html)
                    val driveId = GoogleDriveUtils.extractDriveFileId(currentUrl)
                        ?: GoogleDriveUtils.extractDriveFileId(urlString)
                    if (driveId != null && (confirmMatch != null || uuidMatch != null)) {
                        val confirm = confirmMatch?.groupValues?.get(1) ?: "t"
                        val uuidPart = uuidMatch?.groupValues?.get(1)?.let { "&uuid=$it" }.orEmpty()
                        currentUrl = "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=$confirm$uuidPart"
                        redirects++
                        continue
                    }
                    return false
                }
                val tmp = File(target.parentFile, "${target.name}.part")
                var total = 0L
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            total += r
                            if (total > MAX_BYTES) {
                                conn.disconnect()
                                tmp.delete()
                                return false
                            }
                            output.write(buf, 0, r)
                        }
                    }
                }
                conn.disconnect()
                return tmp.renameTo(target)
            }
            false
        }.getOrDefault(false)
    }

    private fun isValidPdfFile(file: File): Boolean {
        if (!file.exists() || file.length() < 64L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(5)
                val read = stream.read(header)
                read >= 4 && String(header, 0, read, Charsets.US_ASCII).startsWith("%PDF")
            }
        }.getOrDefault(false)
    }
}
