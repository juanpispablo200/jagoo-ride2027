# Revisión Fase B — RideApp

## Evidencia general

Commit revisado: `d5a8b8a feat: Fase B — Google Maps, pedir viaje, selección Taxi/Moto, cálculo de tarifa`

---

## Criterios verificados

### 1. GOOGLE_MAPS_API_KEY — CUMPLE ✅

Ningún archivo contiene una API key hardcodeada. El flujo es:
- `local.properties` → `buildConfigField("GOOGLE_MAPS_API_KEY", ...)` en `app-passenger/build.gradle.kts` → `BuildConfig.GOOGLE_MAPS_API_KEY`
- `AndroidManifest.xml` usa `${GOOGLE_MAPS_API_KEY}` via `manifestPlaceholders`
- `DirectionsApiService.kt` y `SearchDestinationViewModel.kt` leen exclusivamente `BuildConfig.GOOGLE_MAPS_API_KEY`

### 2. Dependencias — CUMPLE ✅

`libs.versions.toml` declara las 5 nuevas entradas de Maps:
- `maps-compose = "4.3.3"`, `play-services-maps = "18.2.0"`, `play-services-location = "21.2.0"`, `places = "3.4.0"`, `google-maps-utils = "3.8.0"`

`core/build.gradle.kts` y `app-passenger/build.gradle.kts` las implementan correctamente via `libs.*`.

### 3. DTOs completos — CUMPLE ✅

- `TripDto.kt`: `@Serializable`, 17 campos, mapeo completo a dominio `Trip`.
- `FareConfigDto.kt`: `@Serializable`, 7 campos, mapeo a `FareConfig`.
- `WalletDto.kt`: `@Serializable`, 3 campos, mapeo a `Wallet`.

### 4. Repositorios funcionales — FALLA PARCIAL ⚠️ — ver blocker #1

`TripRepositoryImpl`, `FareRepositoryImpl`, `WalletRepositoryImpl` existen con implementación real (no stubs). `FareRepositoryImpl.calculateFare` hace el cálculo `base + km * perKm + min * perMinute` con `max(raw, minimumFare)`.

**Blocker:** `TripRepositoryImpl.observeTripStatus` crea el canal Realtime pero nunca llama a `channel.subscribe()`. El WebSocket nunca se abre y el Flow no emite eventos — ver blocker #1.

### 5. Use cases — CUMPLE ✅

Los cinco use cases requeridos existen con implementación real:
- `CreateTripUseCase`, `CancelTripUseCase`, `ObserveTripStatusUseCase` en `core/domain/usecase/trip/`
- `GetFareConfigUseCase`, `CalculateFareUseCase` en `core/domain/usecase/fare/`
- `GetWalletBalanceUseCase` en `core/domain/usecase/wallet/`

### 6. HomeScreen — CUMPLE ✅

`HomeScreen.kt` existe. Centro Loja: `LatLng(-3.9985, -79.2047)`. Barra "¿A dónde vas?" es tappable (`clickable { onNavigateToSearch() }`). Lista de recientes con hasta 5 destinos. GPS via `FusedLocationProvider` mueve la cámara al obtener posición.

### 7. SearchDestinationScreen — CUMPLE ✅

`SearchDestinationScreen.kt` existe. `SearchDestinationViewModel` usa `FindAutocompletePredictionsRequest.builder().setCountries(listOf("EC"))` — restringido a Ecuador. Debounce de 300 ms (`delay(300)`). Sugerencias en tiempo real.

### 8. ConfirmPickupScreen — CUMPLE ✅

`ConfirmPickupScreen.kt` existe. Pin fijo (`Icon` de `LocationOn` centrado con `Align.Center`) sobre mapa draggable. Reverse geocoding al detectar que la cámara dejó de moverse (`snapshotFlow { cameraPositionState.isMoving }`), con debounce de 400 ms. Compatible con API 33+ (listener) y API < 33 (método deprecado).

### 9. SelectServiceScreen — CUMPLE ✅

`SelectServiceScreen.kt` existe. Dibuja ruta via `RoutePolyline`. Tarifas calculadas desde `fare_config` a través de `CalculateFareUseCase` → `FareRepositoryImpl.calculateFare` (no hardcodeadas). `ServiceCard` valida saldo de wallet y deshabilita chip "Saldo" si es insuficiente.

### 10. SearchingDriverScreen — FALLA ⚠️ — ver blocker #1

`SearchingDriverScreen.kt` existe. Animación de pulso implementada. Timeout de 2 minutos via `withTimeout(120_000L)`. Botón cancelar con `CancelTripUseCase`.

**Blocker:** la suscripción Realtime nunca llega a activarse porque `channel.subscribe()` no se llama (ver #1). La pantalla siempre terminará en timeout independientemente del estado real del viaje.

### 11. Navegación — CUMPLE ✅

`PassengerNavGraph.kt` conecta: `login → register/forgot_password → home → search_destination → confirm_pickup → select_service → searching_driver → active_trip (placeholder)`. Las rutas de Fase A (auth) permanecen intactas. `app-driver` no fue tocado.

### 12. DI actualizado — CUMPLE ✅

`AppModule.kt` provee: `TripRepository`, `FareRepository`, `WalletRepository`, `RecentDestinationsPreferences`, `HttpClient`, `DirectionsApiService`, y los use cases `CreateTripUseCase`, `CancelTripUseCase`, `ObserveTripStatusUseCase`, `GetFareConfigUseCase`, `CalculateFareUseCase`, `GetWalletBalanceUseCase`.

### 13. SUMMARY.md — CUMPLE ✅

Existe en `.agents/tasks/rideapp-fase-b/SUMMARY.md`. Contiene los 5 puntos requeridos: (1) archivos creados/modificados, (2) cómo probar, (3) qué funciona sin credenciales, (4) qué queda para Fase C, (5) decisiones pendientes.

### 14. Sin modificaciones a supabase/ ni app-driver/ — CUMPLE ✅

Los archivos bajo `supabase/` aparecen como `A` (Added) en el diff de este commit — se crearon aquí por primera vez (no existían en ningún commit anterior de Fase A/Paso 1/2/3). El directorio `app-driver/` no tiene ningún archivo en el diff del commit Fase B. Criterio satisfecho.

### 15. Texto en español — CUMPLE ✅

Todos los textos visibles están en español: "¿A dónde vas?", "Recientes", "No hay destinos recientes", "Punto de partida", "Confirmar punto de partida", "Elige tu servicio", "Solicitar Taxi/Moto", "Buscando conductor...", "Cancelar", "Sin conductor disponible", "Volver al inicio", "Efectivo", "Saldo", "Saldo insuficiente".

### 16. Código completo — FALLA PARCIAL ⚠️ — ver blocker #1

El único bloqueo funcional es la ausencia de `channel.subscribe()`. No hay TODOs sin resolver que bloqueen otros flujos.

---

## Blocker encontrado

### Blocker #1 (HIGH) — `TripRepositoryImpl.observeTripStatus` nunca activa el canal Realtime

**Archivo:** `rideshare-android/core/src/main/kotlin/com/rideapp/core/data/repository/TripRepositoryImpl.kt`, líneas 73–91

**Evidencia:**
```kotlin
val channel: RealtimeChannel = supabase.realtime.channel("trip_status_$tripId")
return channel
    .postgresChangeFlow<PostgresAction.Update>(schema = "public") { ... }
    .mapNotNull { ... }
    .onCompletion { supabase.realtime.removeChannel(channel) }
```

No existe ninguna llamada `channel.subscribe()` en este archivo ni en ningún otro archivo del proyecto (confirmado por búsqueda exhaustiva). En supabase-kt 2.x, `postgresChangeFlow` registra listeners localmente pero la conexión WebSocket no se abre hasta que se llama a `subscribe()`. Sin esa llamada, el Flow devuelto nunca emite nada.

**Consecuencia visible para el usuario:** `SearchingDriverScreen` siempre espera los 2 minutos completos y luego muestra "Sin conductor disponible", incluso si un conductor acepta el viaje en Supabase. La funcionalidad central de Fase B — recibir la aceptación del conductor — es inoperable.

El propio SUMMARY (punto 5.4) reconoce el problema pero lo deja sin resolver.

**Corrección:** agregar la llamada a `subscribe()` antes de retornar el Flow:

```kotlin
override fun observeTripStatus(tripId: String): Flow<TripStatus> {
    val channel: RealtimeChannel = supabase.realtime.channel("trip_status_$tripId")
    val flow = channel
        .postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "trips"
            filter = "id=eq.$tripId"
        }
        .mapNotNull { update ->
            val statusValue = update.record["status"]
                ?.toString()
                ?.trim('"')
                ?: return@mapNotNull null
            TripStatus.fromString(statusValue)
        }
        .onCompletion {
            supabase.realtime.removeChannel(channel)
        }
    // Activar el canal antes de retornar el Flow
    viewModelScope.launch { channel.subscribe() }   // ← corrección
    return flow
}
```

Dado que `TripRepositoryImpl` no tiene un `CoroutineScope` propio, la alternativa más limpia es retornar un `callbackFlow` o mover la suscripción al `SearchingDriverViewModel` usando `launch { channel.subscribe() }` antes de coleccionar el flow.
