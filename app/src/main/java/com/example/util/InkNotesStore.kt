package com.example.util

import android.content.Context
import com.example.ui.components.InkStroke
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class SavedInkPad(
    val strokes: List<InkStroke> = emptyList(),
    val pageHeightDp: Int = 920
)

/**
 * Atomic, durable local JSON persistence for handwritten ink notes and per-page PDF highlights.
 * Stored inside app `filesDir/ink_notes/` so existing Room data is never disturbed across schema updates.
 */
object InkNotesStore {

    private fun hashKey(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun noteFile(context: Context, key: String): File {
        val dir = File(context.applicationContext.filesDir, "ink_notes")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${hashKey(key)}.json")
    }

    fun loadPad(context: Context, key: String): SavedInkPad {
        return runCatching {
            val file = noteFile(context, key)
            if (!file.exists()) return SavedInkPad()
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val strokes = InkStroke.listFromJsonString(root.optString("strokes"))
            val height = root.optInt("pageHeightDp", 920).coerceIn(600, 12000)
            SavedInkPad(strokes = strokes, pageHeightDp = height)
        }.getOrDefault(SavedInkPad())
    }

    fun savePad(context: Context, key: String, strokes: List<InkStroke>, pageHeightDp: Int) {
        runCatching {
            val file = noteFile(context, key)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val root = JSONObject().apply {
                put("pageHeightDp", pageHeightDp.coerceIn(600, 12000))
                put("strokes", InkStroke.listToJsonString(strokes))
                put("updatedAt", System.currentTimeMillis())
            }
            tmp.writeText(root.toString(), Charsets.UTF_8)
            tmp.renameTo(file)
        }
    }

    fun loadPdfPages(context: Context, pdfKey: String): Map<Int, List<InkStroke>> {
        return runCatching {
            val file = noteFile(context, "pdf::$pdfKey")
            if (!file.exists()) return emptyMap()
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val pagesObj = root.optJSONObject("pages") ?: return emptyMap()
            val out = mutableMapOf<Int, List<InkStroke>>()
            val keys = pagesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val pageIdx = k.toIntOrNull() ?: continue
                val list = InkStroke.listFromJsonString(pagesObj.optString(k))
                if (list.isNotEmpty()) out[pageIdx] = list
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun savePdfPages(context: Context, pdfKey: String, pages: Map<Int, List<InkStroke>>) {
        runCatching {
            val file = noteFile(context, "pdf::$pdfKey")
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val pagesObj = JSONObject()
            pages.forEach { (idx, list) ->
                if (list.isNotEmpty()) {
                    pagesObj.put(idx.toString(), InkStroke.listToJsonString(list))
                }
            }
            val root = JSONObject().apply {
                put("pages", pagesObj)
                put("updatedAt", System.currentTimeMillis())
            }
            tmp.writeText(root.toString(), Charsets.UTF_8)
            tmp.renameTo(file)
        }
    }
}
