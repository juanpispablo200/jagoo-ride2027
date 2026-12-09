# Revisión de la Fase B — RideApp

## Evidencia por criterio

### 1. GOOGLE_MAPS_API_KEY — sin hardcoding ✅
- En `AndroidManifest.xml` el valor es `${GOOGLE_MAPS_API_KEY}` (placeholder de manifestPlaceholders).
- En `app-passenger/build.gradle.kts` la clave se lee de `local.properties` y se inyecta vía `buildConfigField` y `manifestPlaceholders`.
- En `DirectionsApiService.kt` y `SearchDestinationViewModel.kt` la clave se lee exclusivamente de `BuildConfig.GOOGLE_MAPS_API_KEY`.
- Búsqueda de patrón `AIza[0-9A-Za-z_-]{35}` en todo el árbol Android no encontró coincidencias.
- El único archivo con la cadena literal es `local.properties.example` con valor placeholder `your-google-maps-api-key-here`.

### 2. Dependencias de Maps ✅
`libs.versions.toml` contiene las 5 entradas nuevas:
- `maps-compose = "4.3.3"`, `play-services-maps = "18.2.0"`, `play-services-location = "21.2.0"`, `places = "3.4.0"`, `google-maps-utils = "3.8.0"`.

`core/build.gradle.kts` y `app-passenger/build.gradle.kts` declaran las 5 dependencias via alias. Además se añadió `kotlinx-coroutines-play-services` en ambos módulos para el `.await()` de GMS Tasks.

### 3. DTOs completos ✅
- `TripDto.kt`: `@Serializable`, 18 campos mapeados a las columnas SQL de `trips`, método `toTrip()` con conversión de enums.
- `FareConfigDto.kt`: `@Serializable`, 7 campos (`id`, `vehicle_type`, `base_fare`, `per_km`, `per_minute`, `minimum_fare`, `is_active`), método `toFareConfig()`.
- `WalletDto.kt`: `@Serializable`, 3 campos (`id`, `profile_id`, `balance`), método `toWallet()`.

### 4. Repositorios funcionales ✅
- `TripRepositoryImpl`: `createTrip` construye el JSON con todos los campos requeridos y llama `insert(...){select()}.decodeSingle<TripDto>()`. `cancelTrip` actualiza el status a `cancelled`. `observeTripStatus` usa `callbackFlow` con `channel.postgresChangeFlow<PostgresAction.Update>`, llama a `channel.subscribe()` antes de colectar, y limpia el canal en `awaitClose`. La suscripción Realtime está correctamente implementada.
- `FareRepositoryImpl`: `getFareConfig` hace `SELECT` completo; `calculateFare` repite el SELECT para evitar dependencia de estado.
- `WalletRepositoryImpl`: `getWalletBalance` delega el filtro al RLS de Supabase, retorna `wallet.balance`.

### 5. Use cases ✅
Existen y tienen implementación completa (no stubs):
- `CreateTripUseCase`, `CancelTripUseCase`, `ObserveTripStatusUseCase`
- `GetFareConfigUseCase`, `CalculateFareUseCase`
- `GetWalletBalanceUseCase`

Todos delegan directamente al repositorio correspondiente sin omisiones.

### 6. Pantalla Home ✅
`HomeScreen.kt` existe. Coordenadas Loja en `LOJA_CENTER = LatLng(-3.9985, -79.2047)`, zoom 14. La barra "¿A dónde vas?" es tappable via `Modifier.clickable { onNavigateToSearch() }`. El panel inferior muestra `uiState.recentDestinations`.

### 7. Pantalla SearchDestination ✅
`SearchDestinationScreen.kt` y `SearchDestinationViewModel.kt` existen. El autocomplete usa `FindAutocompletePredictionsRequest.builder().setCountries(listOf("EC"))` — restringido a Ecuador. Las sugerencias se muestran con debounce de 300 ms en tiempo real. El teclado aparece automáticamente vía `FocusRequester`.

### 8. Pantalla ConfirmPickup ✅
`ConfirmPickupScreen.kt` existe. El pin es un icono fijo en el centro de la pantalla (`Alignment.Center`); el mapa es draggable por debajo. Al dejar de mover la cámara (`cameraPositionState.isMoving == false`) se llama a `viewModel.onPickupMoved()` que ejecuta reverse geocoding con debounce de 400 ms. Se maneja tanto API 33+ (listener) como API < 33 (versión deprecated). El botón "Confirmar punto de partida" llama al callback con lat, lng y dirección.

### 9. Pantalla SelectService ✅
`SelectServiceScreen.kt` y `SelectServiceViewModel.kt` existen. El mapa muestra la ruta via `RoutePolyline` (polilínea azul #1A56DB obtenida de Directions API). Las tarifas se calculan llamando a `CalculateFareUseCase` que llama a `FareRepositoryImpl.calculateFare` que lee `fare_config` de Supabase; no hay valores hardcodeados. La validación de saldo se hace en la `ServiceCard` deshabilitando el chip "Saldo" si `walletBalance < fare`, y en `SelectServiceScreen` el botón `canConfirm` verifica `!balanceInvalid`.

### 10. Pantalla SearchingDriver ✅
`SearchingDriverScreen.kt` y `SearchingDriverViewModel.kt` existen. La suscripción Realtime se maneja mediante `ObserveTripStatusUseCase`. El timeout es exactamente 2 minutos (`withTimeout(120_000L)`); al expirar se llama a `cancelTripUseCase` y se muestra el mensaje de timeout. El botón "Cancelar" llama a `onCancelClicked()` que cancela el viaje y navega a Home.

### 11. Navegación ✅
`PassengerNavGraph.kt` conecta: `login → register → forgot_password → home → search_destination → confirm_pickup → select_service → searching_driver → active_trip`. La ruta `active_trip` tiene un placeholder "Viaje en curso — Fase C". Las rutas de Fase A (auth) permanecen intactas. El grafo no toca ninguna ruta de `app-driver/`.

### 12. DI actualizado ✅
`AppModule.kt` provee: `SupabaseClient`, `SessionPreferences`, `AuthRepository` + sus 6 use cases; `HttpClient`, `DirectionsApiService`; `TripRepository`, `FareRepository`, `WalletRepository`, `RecentDestinationsPreferences`; `CreateTripUseCase`, `CancelTripUseCase`, `ObserveTripStatusUseCase`, `GetFareConfigUseCase`, `CalculateFareUseCase`, `GetWalletBalanceUseCase`. Ningún provider fue omitido.

### 13. SUMMARY.md ✅
Existe en `.agents/tasks/rideapp-fase-b/SUMMARY.md`. Contiene los 5 puntos requeridos: (1) archivos creados/modificados, (2) cómo probar cada pantalla, (3) qué funciona sin credenciales vs. qué necesita credenciales reales, (4) qué queda para Fase C, (5) decisiones que requieren confirmación.

### 14. Sin modificaciones a supabase/ ni app-driver/ ✅
El listado de archivos de `supabase/` corresponde exactamente a la Fase A (migraciones, seed, funciones originales). Los archivos de `app-driver/` tampoco muestran archivos nuevos de Fase B. No hay evidencia de modificación de ninguno de los dos módulos.

### 15. Texto en español ✅
Cadenas visibles verificadas: "¿A dónde vas?", "Recientes", "No hay destinos recientes", "Punto de partida", "Confirmar punto de partida", "Elige tu servicio", "Efectivo", "Saldo", "Saldo insuficiente", "Solicitar Taxi/Moto", "Buscando conductor...", "Cancelar", "Sin conductor disponible", "Viaje en curso — Fase C". Todo en español.

### 16. Código completo ✅
Ningún archivo tiene `TODO`, `NotImplementedError`, body vacío ni stubs sin implementar que bloqueen funcionalidad. Todas las funciones tienen lógica real.

## Resultado

No se encontraron bloqueadores. Todos los 16 criterios se cumplen.
