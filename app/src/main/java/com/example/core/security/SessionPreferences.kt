package com.example.core.security

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.domain.AuthSession
import com.example.core.domain.BackupSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.zoneDataStore by preferencesDataStore(name = "mini_zone_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val ACTIVE_GROUP_ID = stringPreferencesKey("active_group_id")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FOLLOW_SYSTEM_THEME = booleanPreferencesKey("follow_system_theme")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val EMOJI_STYLE = stringPreferencesKey("emoji_style")
        val BACKUP_SCHEDULE = stringPreferencesKey("backup_schedule")
        val LAST_SYNC_AT = stringPreferencesKey("last_sync_at")
        val PWA_URL = stringPreferencesKey("pwa_url")
    }

    val authSession: Flow<AuthSession?> = context.zoneDataStore.data.map { prefs ->
        val token = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val refresh = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val uid = prefs[Keys.USER_ID].orEmpty()
        if (token.isBlank() || uid.isBlank()) null
        else AuthSession(
            accessToken = token,
            refreshToken = refresh,
            userId = uid,
            email = prefs[Keys.USER_EMAIL].orEmpty(),
            fullName = prefs[Keys.USER_NAME].orEmpty(),
            expiresAtEpochSec = prefs[Keys.EXPIRES_AT] ?: 0L
        )
    }

    val activeGroupId: Flow<String?> = context.zoneDataStore.data.map { it[Keys.ACTIVE_GROUP_ID] }
    val darkTheme: Flow<Boolean> = context.zoneDataStore.data.map { it[Keys.DARK_THEME] ?: false }
    val followSystemTheme: Flow<Boolean> = context.zoneDataStore.data.map { it[Keys.FOLLOW_SYSTEM_THEME] ?: true }
    val themePalette: Flow<String> = context.zoneDataStore.data.map { it[Keys.THEME_PALETTE] ?: "GOOGLE" }
    val fontFamily: Flow<String> = context.zoneDataStore.data.map { it[Keys.FONT_FAMILY] ?: "PLUS_JAKARTA" }
    val fontScale: Flow<Float> = context.zoneDataStore.data.map { it[Keys.FONT_SCALE] ?: 0.92f }
    val iconScale: Flow<Float> = context.zoneDataStore.data.map { it[Keys.ICON_SCALE] ?: 1.0f }
    val iconStyle: Flow<String> = context.zoneDataStore.data.map { it[Keys.ICON_STYLE] ?: "APPLE" }
    val emojiStyle: Flow<String> = context.zoneDataStore.data.map { it[Keys.EMOJI_STYLE] ?: "APPLE" }
    val backupSchedule: Flow<BackupSchedule> = context.zoneDataStore.data.map {
        BackupSchedule.from(it[Keys.BACKUP_SCHEDULE])
    }
    val lastSyncAt: Flow<String?> = context.zoneDataStore.data.map { it[Keys.LAST_SYNC_AT] }
    val pwaUrl: Flow<String> = context.zoneDataStore.data.map { it[Keys.PWA_URL] ?: "" }

    suspend fun saveAuthSession(session: AuthSession) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
            prefs[Keys.USER_NAME] = session.fullName
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
        }
    }

    suspend fun getAuthSession(): AuthSession? = authSession.first()

    suspend fun saveActiveGroupId(groupId: String?) {
        context.zoneDataStore.edit { prefs ->
            if (groupId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_GROUP_ID)
            else prefs[Keys.ACTIVE_GROUP_ID] = groupId
        }
    }

    suspend fun setTheme(followSystem: Boolean, darkTheme: Boolean) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.FOLLOW_SYSTEM_THEME] = followSystem
            prefs[Keys.DARK_THEME] = darkTheme
        }
    }

    suspend fun setThemePalette(paletteName: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.THEME_PALETTE] = paletteName
        }
    }

    suspend fun setFontFamily(familyName: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.FONT_FAMILY] = familyName
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = scale.coerceIn(0.78f, 1.28f)
        }
    }

    suspend fun setIconScale(scale: Float) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.ICON_SCALE] = scale.coerceIn(0.75f, 1.35f)
        }
    }

    suspend fun setIconStyle(styleName: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.ICON_STYLE] = styleName
        }
    }

    suspend fun setEmojiStyle(styleName: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.EMOJI_STYLE] = styleName
        }
    }

    suspend fun resetDisplayPrefs() {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.FONT_FAMILY] = "PLUS_JAKARTA"
            prefs[Keys.FONT_SCALE] = 0.92f
            prefs[Keys.ICON_SCALE] = 1.0f
            prefs[Keys.ICON_STYLE] = "APPLE"
            prefs[Keys.EMOJI_STYLE] = "APPLE"
        }
    }

    suspend fun setBackupSchedule(schedule: BackupSchedule) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.BACKUP_SCHEDULE] = schedule.name
        }
    }

    suspend fun setLastSyncAt(iso: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_AT] = iso
        }
    }

    suspend fun setPwaUrl(url: String) {
        context.zoneDataStore.edit { prefs ->
            prefs[Keys.PWA_URL] = url.trim()
        }
    }

    suspend fun saveCachedPaymentQr(groupId: String, qrUrl: String?, upiId: String, label: String) {
        context.zoneDataStore.edit { prefs ->
            val urlKey = stringPreferencesKey("qr_url_$groupId")
            val upiKey = stringPreferencesKey("qr_upi_$groupId")
            val lblKey = stringPreferencesKey("qr_lbl_$groupId")
            if (qrUrl.isNullOrBlank()) prefs.remove(urlKey) else prefs[urlKey] = qrUrl
            prefs[upiKey] = upiId.trim()
            prefs[lblKey] = label.trim()
        }
    }

    suspend fun getCachedPaymentQr(groupId: String): Triple<String?, String, String> {
        val prefs = context.zoneDataStore.data.first()
        val url = prefs[stringPreferencesKey("qr_url_$groupId")]?.takeIf { it.isNotBlank() }
        val upi = prefs[stringPreferencesKey("qr_upi_$groupId")].orEmpty()
        val lbl = prefs[stringPreferencesKey("qr_lbl_$groupId")].orEmpty()
        return Triple(url, upi, lbl)
    }

    suspend fun clearAuth() {
        context.zoneDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.ACTIVE_GROUP_ID)
        }
    }
}
