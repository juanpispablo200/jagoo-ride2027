# Resumen de la Fase C — App del conductor y asignación en tiempo real

Commit: `feat: Fase C completa — asignación FCM, LocationBroadcastService, pantallas conductor y pasajero`

**Estado de la revisión: APROBADO** (`review.json` → `"verdict": "APPROVED"`, sin findings pendientes).
Corrección aplicada antes del cierre: las tres llamadas `btoa()` en `getFcmAccessToken()` de `assign-driver/index.ts` fueron reemplazadas por `toBase64Url()` (Base64URL per RFC 7519: `+` → `-`, `/` → `_`, padding `=` eliminado), necesario para que el JWT que autentica contra FCM sea válido.

---

## 1. Archivos creados y modificados

### Parte 1 — Migraciones SQL

| Archivo | Cambio |
|---|---|
| `supabase/migrations/20240101000016_trip_assignments.sql` | Tabla `trip_assignments` con RLS: el conductor ve y actualiza sus propias asignaciones; admin ve todas |
| `supabase/migrations/20240101000017_trip_status_update.sql` | Agrega valor `no_driver_found` al enum `trip_status` |

### Parte 2 — Edge Function `assign-driver`

| Archivo | Cambio |
|---|---|
| `supabase/functions/assign-driver/index.ts` | Implementación real: obtiene token FCM con Web Crypto API (Deno), notifica conductores en radio 5 km → 10 km, espera 15 s por respuesta, maneja fallback secuencial |

### Parte 3 — Edge Function `process-payment`

| Archivo | Cambio |
|---|---|
| `supabase/functions/process-payment/index.ts` | Implementación real: llama a `process_trip_payment` SQL RPC, actualiza estado a `completed` |

### Parte 4 — Dependencias Android

| Archivo | Cambio |
|---|---|
| `rideshare-android/gradle/libs.versions.toml` | Agrega `firebase-bom = "33.1.0"`, `firebase-bom`, `firebase-messaging-ktx`, `firebase-analytics-ktx`, plugin `google-services = "4.4.2"`, `supabase-functions` |
| `rideshare-android/build.gradle.kts` | Agrega `alias(libs.plugins.google.services) apply false` |
| `rideshare-android/app-driver/build.gradle.kts` | Agrega plugin `google-services`, Firebase BOM + messaging + analytics, Maps, `kotlinx-coroutines-play-services`, `supabase-functions`, `GOOGLE_MAPS_API_KEY` en BuildConfig y manifestPlaceholders |
| `rideshare-android/app-passenger/build.gradle.kts` | Agrega plugin `google-services`, Firebase BOM + messaging + analytics |

### Parte 5 — google-services.json placeholders

| Archivo | Contenido |
|---|---|
| `rideshare-android/app-driver/google-services.json` | Placeholder JSON válido para `com.rideapp.driver`; reemplazar con archivo real de Firebase Console |
| `rideshare-android/app-passenger/google-services.json` | Placeholder JSON válido para `com.rideapp.passenger`; reemplazar con archivo real de Firebase Console |

### Parte 6 — app-driver: nuevas pantallas y servicios

| Archivo | Propósito |
|---|---|
| `core/.../domain/model/TripRequest.kt` | Modelo de solicitud de viaje para el conductor |
| `core/.../domain/model/DriverTripState.kt` | Enum de estados del flujo del conductor |
| `core/.../data/remote/dto/TripAssignmentDto.kt` | DTO `@Serializable` para la tabla `trip_assignments` |
| `core/.../data/remote/SupabaseClientProvider.kt` | **Modificado**: agrega clase `SupabaseClientProvider(val client)` y plugin `Functions` |
| `core/build.gradle.kts` | **Modificado**: agrega `supabase-functions` |
| `app-driver/.../service/LocationBroadcastService.kt` | Servicio en primer plano (`foregroundServiceType="location"`): inserta en `trip_locations` durante viaje activo, broadcast al canal del conductor cuando está en línea sin viaje, actualiza `drivers.current_lat/lng` |
| `app-driver/.../service/DriverFirebaseMessagingService.kt` | Recibe FCM `trip_request` → lanza `MainActivity` con extras; `onNewToken` guarda token en `profiles` |
| `app-driver/.../feature/status/DriverStatusViewModel.kt` | Carga datos del conductor, calcula ganancias del día, actualiza FCM token, toggle En línea/Desconectado con inicio/parada de `LocationBroadcastService` |
| `app-driver/.../feature/status/DriverStatusScreen.kt` | Mapa de Loja, card con toggle animado En línea/Desconectado, card inferior con ganancias |
| `app-driver/.../feature/trip_request/TripRequestViewModel.kt` | Carga solicitud de viaje, timer regresivo 15 s, acepta/rechaza y actualiza `trips` y `trip_assignments` |
| `app-driver/.../feature/trip_request/TripRequestScreen.kt` | Card centrada con timer circular, precio, origen/destino, tipo de vehículo, botones Aceptar/Rechazar |
| `app-driver/.../feature/active_trip/DriverActiveTripViewModel.kt` | Carga viaje activo, suscripción Realtime a cambios, Llegué/Iniciar/Finalizar con timestamps, invoca Edge Function `process-payment` |
| `app-driver/.../feature/active_trip/DriverActiveTripScreen.kt` | Mapa con card inferior: secuencia Llegué → Iniciar → Finalizar según estado |
| `app-driver/.../feature/rating/DriverRatingPlaceholderScreen.kt` | Pantalla "¡Viaje completado!" placeholder para Fase D |
| `app-driver/.../navigation/DriverNavGraph.kt` | **Reemplazado**: agrega rutas `driver_status`, `trip_request/{...}`, `driver_active_trip/{tripId}`, `driver_rating`; `home` redirige a `driver_status` |
| `app-driver/src/main/AndroidManifest.xml` | **Modificado**: permisos de ubicación y notificaciones, `LocationBroadcastService` con `foregroundServiceType="location"`, `DriverFirebaseMessagingService`, meta-data Google Maps |
| `app-driver/.../di/AppModule.kt` | **Modificado**: agrega `provideSupabaseClientProvider()` |

### Parte 7 — app-passenger: ActiveTripScreen real y FCM

| Archivo | Propósito |
|---|---|
| `app-passenger/.../feature/active_trip/ActiveTripViewModel.kt` | Carga viaje y datos del conductor, suscripción Realtime a estado del viaje y ubicación del conductor |
| `app-passenger/.../feature/active_trip/ActiveTripScreen.kt` | Mapa con marcador del conductor en tiempo real, estado del viaje en chip superior, card inferior con avatar, nombre, estrellas, placa, botones Llamar/Chat/SOS |
| `app-passenger/.../navigation/PassengerNavGraph.kt` | **Modificado**: reemplaza `ActiveTripPlaceholder` con `ActiveTripScreen` real; agrega ruta `rating_placeholder` |
| `app-passenger/.../service/PassengerFirebaseMessagingService.kt` | Recibe FCM y muestra notificación del sistema; `onNewToken` guarda token en `profiles` |
| `app-passenger/src/main/AndroidManifest.xml` | **Modificado**: agrega permiso `POST_NOTIFICATIONS` y `PassengerFirebaseMessagingService` |
| `app-passenger/.../PassengerApp.kt` | **Modificado**: mueve `Places.initialize()` a `onCreate()` |
| `app-passenger/.../feature/search_destination/SearchDestinationViewModel.kt` | **Modificado**: elimina `Places.initialize()` del `init` (ahora en `PassengerApp`) |
| `app-passenger/.../di/AppModule.kt` | **Modificado**: agrega `provideSupabaseClientProvider()` |

---

## 2. Cómo probar cada feature

### Prerequisito
1. Copia `local.properties.example` → `local.properties` y rellena las tres claves.
2. Reemplaza ambos `google-services.json` con los archivos reales de Firebase Console.
3. Abre el proyecto en Android Studio Hedgehog+ y sincroniza Gradle.
4. Aplica las migraciones en Supabase: `supabase db push` o desde la consola SQL.

### Toggle En línea/Desconectado (app-driver)
1. Inicia sesión con un conductor aprobado.
2. Verifica que `DriverStatusScreen` aparece con el toggle en "Desconectado".
3. Activa el toggle → el sistema pide permiso de ubicación → aparece la notificación persistente "En línea — buscando viajes".
4. En Supabase, verifica que `drivers.is_online = true` y que `current_lat/lng` se actualizan cada ~3 s.
5. Desactiva el toggle → la notificación desaparece y `is_online = false`.

### Solicitud de viaje (flujo completo)
1. Pasajero solicita un viaje desde `SelectServiceScreen`.
2. La Edge Function `assign-driver` se invoca (desde la app del pasajero o manualmente con `curl`).
3. El conductor recibe una notificación FCM → `MainActivity` se abre con `TripRequestScreen`.
4. El conductor tiene 15 s para aceptar o rechazar.
5. Si acepta: el viaje cambia a `accepted`, la app del conductor navega a `DriverActiveTripScreen`, la app del pasajero navega a `ActiveTripScreen`.

### Viaje activo (conductor)
1. Pulsar "Llegué al pasajero" → estado cambia a `driver_arrived`.
2. Pulsar "Iniciar viaje" → estado cambia a `in_progress`, `LocationBroadcastService` empieza a insertar en `trip_locations`.
3. Pulsar "Finalizar viaje" → se invoca Edge Function `process-payment` → estado `completed`, navega a `DriverRatingPlaceholderScreen`.

### Viaje activo (pasajero)
1. Después de que el conductor acepte el viaje, la app navega a `ActiveTripScreen`.
2. El marcador del conductor se mueve en el mapa en tiempo real (canal Realtime `trip_locations`).
3. El chip superior cambia de "Conductor en camino" → "Conductor llegó" → "Viaje en curso".
4. Al completarse el viaje, navega a `RatingPlaceholderScreen`.
5. Los botones Llamar (marca el teléfono del conductor) y SOS (marca 911) funcionan sin Supabase.

---

## 3. Qué necesita Firebase real vs. qué funciona sin él

### Sin Firebase real (funciona en frío)

| Componente | Comportamiento |
|---|---|
| `DriverStatusScreen` | Toggle y mapa visibles; toggle falla silenciosamente al llamar a Supabase |
| `TripRequestScreen` | UI completa visible; el timer de 15 s funciona |
| `DriverActiveTripScreen` | Botones secuenciales visibles; operaciones fallan al llamar a Supabase |
| `ActiveTripScreen` | Mapa con centro Loja; sin Realtime el marcador no se mueve |
| Notificaciones FCM | No llegan sin `google-services.json` real y proyecto Firebase configurado |

### Necesita Firebase real

| Función | Requisito |
|---|---|
| Recibir solicitudes de viaje en tiempo real | Firebase project + `google-services.json` real + FCM habilitado |
| Envío de notificaciones desde Edge Function | Variable de entorno `FIREBASE_SERVICE_ACCOUNT_JSON` en Supabase |
| Token FCM persistido en `profiles` | Firebase project configurado en la app |
| Ubicación del conductor en el mapa del pasajero | Supabase Realtime habilitado en tabla `trip_locations` |

---

## 4. Qué queda para Fase D

| Funcionalidad | Notas |
|---|---|
| **Calificación mutua** | `DriverRatingPlaceholderScreen` y `RatingPlaceholderScreen` marcan el lugar |
| **Historial de viajes** | Tabla `trips` ya existe; falta la pantalla de listado |
| **Billetera** | Tabla `wallets` y `wallet_transactions` ya existen; falta UI de recarga y movimientos |
| **Panel web de administración** | Aprobar/bloquear conductores, ver viajes activos, configurar tarifas |
| **Chat en viaje** | Botón "Chat" en `ActiveTripScreen` está conectado a `/* Fase D */` |
| **Ganancias semanales del conductor** | `DriverStatusScreen` solo muestra ganancias del día |
| **Notificaciones push al pasajero** | `PassengerFirebaseMessagingService` está listo; falta el envío desde Edge Functions |

---

## 5. Decisiones que requieren confirmación antes de Fase D

### 5.1 Estrategia de calificación
La calificación es mutua (pasajero califica al conductor y viceversa). ¿Ambas calificaciones deben aparecer en la misma pantalla post-viaje, o en pantallas separadas?

### 5.2 Sistema de chat
¿El chat en viaje debe ser en tiempo real (Supabase Realtime Broadcast), o un chat básico con historial en base de datos?

### 5.3 Recarga de saldo
¿La recarga de saldo de la billetera debe integrarse con un pasarela de pago real (Stripe, PayPal), o implementar un flujo manual de administrador que aprueba recargas?

### 5.4 Panel web de administración
¿El panel web va en Next.js 14 (como estaba planificado en la arquitectura), o prefieres un panel directamente en Supabase Studio para agilizar?

### 5.5 Notificaciones al pasajero desde Edge Functions
La Edge Function `assign-driver` actualmente solo notifica al conductor. Para notificar al pasajero (conductor aceptó, llegó, viaje completado) se necesita el `fcm_token` del pasajero y una llamada FCM adicional. ¿Lo agrego antes de continuar con Fase D?
