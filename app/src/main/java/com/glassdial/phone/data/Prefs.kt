package com.glassdial.phone.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore(name = "glassdial")

object Prefs {
    private val KEY_DARK = booleanPreferencesKey("dark_theme")
    private val KEY_GLASS = booleanPreferencesKey("liquid_glass")
    private val KEY_KEYPAD_SOUNDS = booleanPreferencesKey("keypad_sounds")
    private val KEY_HAPTICS = booleanPreferencesKey("haptics")
    private val KEY_VIBRATE = booleanPreferencesKey("vibrate_ring")
    private val KEY_SILENCE_UNKNOWN = booleanPreferencesKey("silence_unknown")
    private val KEY_APP_LOCK = booleanPreferencesKey("app_lock")
    private val KEY_RINGTONE = stringPreferencesKey("ringtone_uri")
    private val KEY_WALLPAPER = stringPreferencesKey("call_wallpaper_uri")
    private val KEY_DEFAULT_SIM = stringPreferencesKey("default_sim_handle")
    private val KEY_SMS_TEMPLATES = stringSetPreferencesKey("sms_templates")
    private val KEY_SIM_PREF_PREFIX = "sim_pref_" // + normalized number -> handle id

    val DEFAULT_TEMPLATES = setOf(
        "Can't talk now, call you later.",
        "In a meeting, will call back.",
        "Driving right now, text me."
    )

    fun darkTheme(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_DARK] ?: false }
    fun liquidGlass(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_GLASS] ?: true }
    fun keypadSounds(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_KEYPAD_SOUNDS] ?: true }
    fun haptics(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_HAPTICS] ?: true }
    fun vibrateRing(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_VIBRATE] ?: true }
    fun silenceUnknown(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_SILENCE_UNKNOWN] ?: false }
    fun appLock(c: Context): Flow<Boolean> = c.ds.data.map { it[KEY_APP_LOCK] ?: false }
    fun ringtoneUri(c: Context): Flow<String?> = c.ds.data.map { it[KEY_RINGTONE] }
    fun wallpaperUri(c: Context): Flow<String?> = c.ds.data.map { it[KEY_WALLPAPER] }
    fun defaultSim(c: Context): Flow<String?> = c.ds.data.map { it[KEY_DEFAULT_SIM] }
    fun smsTemplates(c: Context): Flow<Set<String>> = c.ds.data.map { it[KEY_SMS_TEMPLATES] ?: DEFAULT_TEMPLATES }
    fun simPrefFor(c: Context, number: String): Flow<String?> =
        c.ds.data.map { it[stringPreferencesKey(KEY_SIM_PREF_PREFIX + number.filter(Char::isDigit).takeLast(10))] }

    suspend fun setDarkTheme(c: Context, v: Boolean) = c.ds.edit { it[KEY_DARK] = v }
    suspend fun setLiquidGlass(c: Context, v: Boolean) = c.ds.edit { it[KEY_GLASS] = v }
    suspend fun setKeypadSounds(c: Context, v: Boolean) = c.ds.edit { it[KEY_KEYPAD_SOUNDS] = v }
    suspend fun setHaptics(c: Context, v: Boolean) = c.ds.edit { it[KEY_HAPTICS] = v }
    suspend fun setVibrateRing(c: Context, v: Boolean) = c.ds.edit { it[KEY_VIBRATE] = v }
    suspend fun setSilenceUnknown(c: Context, v: Boolean) = c.ds.edit { it[KEY_SILENCE_UNKNOWN] = v }
    suspend fun setAppLock(c: Context, v: Boolean) = c.ds.edit { it[KEY_APP_LOCK] = v }
    suspend fun setRingtoneUri(c: Context, v: String?) = c.ds.edit { if (v == null) it.remove(KEY_RINGTONE) else it[KEY_RINGTONE] = v }
    suspend fun setWallpaperUri(c: Context, v: String?) = c.ds.edit { if (v == null) it.remove(KEY_WALLPAPER) else it[KEY_WALLPAPER] = v }
    suspend fun setDefaultSim(c: Context, v: String?) = c.ds.edit { if (v == null) it.remove(KEY_DEFAULT_SIM) else it[KEY_DEFAULT_SIM] = v }
    suspend fun setSmsTemplates(c: Context, v: Set<String>) = c.ds.edit { it[KEY_SMS_TEMPLATES] = v }
    suspend fun setSimPrefFor(c: Context, number: String, handleId: String?) = c.ds.edit {
        val k = stringPreferencesKey(KEY_SIM_PREF_PREFIX + number.filter(Char::isDigit).takeLast(10))
        if (handleId == null) it.remove(k) else it[k] = handleId
    }
}
