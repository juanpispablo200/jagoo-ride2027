package com.rideapp.core.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rideapp.core.domain.model.RecentDestination
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

private val Context.recentDestinationsDataStore by preferencesDataStore(name = "recent_destinations")

class RecentDestinationsPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val destinationsKey = stringPreferencesKey("destinations")

    val destinationsFlow: Flow<List<RecentDestination>> =
        context.recentDestinationsDataStore.data.map { prefs ->
            val json = prefs[destinationsKey] ?: return@map emptyList()
            runCatching { Json.decodeFromString<List<RecentDestination>>(json) }
                .getOrElse { emptyList() }
        }

    suspend fun addDestination(dest: RecentDestination) {
        context.recentDestinationsDataStore.edit { prefs ->
            val current = prefs[destinationsKey]
                ?.let { runCatching { Json.decodeFromString<List<RecentDestination>>(it) }.getOrElse { emptyList() } }
                ?: emptyList()

            // Insertar al inicio, eliminar duplicados por nombre, truncar a 5
            val updated = (listOf(dest) + current.filter { it.name != dest.name }).take(5)
            prefs[destinationsKey] = Json.encodeToString(updated)
        }
    }
}
