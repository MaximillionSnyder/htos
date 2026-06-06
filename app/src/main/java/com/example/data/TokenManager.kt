package com.example.data

import android.content.Context
import android.content.SharedPreferences

class TokenManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "healthsync_prefs"
        
        // Huawei Keys
        private const val KEY_HUAWEI_ACCESS_TOKEN = "huawei_access_token"
        private const val KEY_HUAWEI_REFRESH_TOKEN = "huawei_refresh_token"
        private const val KEY_HUAWEI_EXPIRES_AT = "huawei_expires_at"
        
        // Strava Keys
        private const val KEY_STRAVA_ACCESS_TOKEN = "strava_access_token"
        private const val KEY_STRAVA_REFRESH_TOKEN = "strava_refresh_token"
        private const val KEY_STRAVA_EXPIRES_AT = "strava_expires_at"
        private const val KEY_STRAVA_ATHLETE_NAME = "strava_athlete_name"

        // Developer custom configuration keys
        private const val KEY_HUAWEI_CLIENT_ID = "huawei_client_id"
        private const val KEY_HUAWEI_CLIENT_SECRET = "huawei_client_secret"
        private const val KEY_STRAVA_CLIENT_ID = "strava_client_id"
        private const val KEY_STRAVA_CLIENT_SECRET = "strava_client_secret"
        
        // Auto Sync flag
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
    }

    // --- Developer Keys Configuration ---
    var huaweiClientId: String
        get() = prefs.getString(KEY_HUAWEI_CLIENT_ID, "101234567") ?: "101234567"
        set(value) = prefs.edit().putString(KEY_HUAWEI_CLIENT_ID, value).apply()

    var huaweiClientSecret: String
        get() = prefs.getString(KEY_HUAWEI_CLIENT_SECRET, "") ?: ""
        set(value) = prefs.edit().putString(KEY_HUAWEI_CLIENT_SECRET, value).apply()

    var stravaClientId: String
        get() = prefs.getString(KEY_STRAVA_CLIENT_ID, "12345") ?: "12345"
        set(value) = prefs.edit().putString(KEY_STRAVA_CLIENT_ID, value).apply()

    var stravaClientSecret: String
        get() = prefs.getString(KEY_STRAVA_CLIENT_SECRET, "") ?: ""
        set(value) = prefs.edit().putString(KEY_STRAVA_CLIENT_SECRET, value).apply()

    // --- Huawei Tokens ---
    var huaweiAccessToken: String?
        get() = prefs.getString(KEY_HUAWEI_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_HUAWEI_ACCESS_TOKEN, value).apply()

    var huaweiRefreshToken: String?
        get() = prefs.getString(KEY_HUAWEI_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_HUAWEI_REFRESH_TOKEN, value).apply()

    var huaweiExpiresAt: Long
        get() = prefs.getLong(KEY_HUAWEI_EXPIRES_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_HUAWEI_EXPIRES_AT, value).apply()

    val isHuaweiConnected: Boolean
        get() = !huaweiAccessToken.isNullOrEmpty() && (huaweiExpiresAt > System.currentTimeMillis() || !huaweiRefreshToken.isNullOrEmpty())

    fun clearHuaweiTokens() {
        prefs.edit()
            .remove(KEY_HUAWEI_ACCESS_TOKEN)
            .remove(KEY_HUAWEI_REFRESH_TOKEN)
            .remove(KEY_HUAWEI_EXPIRES_AT)
            .apply()
    }

    // --- Strava Tokens ---
    var stravaAccessToken: String?
        get() = prefs.getString(KEY_STRAVA_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_STRAVA_ACCESS_TOKEN, value).apply()

    var stravaRefreshToken: String?
        get() = prefs.getString(KEY_STRAVA_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_STRAVA_REFRESH_TOKEN, value).apply()

    var stravaExpiresAt: Long
        get() = prefs.getLong(KEY_STRAVA_EXPIRES_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_STRAVA_EXPIRES_AT, value).apply()

    var stravaAthleteName: String?
        get() = prefs.getString(KEY_STRAVA_ATHLETE_NAME, null)
        set(value) = prefs.edit().putString(KEY_STRAVA_ATHLETE_NAME, value).apply()

    val isStravaConnected: Boolean
        get() = !stravaAccessToken.isNullOrEmpty() && (stravaExpiresAt > System.currentTimeMillis() || !stravaRefreshToken.isNullOrEmpty())

    fun clearStravaTokens() {
        prefs.edit()
            .remove(KEY_STRAVA_ACCESS_TOKEN)
            .remove(KEY_STRAVA_REFRESH_TOKEN)
            .remove(KEY_STRAVA_EXPIRES_AT)
            .remove(KEY_STRAVA_ATHLETE_NAME)
            .apply()
    }

    // --- Auto Sync ---
    var isAutoSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SYNC, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SYNC, value).apply()
}
