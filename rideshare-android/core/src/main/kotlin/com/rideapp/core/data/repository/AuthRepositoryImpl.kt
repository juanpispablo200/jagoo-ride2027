package com.rideapp.core.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.rideapp.core.data.local.preferences.SessionPreferences
import com.rideapp.core.data.remote.dto.DriverDto
import com.rideapp.core.data.remote.dto.DriverRegistrationData
import com.rideapp.core.data.remote.dto.UserDto
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.InputStream
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val sessionPreferences: SessionPreferences,
    @ApplicationContext private val context: Context
) : AuthRepository {

    // ─── Sign in ───────────────────────────────────────────────────────────────

    override suspend fun signInWithEmail(email: String, password: String): AuthResult<User> =
        runCatching {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val session = supabase.auth.currentSessionOrNull()
                ?: return AuthResult.Error("Email o contraseña incorrectos")
            val userId = session.user?.id ?: return AuthResult.Error("Email o contraseña incorrectos")
            val userEmail = session.user?.email ?: email

            val profile = supabase.postgrest
                .from("profiles")
                .select { filter { eq("id", userId) } }
                .decodeSingle<UserDto>()

            val user = profile.toDomain(userEmail)
            sessionPreferences.saveSession(user.id, user.role.name)
            AuthResult.Success(user)
        }.getOrElse { e -> AuthResult.Error(mapException(e)) }

    // ─── Sign up passenger ─────────────────────────────────────────────────────

    override suspend fun signUpPassenger(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ): AuthResult<User> = runCatching {
        supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            this.data = buildJsonObject {
                put("full_name", fullName)
                put("phone", phone)
                put("role", "passenger")
            }
        }
        val session = supabase.auth.currentSessionOrNull()
            ?: return AuthResult.Error("Cuenta creada. Revisa tu correo para confirmarla (o desactiva 'Confirm email' en Supabase)")
        val userId = session.user?.id ?: return AuthResult.Error("Error al crear la cuenta. Intenta de nuevo")
        val userEmail = session.user?.email ?: email

        // The trigger creates the profile; fetch it.
        val profile = supabase.postgrest
            .from("profiles")
            .select { filter { eq("id", userId) } }
            .decodeSingle<UserDto>()

        val user = profile.toDomain(userEmail)
        sessionPreferences.saveSession(user.id, user.role.name)
        AuthResult.Success(user)
    }.getOrElse { e -> AuthResult.Error(mapException(e)) }

    // ─── Sign up driver ────────────────────────────────────────────────────────

    override suspend fun signUpDriver(data: DriverRegistrationData): AuthResult<User> =
        runCatching {
            // 1. Register user
            supabase.auth.signUpWith(Email) {
                this.email = data.email
                this.password = data.password
                this.data = buildJsonObject {
                    put("full_name", data.fullName)
                    put("phone", data.phone)
                    put("role", "driver")
                }
            }
            val session = supabase.auth.currentSessionOrNull()
                ?: return AuthResult.Error("Error al crear la cuenta. Intenta de nuevo")
            val userId = session.user?.id
                ?: return AuthResult.Error("Error al crear la cuenta. Intenta de nuevo")
            val userEmail = session.user?.email ?: data.email

            // 2. Upload documents to Storage
            val bucket = supabase.storage.from("driver-documents")

            val cedulaUrl = data.cedulaUri?.let { uri ->
                val bytes = readUri(uri)
                val path = "$userId/cedula_${System.currentTimeMillis()}"
                // supabase-kt 2.x: upsert goes inside the UploadOptions lambda
                bucket.upload(path, bytes) { upsert = true }
                // driver-documents is a private bucket; use a signed URL so the admin
                // panel can display the document during driver review.
                bucket.createSignedUrl(path, expiresIn = 3600.seconds)
            }

            val licenseUrl = data.licenseUri?.let { uri ->
                val bytes = readUri(uri)
                val path = "$userId/license_${System.currentTimeMillis()}"
                bucket.upload(path, bytes) { upsert = true }
                bucket.createSignedUrl(path, expiresIn = 3600.seconds)
            }

            val vehiclePhotoUrl = data.vehiclePhotoUri?.let { uri ->
                val bytes = readUri(uri)
                val path = "$userId/vehicle_${System.currentTimeMillis()}"
                bucket.upload(path, bytes) { upsert = true }
                bucket.createSignedUrl(path, expiresIn = 3600.seconds)
            }

            // 3. Insert driver record
            supabase.postgrest.from("drivers").insert(
                buildJsonObject {
                    put("profile_id", userId)
                    put("vehicle_type", data.vehicleType.name.lowercase())
                    put("license_plate", data.licensePlate)
                    put("vehicle_brand", data.vehicleBrand)
                    put("vehicle_model", data.vehicleModel)
                    data.vehicleYear?.let { put("vehicle_year", it) }
                    data.vehicleColor?.let { put("vehicle_color", it) }
                    cedulaUrl?.let { put("cedula_url", it) }
                    licenseUrl?.let { put("license_url", it) }
                    vehiclePhotoUrl?.let { put("vehicle_photo_url", it) }
                    put("status", "pending")
                }
            )

            val profile = supabase.postgrest
                .from("profiles")
                .select { filter { eq("id", userId) } }
                .decodeSingle<UserDto>()

            val user = profile.toDomain(userEmail)
            sessionPreferences.saveSession(user.id, user.role.name)
            AuthResult.Success(user)
        }.getOrElse { e -> AuthResult.Error(mapException(e)) }

    // ─── Sign out ──────────────────────────────────────────────────────────────

    override suspend fun signOut(): AuthResult<Unit> = runCatching {
        supabase.auth.signOut()
        sessionPreferences.clearSession()
        AuthResult.Success(Unit)
    }.getOrElse { e -> AuthResult.Error(mapException(e)) }

    // ─── Reset password ────────────────────────────────────────────────────────

    override suspend fun resetPassword(email: String): AuthResult<Unit> = runCatching {
        supabase.auth.resetPasswordForEmail(email)
        AuthResult.Success(Unit)
    }.getOrElse { e -> AuthResult.Error(mapException(e)) }

    // ─── Current user flow ─────────────────────────────────────────────────────

    override fun getCurrentUser(): Flow<User?> =
        supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    val session = status.session
                    val userId = session.user?.id ?: return@map null
                    val userEmail = session.user?.email ?: return@map null
                    runCatching {
                        supabase.postgrest
                            .from("profiles")
                            .select { filter { eq("id", userId) } }
                            .decodeSingle<UserDto>()
                            .toDomain(userEmail)
                    }.getOrNull()
                }
                else -> null
            }
        }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private fun readUri(uri: Uri): ByteArray {
        val resolver: ContentResolver = context.contentResolver
        val stream: InputStream = resolver.openInputStream(uri)
            ?: error("No se pudo abrir el archivo seleccionado")
        return stream.use { it.readBytes() }
    }

    private fun mapException(e: Throwable): String {
        val message = e.message?.lowercase() ?: ""
        return when {
            message.contains("invalid login credentials") ||
            message.contains("invalid credentials") ||
            message.contains("wrong password") ->
                "Email o contraseña incorrectos"

            message.contains("user already registered") ||
            message.contains("already been registered") ||
            message.contains("already exists") ->
                "Ya existe una cuenta con este email"

            message.contains("unable to resolve host") ||
            message.contains("failed to connect") ||
            message.contains("network") ||
            message.contains("timeout") ->
                "Sin conexión. Verifica tu internet"

            message.contains("password should be at least") ||
            message.contains("weak password") ->
                "La contraseña debe tener al menos 8 caracteres"

            message.contains("invalid email") ||
            message.contains("unable to validate email") ->
                "Email inválido"

            message.contains("rate limit") ||
            message.contains("too many requests") ->
                "Demasiados intentos. Espera unos minutos o desactiva 'Confirm email' en Supabase"

            message.contains("email not confirmed") ->
                "Debes confirmar tu correo antes de iniciar sesión"

            else -> {
                val detail = e.message?.lines()?.firstOrNull()?.take(120)
                if (detail.isNullOrBlank()) "Ocurrió un error. Intenta de nuevo"
                else "Error: $detail"
            }
        }
    }
}
