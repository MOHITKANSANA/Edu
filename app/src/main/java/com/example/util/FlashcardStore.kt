package com.example.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class StudyFlashcard(
    val id: String,
    val subject: String,
    val front: String,
    val back: String,
    val intervalDays: Int = 1,
    val dueAtMillis: Long = 0L,
    val masteredCount: Int = 0
)

/**
 * Atomic JSON spaced-repetition store for Swipe Flashcards and recent Global Search queries.
 * Kept isolated from Room so existing tables are never wiped.
 */
object FlashcardStore {

    private fun file(context: Context, name: String): File {
        val dir = File(context.applicationContext.filesDir, "royal_extras")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, name)
    }

    fun seedCards(): List<StudyFlashcard> = listOf(
        StudyFlashcard("fc_1", "Art & Culture", "Which Rajput ruler built Kumbhalgarh Fort & the Great Wall of India?", "Rana Kumbha (15th century, Mewar). 36 km wall — 2nd longest after Great Wall of China."),
        StudyFlashcard("fc_2", "History", "When and where was the Battle of Haldighati fought?", "18 June 1576, between Maharana Pratap (Mewar) and Mughal army led by Man Singh I."),
        StudyFlashcard("fc_3", "Geography", "Which is the highest peak of the Aravalli Range?", "Guru Shikhar (1,722 m) in Mount Abu, Sirohi district."),
        StudyFlashcard("fc_4", "Geography", "Which river is known as the 'Lifeline of Marwar'?", "Luni River — originates near Ajmer (Nag Pahar) and ends in Rann of Kutch."),
        StudyFlashcard("fc_5", "Polity", "Which Article establishes the Rajasthan High Court?", "Article 214 (High Court for each State). Principal seat: Jodhpur; Bench: Jaipur."),
        StudyFlashcard("fc_6", "Polity", "When was Panchayati Raj first inaugurated in India?", "2 October 1959 at Bagdari village, Nagaur district (Rajasthan), by PM Nehru."),
        StudyFlashcard("fc_7", "Economy", "Which mineral gives Rajasthan a near-monopoly (90%+ share) in India?", "Wollastonite, Lead-Zinc (Zawar), Gypsum & Marble (Makrana)."),
        StudyFlashcard("fc_8", "Art & Culture", "Bani Thani painting belongs to which school of Rajasthani art?", "Kishangarh School (artist: Nihal Chand, ruler: Sawant Singh / Nagari Das)."),
        StudyFlashcard("fc_9", "History", "Who founded the Bijolia Peasant Movement (1897–1941)?", "Sadhu Sitaram Das initially; later led by Vijay Singh Pathik (Bhup Singh)."),
        StudyFlashcard("fc_10", "Geography", "Which lake in Rajasthan is the largest inland saltwater lake in India?", "Sambhar Lake (Jaipur/Didwana/Ajmer border) — Ramsar Wetland site."),
        StudyFlashcard("fc_11", "Art & Culture", "Which folk dance of Rajasthan is inscribed on UNESCO's Intangible Heritage list?", "Kalbelia folk dance (2010), famously performed by Gulabo Sapera."),
        StudyFlashcard("fc_12", "Hindi", "'जिसका कोई शत्रु न हो' — एक शब्द लिखें।", "अजातशत्रु (Ajaatshatru) — RPSC RAS Mains Paper-IV high-frequency vocab.")
    )

    fun loadCards(context: Context): List<StudyFlashcard> {
        return runCatching {
            val f = file(context, "flashcards.json")
            if (!f.exists()) return seedCards()
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        StudyFlashcard(
                            id = o.optString("id"),
                            subject = o.optString("subject", "Rajasthan GK"),
                            front = o.optString("front"),
                            back = o.optString("back"),
                            intervalDays = o.optInt("intervalDays", 1),
                            dueAtMillis = o.optLong("dueAtMillis", 0L),
                            masteredCount = o.optInt("masteredCount", 0)
                        )
                    )
                }
            }.ifEmpty { seedCards() }
        }.getOrElse { seedCards() }
    }

    fun saveCards(context: Context, cards: List<StudyFlashcard>) {
        runCatching {
            val arr = JSONArray()
            cards.forEach { c ->
                arr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("subject", c.subject)
                        put("front", c.front)
                        put("back", c.back)
                        put("intervalDays", c.intervalDays)
                        put("dueAtMillis", c.dueAtMillis)
                        put("masteredCount", c.masteredCount)
                    }
                )
            }
            val f = file(context, "flashcards.json")
            val tmp = File(f.parentFile, "${f.name}.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            tmp.renameTo(f)
        }
    }

    fun loadRecentSearches(context: Context): List<String> {
        return runCatching {
            val f = file(context, "recent_searches.json")
            if (!f.exists()) return emptyList()
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    fun saveRecentSearch(context: Context, query: String): List<String> {
        val clean = query.trim()
        if (clean.length < 2) return loadRecentSearches(context)
        val updated = (listOf(clean) + loadRecentSearches(context).filterNot { it.equals(clean, true) }).take(8)
        runCatching {
            file(context, "recent_searches.json").writeText(JSONArray(updated).toString(), Charsets.UTF_8)
        }
        return updated
    }
}
