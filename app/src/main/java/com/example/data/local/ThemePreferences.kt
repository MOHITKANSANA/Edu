package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "superedu_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val examKey = stringPreferencesKey("selected_exam")
    private val examsCsvKey = stringPreferencesKey("selected_exams_csv")
    private val lastNotifiedKey = stringPreferencesKey("last_notified_cloud_id")
    private val seenWelcomeIdsKey = stringPreferencesKey("seen_welcome_notification_ids")
    private val cachedUserNameKey = stringPreferencesKey("cached_user_name")
    private val cachedUserNicknameKey = stringPreferencesKey("cached_user_nickname")
    private val cachedUserDistrictKey = stringPreferencesKey("cached_user_district")
    private val cachedUserEmailKey = stringPreferencesKey("cached_user_email")
    private val cachedUserMobileKey = stringPreferencesKey("cached_user_mobile")
    private val cachedUserPhotoKey = stringPreferencesKey("cached_user_photo_url")
    private val enrolledBatchIdsKey = stringPreferencesKey("enrolled_batch_ids_csv")
    private val customCourseLectureIdsKey = stringPreferencesKey("custom_course_lecture_ids_csv")
    private val savedTricksJsonKey = stringPreferencesKey("saved_ai_tricks_json")
    private val splashVariantIndexKey = intPreferencesKey("splash_variant_index")

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: AppThemeMode.DARK.name
        runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.DARK)
    }

    val selectedExam: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[examKey] ?: ""
    }

    val selectedExams: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val csv = prefs[examsCsvKey].orEmpty()
        if (csv.isNotBlank()) csv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        else prefs[examKey]?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
    }

    val lastNotifiedCloudId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[lastNotifiedKey] ?: ""
    }

    val seenWelcomeNotificationIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[seenWelcomeIdsKey].orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    val cachedUserName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserNameKey] ?: ""
    }

    val cachedUserNickname: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserNicknameKey] ?: ""
    }

    val cachedUserDistrict: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserDistrictKey] ?: ""
    }

    val cachedUserEmail: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserEmailKey] ?: ""
    }

    val cachedUserMobile: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserMobileKey] ?: ""
    }

    val cachedUserPhotoUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[cachedUserPhotoKey] ?: ""
    }

    val enrolledBatchIds: Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        prefs[enrolledBatchIdsKey].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }

    val customCourseLectureIds: Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        prefs[customCourseLectureIdsKey].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }

    val savedTricksJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[savedTricksJsonKey] ?: "[]"
    }

    suspend fun consumeNextSplashVariant(totalVariants: Int = 5): Int {
        var assigned = 0
        context.dataStore.edit { prefs ->
            val current = (prefs[splashVariantIndexKey] ?: 0).coerceAtLeast(0)
            assigned = current % totalVariants
            prefs[splashVariantIndexKey] = (assigned + 1) % totalVariants
        }
        return assigned
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setSelectedExam(examId: String) {
        context.dataStore.edit { it[examKey] = examId }
    }

    suspend fun setSelectedExams(examIds: List<String>) {
        val clean = examIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        context.dataStore.edit {
            it[examsCsvKey] = clean.joinToString(",")
            it[examKey] = clean.firstOrNull() ?: "ras"
        }
    }

    suspend fun setLastNotifiedCloudId(cloudId: String) {
        context.dataStore.edit { it[lastNotifiedKey] = cloudId }
    }

    suspend fun markWelcomeNotificationsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[seenWelcomeIdsKey].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            current.addAll(ids.map { it.trim() }.filter { it.isNotBlank() })
            prefs[seenWelcomeIdsKey] = current.take(100).joinToString(",")
        }
    }

    suspend fun setEnrolledBatchIds(ids: Set<Long>) {
        context.dataStore.edit {
            it[enrolledBatchIdsKey] = ids.sorted().joinToString(",")
        }
    }

    suspend fun setCustomCourseLectureIds(ids: Set<Long>) {
        context.dataStore.edit {
            it[customCourseLectureIdsKey] = ids.sorted().joinToString(",")
        }
    }

    suspend fun setSavedTricksJson(json: String) {
        context.dataStore.edit {
            it[savedTricksJsonKey] = json
        }
    }

    suspend fun setCachedAuthProfile(displayName: String?, photoUrl: String?) {
        context.dataStore.edit { prefs ->
            if (!displayName.isNullOrBlank() && prefs[cachedUserNameKey].isNullOrBlank()) {
                prefs[cachedUserNameKey] = displayName.trim()
            }
            if (!photoUrl.isNullOrBlank() && prefs[cachedUserPhotoKey].isNullOrBlank()) {
                prefs[cachedUserPhotoKey] = photoUrl.trim()
            }
        }
    }

    suspend fun setStudentProfileDetails(
        displayName: String,
        nickname: String,
        district: String,
        email: String,
        mobileNumber: String,
        photoUrl: String?,
    ) {
        context.dataStore.edit { prefs ->
            prefs[cachedUserNameKey] = displayName.trim().ifBlank { "Student" }
            prefs[cachedUserNicknameKey] = nickname.trim()
            prefs[cachedUserDistrictKey] = district.trim()
            prefs[cachedUserEmailKey] = email.trim()
            prefs[cachedUserMobileKey] = mobileNumber.trim()
            if (photoUrl != null) {
                if (photoUrl.isBlank()) prefs.remove(cachedUserPhotoKey)
                else prefs[cachedUserPhotoKey] = photoUrl.trim()
            }
        }
    }

    suspend fun clearCachedAuthProfile() {
        context.dataStore.edit { prefs ->
            prefs.remove(cachedUserNameKey)
            prefs.remove(cachedUserNicknameKey)
            prefs.remove(cachedUserDistrictKey)
            prefs.remove(cachedUserEmailKey)
            prefs.remove(cachedUserMobileKey)
            prefs.remove(cachedUserPhotoKey)
        }
    }
}

