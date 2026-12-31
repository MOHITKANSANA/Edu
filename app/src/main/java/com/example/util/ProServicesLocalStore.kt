package com.example.util

import android.content.Context
import com.example.data.cloud.PlannerTask
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ProLocalState(
    val targetExamLabel: String = "RAS Prelims 2025",
    val targetExamMillis: Long = System.currentTimeMillis() + 90L * 24L * 60L * 60L * 1000L,
    val tasks: List<PlannerTask> = emptyList(),
    val activeDates: Set<String> = emptySet(),
    val completedSyllabusIds: Set<String> = emptySet(),
    val reminderSlotIds: Set<String> = emptySet(),
    val totalFocusMinutes: Int = 0,
    val claimedReferralCode: String = ""
)

/**
 * Atomic JSON local store in filesDir/pro_services/ so existing Room database
 * (with fallbackToDestructiveMigration) is never disturbed or wiped on updates.
 */
object ProServicesLocalStore {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateFmt.format(Date())

    private fun storeFile(context: Context, uid: String): File {
        val dir = File(context.applicationContext.filesDir, "pro_services")
        if (!dir.exists()) dir.mkdirs()
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return File(dir, "state_$safeUid.json")
    }

    fun load(context: Context, uid: String): ProLocalState {
        return runCatching {
            val file = storeFile(context, uid)
            if (!file.exists()) return defaultSeededState()
            val root = JSONObject(file.readText(Charsets.UTF_8))

            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
            val tasks = buildList {
                for (i in 0 until tasksArr.length()) {
                    val o = tasksArr.optJSONObject(i) ?: continue
                    add(
                        PlannerTask(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            subject = o.optString("subject", "Rajasthan GK"),
                            durationMinutes = o.optInt("durationMinutes", 45),
                            dateKey = o.optString("dateKey", todayKey()),
                            completed = o.optBoolean("completed", false)
                        )
                    )
                }
            }

            fun readSet(key: String): Set<String> {
                val arr = root.optJSONArray(key) ?: return emptySet()
                val out = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) out.add(s)
                }
                return out
            }

            ProLocalState(
                targetExamLabel = root.optString("targetExamLabel", "RAS Prelims 2025"),
                targetExamMillis = root.optLong(
                    "targetExamMillis",
                    System.currentTimeMillis() + 90L * 24L * 60L * 60L * 1000L
                ),
                tasks = tasks,
                activeDates = readSet("activeDates"),
                completedSyllabusIds = readSet("completedSyllabusIds"),
                reminderSlotIds = readSet("reminderSlotIds"),
                totalFocusMinutes = root.optInt("totalFocusMinutes", 0),
                claimedReferralCode = root.optString("claimedReferralCode", "")
            )
        }.getOrElse { defaultSeededState() }
    }

    fun save(context: Context, uid: String, state: ProLocalState) {
        runCatching {
            val file = storeFile(context, uid)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val tasksArr = JSONArray().apply {
                state.tasks.forEach { t ->
                    put(
                        JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("subject", t.subject)
                            put("durationMinutes", t.durationMinutes)
                            put("dateKey", t.dateKey)
                            put("completed", t.completed)
                        }
                    )
                }
            }
            val root = JSONObject().apply {
                put("targetExamLabel", state.targetExamLabel)
                put("targetExamMillis", state.targetExamMillis)
                put("tasks", tasksArr)
                put("activeDates", JSONArray(state.activeDates.toList()))
                put("completedSyllabusIds", JSONArray(state.completedSyllabusIds.toList()))
                put("reminderSlotIds", JSONArray(state.reminderSlotIds.toList()))
                put("totalFocusMinutes", state.totalFocusMinutes)
                put("claimedReferralCode", state.claimedReferralCode)
                put("updatedAt", System.currentTimeMillis())
            }
            tmp.writeText(root.toString(), Charsets.UTF_8)
            tmp.renameTo(file)
        }
    }

    private fun defaultSeededState(): ProLocalState = ProLocalState(
        activeDates = setOf(todayKey()),
        tasks = listOf(
            PlannerTask("seed_1", "Revise Rajasthan Art & Culture", "Rajasthan GK", 45, todayKey(), false),
            PlannerTask("seed_2", "Solve 10 Mistake Vault MCQs", "Practice", 25, todayKey(), false),
            PlannerTask("seed_3", "Read Daily Current Affairs", "Current Affairs", 30, todayKey(), false)
        )
    )
}
