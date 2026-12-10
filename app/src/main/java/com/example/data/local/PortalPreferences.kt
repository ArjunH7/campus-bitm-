package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.portalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "campusvoice_prefs"
)

class PortalPreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val savedTrackingCodesKey = stringPreferencesKey("saved_tracking_codes")
    private val recentDestinationsKey = stringPreferencesKey("recent_destinations")
    private val frequentVisitsKey = stringPreferencesKey("frequent_visits")
    private val campusSeedVersionKey = intPreferencesKey("campus_seed_version")
    private val organizerPinHashKey = stringPreferencesKey("organizer_pin_hash")
    private val adminPinHashKey = stringPreferencesKey("admin_pin_hash")

    val themeMode: Flow<ThemeMode> = context.portalDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey] ?: ThemeMode.SYSTEM.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val savedTrackingCodes: Flow<List<String>> = context.portalDataStore.data.map { prefs ->
        val raw = prefs[savedTrackingCodesKey].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    val recentDestinations: Flow<List<String>> = context.portalDataStore.data.map { prefs ->
        val raw = prefs[recentDestinationsKey].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    val frequentVisitCounts: Flow<Map<String, Int>> = context.portalDataStore.data.map { prefs ->
        val raw = prefs[frequentVisitsKey].orEmpty()
        if (raw.isBlank()) {
            emptyMap()
        } else {
            raw.split("|")
                .mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) {
                        val count = parts[1].toIntOrNull()
                        if (count != null) parts[0] to count else null
                    } else null
                }
                .toMap()
        }
    }

    suspend fun getCampusSeedVersion(): Int {
        return context.portalDataStore.data.first()[campusSeedVersionKey] ?: 0
    }

    suspend fun setCampusSeedVersion(version: Int) {
        context.portalDataStore.edit { prefs ->
            prefs[campusSeedVersionKey] = version
        }
    }

    suspend fun ensureRolePinHashesInitialized() {
        context.portalDataStore.edit { prefs ->
            if (prefs[organizerPinHashKey].isNullOrBlank()) {
                prefs[organizerPinHashKey] = DEFAULT_ORGANIZER_PIN_HASH
            }
            if (prefs[adminPinHashKey].isNullOrBlank()) {
                prefs[adminPinHashKey] = DEFAULT_ADMIN_PIN_HASH
            }
        }
    }

    suspend fun verifyOrganizerPin(inputPin: String): Boolean {
        val storedHash = context.portalDataStore.data.first()[organizerPinHashKey]
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_ORGANIZER_PIN_HASH
        return SecurityUtils.verifyPinHash(ROLE_ORGANIZER, inputPin, storedHash)
    }

    suspend fun verifyAdminPin(inputPin: String): Boolean {
        val storedHash = context.portalDataStore.data.first()[adminPinHashKey]
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_ADMIN_PIN_HASH
        return SecurityUtils.verifyPinHash(ROLE_ADMIN, inputPin, storedHash)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.portalDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    suspend fun bookmarkTrackingCode(code: String) {
        context.portalDataStore.edit { prefs ->
            val current = prefs[savedTrackingCodesKey].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != code }
            val updated = (listOf(code) + current).take(5)
            prefs[savedTrackingCodesKey] = updated.joinToString("|")
        }
    }

    suspend fun clearSavedTrackingCodes() {
        context.portalDataStore.edit { prefs ->
            prefs.remove(savedTrackingCodesKey)
        }
    }

    suspend fun recordDestinationVisit(buildingId: String) {
        context.portalDataStore.edit { prefs ->
            val currentRecent = prefs[recentDestinationsKey].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != buildingId }
            prefs[recentDestinationsKey] = (listOf(buildingId) + currentRecent).take(6).joinToString("|")

            val counts = prefs[frequentVisitsKey].orEmpty()
                .split("|")
                .mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
                }
                .toMap()
                .toMutableMap()
            counts[buildingId] = (counts[buildingId] ?: 0) + 1
            prefs[frequentVisitsKey] = counts.entries.joinToString("|") { "${it.key}=${it.value}" }
        }
    }

    companion object {
        private const val ROLE_ORGANIZER = "ORGANIZER"
        private const val ROLE_ADMIN = "ADMIN"

        // Institutional access PIN hashes (Organizer: 4821, Administrator: 9514)
        private val DEFAULT_ORGANIZER_PIN_HASH = SecurityUtils.hashPin(ROLE_ORGANIZER, "4821")
        private val DEFAULT_ADMIN_PIN_HASH = SecurityUtils.hashPin(ROLE_ADMIN, "9514")
    }
}
