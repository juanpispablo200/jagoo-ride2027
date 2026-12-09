# Resumen de la Fase B — Pedir viaje y mapa (app-passenger)

Commit: `fix: suscripción Realtime en observeTripStatus + kotlinx-coroutines-play-services`

---

## 1. Archivos creados y modificados

### Archivos modificados (revisión post-review)

| Archivo | Cambio |
|---|---|
| `rideshare-android/core/src/main/kotlin/com/rideapp/core/data/repository/TripRepositoryImpl.kt` | **Fix review finding HIGH**: `observeTripStatus()` reimplementado con `callbackFlow` que llama a `channel.subscribe()` antes de colectar; sin suscripción el WebSocket nunca se abría y el Flow nunca emitía. |
| `rideshare-android/gradle/libs.versions.toml` | Agregada la librería `kotlinx-coroutines-play-services` (extiende GMS Tasks con `.await()`) |
| `rideshare-android/core/build.gradle.kts` | Agregada dependencia `libs.kotlinx.coroutines.play.services` |
| `rideshare-android/app-passenger/build.gradle.kts` | Agregada dependencia `libs.kotlinx.coroutines.play.services` |

### Archivos modificados (Fase B base)

| Archivo | Cambio |
|---|---|
| `rideshare-android/gradle/libs.versions.toml` | Agregadas versiones y librerías de Google Maps (maps-compose 4.3.3, play-services-maps 18.2.0, play-services-location 21.2.0, places 3.4.0, android-maps-utils 3.8.0) |
| `rideshare-android/core/build.gradle.kts` | Agregadas las 5 dependencias de Maps |
| `rideshare-android/app-passenger/build.gradle.kts` | Agregadas las 5 dependencias de Maps + `buildConfigField("GOOGLE_MAPS_API_KEY")` + `manifestPlaceholders` |
| `rideshare-android/app-passenger/src/main/AndroidManifest.xml` | Permisos `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` + `<meta-data com.google.android.geo.API_KEY>` |
| `rideshare-android/app-passenger/.../di/AppModule.kt` | Providers para TripRepository, FareRepository, WalletRepository, RecentDestinationsPreferences, HttpClient, DirectionsApiService y todos los use cases nuevos |
| `rideshare-android/app-passenger/.../navigation/PassengerNavGraph.kt` | Grafo completo de Fase B (home, search_destination, confirm_pickup, select_service, searching_driver, active_trip) |
| `rideshare-android/local.properties.example` | Ya contenía `GOOGLE_MAPS_API_KEY` — sin cambio necesario |

### Archivos nuevos en `core/`

```
core/src/main/kotlin/com/rideapp/core/
├── data/
│   ├── local/preferences/
│   │   └── RecentDestinationsPreferences.kt       — DataStore "recent_destinations", máx 5 destinos
│   └── remote/
│       ├── dto/
│       │   ├── TripDto.kt                          — @Serializable, mapea tabla trips
│       │   ├── FareConfigDto.kt                   — @Serializable, mapea tabla fare_config
│       │   └── WalletDto.kt                       — @Serializable, mapea tabla wallets
│       └── repository/
│           ├── TripRepositoryImpl.kt              — INSERT trips, UPDATE cancelled, Realtime callbackFlow con subscribe()
│           ├── FareRepositoryImpl.kt              — SELECT fare_config, cálculo inline
│           └── WalletRepositoryImpl.kt            — SELECT wallets (RLS filtra por auth.uid)
├── domain/
│   ├── model/
│   │   ├── TripStatus.kt                          — Enum + fromString()
│   │   ├── PaymentMethod.kt                       — Enum CASH / BALANCE
│   │   ├── Trip.kt                                — Modelo de dominio
│   │   ├── FareConfig.kt                          — Modelo de dominio
│   │   ├── TripCreationData.kt                    — Payload del INSERT
│   │   ├── RecentDestination.kt                   — @Serializable para DataStore
│   │   └── Wallet.kt                              — Modelo de dominio
│   ├── repository/
│   │   ├── TripRepository.kt                      — Interface
│   │   ├── FareRepository.kt                      — Interface
│   │   └── WalletRepository.kt                    — Interface
│   └── usecase/
│       ├── trip/
│       │   ├── CreateTripUseCase.kt
│       │   ├── CancelTripUseCase.kt
│       │   └── ObserveTripStatusUseCase.kt
│       ├── fare/
│       │   ├── GetFareConfigUseCase.kt
│       │   └── CalculateFareUseCase.kt
│       └── wallet/
│           └── GetWalletBalanceUseCase.kt
└── ui/components/
    ├── MapComponent.kt                            — Composable RideAppMap (wrapper de GoogleMap)
    ├── RoutePolyline.kt                           — Composable GoogleMapComposable (Polyline azul #1A56DB)
    └── ServiceCard.kt                             — Tarjeta Taxi/Moto con selector de pago
```

### Archivos nuevos en `app-passenger/`

```
app-passenger/src/main/kotlin/com/rideapp/passenger/
├── data/remote/directions/
│   ├── DirectionsApiService.kt    — GET Directions API, parsea distancia/duración/polyline
│   └── DirectionsResult.kt        — data class (distanceKm, durationMin, encodedPolyline)
└── feature/
    ├── home/
    │   ├── HomeScreen.kt          — Mapa Loja, barra "¿A dónde vas?", recientes
    │   ├── HomeUiState.kt
    │   └── HomeViewModel.kt       — GPS con FusedLocationProvider, recientes de DataStore
    ├── search_destination/
    │   ├── SearchDestinationScreen.kt  — Autocomplete Places con debounce 300ms
    │   ├── SearchDestinationUiState.kt
    │   └── SearchDestinationViewModel.kt
    ├── confirm_pickup/
    │   ├── ConfirmPickupScreen.kt  — Pin fijo en centro + mapa draggable + reverse geocoding
    │   ├── ConfirmPickupUiState.kt
    │   └── ConfirmPickupViewModel.kt
    ├── select_service/
    │   ├── SelectServiceScreen.kt  — Mapa con ruta, dos ServiceCard, botón solicitar
    │   ├── SelectServiceUiState.kt
    │   └── SelectServiceViewModel.kt
    └── searching_driver/
        ├── SearchingDriverScreen.kt  — Animación pulso, timeout 2 min, cancelar
        ├── SearchingDriverUiState.kt
        └── SearchingDriverViewModel.kt
```

---

## 2. Cómo probar cada pantalla

### Prerequisito
1. Copia `local.properties.example` → `local.properties` y rellena las tres claves.
2. Abre el proyecto en Android Studio Hedgehog+ y sincroniza Gradle.
3. Ejecuta `app-passenger` en un emulador con Google Play Services (API 26+).

### Flujo completo

| Paso | Pantalla | Qué verificar |
|---|---|---|
| 1 | **Login** | Ingresar con un usuario de pasajero creado en Fase A |
| 2 | **Home** | Mapa centrado en Loja; tras conceder permiso de ubicación, el marcador se mueve a tu GPS; la barra superior muestra "¿A dónde vas?" |
| 3 | **Búsqueda destino** | Escribir un lugar (ej. "Mall del Sur Loja") → aparecen sugerencias de Places API; tocar una sugerencia |
| 4 | **Confirmar partida** | Mapa con pin naranja centrado; mover el mapa actualiza la dirección (reverse geocoding); pulsar "Confirmar punto de partida" |
| 5 | **Selección de servicio** | Ruta dibujada en azul; aparecen tarjetas Taxi y Moto con precio calculado; selector Efectivo/Saldo; pulsar la tarjeta y luego "Solicitar Taxi/Moto" |
| 6 | **Buscando conductor** | Animación de pulso; botón Cancelar funcional; con Realtime configurado, navega a `active_trip` al aceptar el viaje; tras 2 min sin conductor aparece mensaje de timeout |
| 7 | **Viaje en curso** | Placeholder "Viaje en curso — Fase C" (se implementa en Fase C) |

### Prueba del Realtime (canal Realtime ahora funciona)
Con Supabase configurado:
1. El pasajero crea un viaje → queda en estado `searching_driver`.
2. Desde el panel Supabase (o la app del conductor en Fase C), actualiza `status = 'accepted'` en la fila del viaje.
3. La pantalla `SearchingDriverScreen` debe navegar automáticamente a `active_trip`.

### Prueba del timeout
Con Supabase configurado, crea un viaje pero no cambies el estado → la pantalla muestra el mensaje de timeout a los 2 minutos y cancela el viaje automáticamente.

### Prueba del saldo insuficiente
Asegúrate de que el saldo de la wallet del usuario de prueba sea menor al precio del viaje → el chip "Saldo" aparece deshabilitado con el mensaje.

---

## 3. Qué necesita credenciales reales vs. qué funciona sin ellas

### Sin credenciales (funciona en frío)

| Componente | Comportamiento |
|---|---|
| Pantallas de Auth (Fase A) | Login/registro muestran el UI, llaman a Supabase y muestran error de red en español |
| HomeScreen | Muestra el mapa con centro Loja; sin GPS real, no mueve el marcador |
| SearchDestinationScreen | El campo de texto funciona; sin `GOOGLE_MAPS_API_KEY`, Places devuelve error silencioso |
| ConfirmPickupScreen | El mapa se muestra; reverse geocoding devuelve las coordenadas como texto si Geocoder falla |
| SelectServiceScreen | Spinner permanente (Directions API y Supabase fallan) |
| SearchingDriverScreen | UI completa visible; el timeout de 2 min funciona; el Realtime no emite sin Supabase |

### Necesita credenciales reales

| Función | Credencial requerida |
|---|---|
| Autocomplete de destinos | `GOOGLE_MAPS_API_KEY` con Places API habilitada |
| Ruta en el mapa + precio | `GOOGLE_MAPS_API_KEY` con Directions API habilitada + Supabase con tabla `fare_config` poblada |
| Crear viaje real | `SUPABASE_URL` + `SUPABASE_ANON_KEY` + usuario autenticado |
| Realtime "conductor aceptó" | Supabase con Realtime habilitado + app-driver actualizando el estado |
| Saldo de la wallet | Supabase con tabla `wallets` y fila del usuario |

---

## 4. Qué queda para Fase C

| Funcionalidad | Notas |
|---|---|
| **Viaje en curso** (`active_trip`) | Ubicación del conductor en tiempo real (canal `trip_locations`), mostrar placa, calificación, botón llamar/chat, botón SOS |
| **App del conductor** | Botón En línea/Desconectado, solicitud entrante con timer 15 s, botones Llegué/Iniciar/Finalizar |
| **Asignación de conductor** | Edge Function `assign-driver` (nearest first, fallback secuencial, FCM push) |
| **Ubicación GPS del conductor** | Broadcast cada 3-5 s al canal `trip_locations` |
| **Notificaciones push** | Firebase Cloud Messaging para aceptación del viaje, llegada del conductor, etc. |
| **Estados post-aceptación** | `driver_arrived`, `in_progress`, `completed` con sus timestamps |

---

## 5. Decisiones que requieren confirmación antes de Fase C

### 5.1 Estrategia de asignación de conductor
La Edge Function `assign-driver` aún no existe. ¿La app del conductor debe recibir la solicitud vía FCM (requiere configurar Firebase), o prefieres empezar con polling cada 5 s desde la app del conductor hasta que se integre FCM?

### 5.2 Tiempo de llegada estimado en las tarjetas
Las `ServiceCard` muestran valores fijos (Taxi: ~5 min, Moto: ~3 min). Para hacerlo dinámico en Fase C se necesita calcular la distancia entre el conductor más cercano y el pasajero. ¿Confirmas que estos valores placeholder son aceptables para Fase B?

### 5.3 Inicializar Places una sola vez
`Places.initialize()` se llama dentro de `SearchDestinationViewModel.init` si no está inicializado. Si la app crece, puede ser más limpio moverlo a `PassengerApp.onCreate()`. Por ahora funciona correctamente; se puede mover en Fase C/D.
