package com.rideapp.core.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

data class SessionData(
    val userId: String = "",
    val userRole: String = "",
    val isLoggedIn: Boolean = false
)

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val userIdKey = stringPreferencesKey("user_id")
    private val userRoleKey = stringPreferencesKey("user_role")
    private val isLoggedInKey = booleanPreferencesKey("is_logged_in")

    val sessionFlow: Flow<SessionData> = context.dataStore.data.map { prefs ->
        SessionData(
            userId = prefs[userIdKey] ?: "",
            userRole = prefs[userRoleKey] ?: "",
            isLoggedIn = prefs[isLoggedInKey] ?: false
        )
    }

    suspend fun saveSession(userId: String, userRole: String) {
        context.dataStore.edit { prefs ->
            prefs[userIdKey] = userId
            prefs[userRoleKey] = userRole
            prefs[isLoggedInKey] = true
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(userIdKey)
            prefs.remove(userRoleKey)
            prefs[isLoggedInKey] = false
        }
    }
}
