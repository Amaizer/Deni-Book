package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String) {
    EN("en"),
    SW("sw");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == SW.code) SW else EN
    }
}

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.EN.code)))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _hasSeenGuide = MutableStateFlow(prefs.getBoolean(KEY_SEEN_GUIDE, false))
    val hasSeenGuide: StateFlow<Boolean> = _hasSeenGuide.asStateFlow()

    private val _lastBackupMillis = MutableStateFlow(prefs.getLong(KEY_LAST_BACKUP_MS, 0L))
    val lastBackupMillis: StateFlow<Long> = _lastBackupMillis.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun markGuideSeen() {
        prefs.edit().putBoolean(KEY_SEEN_GUIDE, true).apply()
        _hasSeenGuide.value = true
    }

    fun recordBackupTimestamp(millis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP_MS, millis).apply()
        _lastBackupMillis.value = millis
    }

    companion object {
        private const val PREFS_NAME = "deni_book_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SEEN_GUIDE = "seen_guide"
        private const val KEY_LAST_BACKUP_MS = "last_backup_ms"
    }
}
