package com.gnav.band

import android.content.Context
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    INDONESIAN("id");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code == code } ?: ENGLISH
        }
    }
}

data class LiveNavSnapshot(
    val isNavigating: Boolean = false,
    val lastTurn: TurnInfo? = null,
    val lastUpdatedAt: String? = null
)

object BridgeState {
    private const val PREFS_NAME = "gnav_band_prefs"
    private const val KEY_ENABLED = "bridge_enabled"
    private const val KEY_VISUAL_STYLE = "visual_style"
    private const val KEY_LANGUAGE = "app_language"
    private const val MAX_LOGS = 40

    private val logs = ArrayDeque<String>(MAX_LOGS)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Volatile
    private var liveSnapshot: LiveNavSnapshot = LiveNavSnapshot()

    @Volatile
    var onLogUpdated: (() -> Unit)? = null

    @Volatile
    var onStateUpdated: (() -> Unit)? = null

    fun getLiveSnapshot(): LiveNavSnapshot = liveSnapshot

    @Synchronized
    fun updateLiveTurn(turn: TurnInfo, isLiveMaps: Boolean = true) {
        liveSnapshot = LiveNavSnapshot(
            isNavigating = isLiveMaps || liveSnapshot.isNavigating,
            lastTurn = turn,
            lastUpdatedAt = timeFmt.format(Date())
        )
        onStateUpdated?.invoke()
    }

    @Synchronized
    fun clearLiveNavigation() {
        liveSnapshot = liveSnapshot.copy(isNavigating = false)
        onStateUpdated?.invoke()
    }

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        log(if (enabled) "Bridge enabled" else "Bridge paused")
    }

    fun getVisualStyle(context: Context): BandVisualStyle {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_VISUAL_STYLE, BandVisualStyle.PROGRESS_BAR.id)
        return BandVisualStyle.fromId(raw)
    }

    fun setVisualStyle(context: Context, style: BandVisualStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VISUAL_STYLE, style.id)
            .apply()
        log("Visual style: ${style.label}")
    }

    fun getLanguage(context: Context): AppLanguage {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)
        return AppLanguage.fromCode(raw)
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
        log("Language: ${if (language == AppLanguage.INDONESIAN) "Bahasa Indonesia" else "English"}")
    }

    @Synchronized
    fun log(message: String) {
        val line = "[${timeFmt.format(Date())}] $message"
        if (logs.size >= MAX_LOGS) {
            logs.removeFirst()
        }
        logs.addLast(line)
        onLogUpdated?.invoke()
    }

    @Synchronized
    fun getLogsText(): String {
        if (logs.isEmpty()) return "Waiting for Google Maps navigation..."
        return logs.reversed().joinToString("\n")
    }

    @Synchronized
    fun clearLogs() {
        logs.clear()
        onLogUpdated?.invoke()
    }
}
