package com.rideapp.passenger.feature.safety

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

private val Context.safetyDataStore by preferencesDataStore(name = "rideapp_safety_prefs")

@Serializable
data class EmergencyContact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
)

data class SafetySettings(
    val pinEnabled: Boolean = true,
    val pinCode: String = "4829",
    val autoShareTrip: Boolean = false,
    val contacts: List<EmergencyContact> = emptyList(),
)

@Singleton
class SafetyPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val AUTO_SHARE = booleanPreferencesKey("auto_share_trip")
        val CONTACTS_JSON = stringPreferencesKey("emergency_contacts_json")
    }

    val settingsFlow: Flow<SafetySettings> = context.safetyDataStore.data.map { prefs ->
        val rawContacts = prefs[Keys.CONTACTS_JSON]
        val parsedContacts = if (rawContacts.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<EmergencyContact>>(rawContacts) }
                .getOrDefault(emptyList())
        }
        SafetySettings(
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: true,
            pinCode = prefs[Keys.PIN_CODE]?.takeIf { it.length == 4 } ?: "4829",
            autoShareTrip = prefs[Keys.AUTO_SHARE] ?: false,
            contacts = parsedContacts,
        )
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.safetyDataStore.edit { it[Keys.PIN_ENABLED] = enabled }
    }

    suspend fun setPinCode(pin: String) {
        val clean = pin.filter(Char::isDigit).take(4)
        if (clean.length == 4) {
            context.safetyDataStore.edit { it[Keys.PIN_CODE] = clean }
        }
    }

    suspend fun regeneratePin(): String {
        val next = Random.nextInt(1000, 10000).toString()
        context.safetyDataStore.edit { it[Keys.PIN_CODE] = next }
        return next
    }

    suspend fun setAutoShareTrip(enabled: Boolean) {
        context.safetyDataStore.edit { it[Keys.AUTO_SHARE] = enabled }
    }

    suspend fun addContact(name: String, phone: String) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        if (trimmedName.isEmpty() || trimmedPhone.length < 7) return
        context.safetyDataStore.edit { prefs ->
            val current = prefs[Keys.CONTACTS_JSON]?.let {
                runCatching { json.decodeFromString<List<EmergencyContact>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            if (current.size >= 3) return@edit
            val updated = current + EmergencyContact(name = trimmedName, phone = trimmedPhone)
            prefs[Keys.CONTACTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun removeContact(id: String) {
        context.safetyDataStore.edit { prefs ->
            val current = prefs[Keys.CONTACTS_JSON]?.let {
                runCatching { json.decodeFromString<List<EmergencyContact>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            val updated = current.filterNot { it.id == id }
            prefs[Keys.CONTACTS_JSON] = json.encodeToString(updated)
        }
    }
}
