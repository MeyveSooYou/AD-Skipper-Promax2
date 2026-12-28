package com.example.autoadskipper

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ad_skipper_prefs", Context.MODE_PRIVATE)

    var isServiceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", false)
        set(value) = prefs.edit().putBoolean("service_enabled", value).apply()

    var isNotificationsEnabled: Boolean
        get() = prefs.getBoolean("notifications_enabled", true)
        set(value) = prefs.edit().putBoolean("notifications_enabled", value).apply()

    var appLanguage: String
        get() = prefs.getString("app_language", "auto") ?: "auto"
        set(value) = prefs.edit().putString("app_language", value).apply()

    var appTheme: String
        get() = prefs.getString("app_theme", "dark") ?: "dark"
        set(value) = prefs.edit().putString("app_theme", value).apply()

    var whitelistedPackages: Set<String>
        get() = prefs.getStringSet("whitelist", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("whitelist", value).apply()

    var scanIntervalSeconds: Int
        get() = prefs.getInt("scan_interval_seconds", 3)
        set(value) = prefs.edit().putInt("scan_interval_seconds", value.coerceIn(1, 10)).apply()

    var skippedCount: Int
        get() = prefs.getInt("skipped_count", 0)
        set(value) = prefs.edit().putInt("skipped_count", value).apply()

    var regionTemplatesJson: String
        get() = prefs.getString("region_templates_json", "[]") ?: "[]"
        set(value) = prefs.edit().putString("region_templates_json", value).apply()

    fun getRegionTemplates(): MutableList<RegionTemplate> {
        return RegionTemplate.listFromJsonString(regionTemplatesJson)
    }

    fun saveRegionTemplates(list: List<RegionTemplate>) {
        regionTemplatesJson = RegionTemplate.listToJsonString(list)
    }

    fun addRegionTemplate(template: RegionTemplate) {
        val list = getRegionTemplates()
        list.add(template)
        saveRegionTemplates(list)
    }

    fun updateRegionTemplate(updated: RegionTemplate) {
        val list = getRegionTemplates()
        val idx = list.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            list[idx] = updated
            saveRegionTemplates(list)
        }
    }

    fun removeRegionTemplate(id: String) {
        val list = getRegionTemplates()
        list.removeAll { it.id == id }
        saveRegionTemplates(list)
    }

    // Editable full-screen text triggers (comma/newline separated in UI)
    var customWatchKeywordsRaw: String
        get() = prefs.getString(
            "custom_watch_keywords_raw",
            "reklamı izle, reklami izle, watch ad, watch video"
        ) ?: "reklamı izle, reklami izle, watch ad, watch video"
        set(value) = prefs.edit().putString("custom_watch_keywords_raw", value).apply()

    fun getCustomWatchKeywordsList(): List<String> {
        return customWatchKeywordsRaw
            .split(",", "\n")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
}
