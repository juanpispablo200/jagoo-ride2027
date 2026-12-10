package com.rideapp.core.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.core.domain.model.ChatMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

/**
 * Chat en memoria sobre Supabase Realtime Broadcast.
 * NO persiste mensajes en la base de datos.
 * Resuelve el usuario actual desde Supabase Auth.
 * Antes de suscribirse al canal verifica (vía RLS de `trips`) que el usuario
 * sea parte del viaje, para que un tercero no pueda leer ni escribir en un
 * chat ajeno aunque conozca el tripId.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _currentUserId = MutableStateFlow("")
    val currentUserId: StateFlow<String> = _currentUserId

    private val _currentUserName = MutableStateFlow("Usuario")
    val currentUserName: StateFlow<String> = _currentUserName

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var channel: RealtimeChannel? = null
    private var activeTripId: String? = null
    // Scope de limpieza: sobrevive a la cancelación de viewModelScope en onCleared
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Inicializa el chat para un viaje: resuelve el usuario y se suscribe al canal. */
    fun start(tripId: String) {
        if (activeTripId == tripId) return
        activeTripId = tripId
        viewModelScope.launch {
            val client = supabaseClientProvider.client

            // Resolver usuario actual desde la sesión de Supabase
            val user = client.auth.currentUserOrNull()
            if (user == null) {
                _error.value = "Debes iniciar sesión para usar el chat."
                return@launch
            }
            _currentUserId.value = user.id

            // ── Verificación de pertenencia al viaje ─────────────────────────
            // RLS de `trips` solo devuelve la fila al pasajero o al conductor
            // asignado; cualquier otro usuario recibe null y el chat no se abre.
            val membership = runCatching {
                client.postgrest
                    .from("trips")
                    .select(columns = Columns.raw("passenger_id, drivers(profile_id)")) {
                        filter { eq("id", tripId) }
                    }
                    .decodeSingle<JsonObject>()
            }.getOrNull()

            val isPassenger = membership
                ?.get("passenger_id")?.jsonPrimitive?.contentOrNull == user.id

            val driverNode = membership?.get("drivers")
            val driverProfileId = when (driverNode) {
                is JsonObject -> driverNode["profile_id"]?.jsonPrimitive?.contentOrNull
                is JsonArray -> (driverNode.firstOrNull() as? JsonObject)
                    ?.get("profile_id")?.jsonPrimitive?.contentOrNull
                else -> null
            }

            if (!isPassenger && driverProfileId != user.id) {
                _error.value = "No tienes acceso al chat de este viaje."
                return@launch
            }
            // ──────────────────────────────────────────────────────────────────

            // Cargar el nombre del perfil
            runCatching {
                val profile = client.postgrest
                    .from("profiles")
                    .select { filter { eq("id", user.id) } }
                    .decodeSingle<JsonObject>()
                profile["full_name"]?.jsonPrimitive?.contentOrNull
            }.getOrNull()?.let { name ->
                _currentUserName.value = name
            }

            runCatching {
                val ch = client.realtime.channel("chat:$tripId")
                val broadcastMessages = ch.broadcastFlow<JsonObject>(event = "message")

                ch.subscribe()
                channel = ch

                viewModelScope.launch {
                    broadcastMessages.collect { payload ->
                        val senderId = payload["senderId"]?.jsonPrimitive?.contentOrNull ?: return@collect
                        val senderName = payload["senderName"]?.jsonPrimitive?.contentOrNull ?: ""
                        val text = payload["text"]?.jsonPrimitive?.contentOrNull ?: return@collect
                        val timestamp = payload["timestamp"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                            ?: System.currentTimeMillis()

                        // Ignorar mensajes propios (ya se agregan localmente al enviar)
                        if (senderId == _currentUserId.value) return@collect

                        _messages.update {
                            it + ChatMessage(
                                senderId = senderId,
                                senderName = senderName,
                                text = text,
                                timestamp = timestamp,
                            )
                        }
                    }
                }
            }.onFailure { e ->
                _error.value = e.message ?: "No se pudo conectar al chat del viaje."
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        val ch = channel ?: return
        val timestamp = System.currentTimeMillis()
        val senderId = _currentUserId.value
        val senderName = _currentUserName.value

        val payload = buildJsonObject {
            put("senderId", senderId)
            put("senderName", senderName)
            put("text", text)
            put("timestamp", timestamp)
        }

        viewModelScope.launch {
            runCatching {
                // broadcast(event, message): Broadcast no se envía al remitente
                ch.broadcast("message", payload)
            }
        }

        // Agregar el mensaje propio localmente
        _messages.update {
            it + ChatMessage(
                senderId = senderId,
                senderName = senderName,
                text = text,
                timestamp = timestamp,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        val ch = channel
        channel = null
        if (ch != null) {
            cleanupScope.launch {
                runCatching { ch.unsubscribe() }
                runCatching { supabaseClientProvider.client.realtime.removeChannel(ch) }
                cleanupScope.cancel()
            }
        } else {
            cleanupScope.cancel()
        }
    }
}
