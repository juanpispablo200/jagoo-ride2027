# Resumen de la Fase D — Calificaciones, Billetera, Historial, Chat, Notificaciones y Panel Admin Completo

Commit: `fix: Fase D — corregir 11 findings del review`

---

## 1. Archivos creados y modificados

### Parte 1 — Calificaciones

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/Rating.kt` | Modelo de dominio para calificaciones |
| `core/.../data/remote/dto/RatingDto.kt` | DTO `@Serializable` para tabla `ratings` |
| `core/.../domain/repository/RatingRepository.kt` | Interface: `submitRating`, `getRatingsForUser` |
| `core/.../data/repository/RatingRepositoryImpl.kt` | **Fix**: scope externo `cleanupScope` para `removeChannel` en `awaitClose` |
| `core/.../domain/usecase/rating/SubmitRatingUseCase.kt` | Use case: enviar calificación |
| `core/.../domain/usecase/rating/GetUserRatingsUseCase.kt` | Use case: obtener calificaciones de un usuario |
| `app-passenger/.../feature/rating/RatingUiState.kt` | Estado de la pantalla de calificación |
| `app-passenger/.../feature/rating/RatingScreen.kt` | Pantalla real: 5 estrellas interactivas, comentario, enviar/omitir |
| `app-passenger/.../feature/rating/RatingViewModel.kt` | ViewModel con `SubmitRatingUseCase` |
| `app-driver/.../feature/rating/DriverRatingScreen.kt` | Pantalla real del conductor: califica al pasajero |
| `app-driver/.../feature/rating/DriverRatingUiState.kt` | Estado de la pantalla del conductor |
| `app-driver/.../feature/rating/DriverRatingViewModel.kt` | ViewModel del conductor |
| `app-passenger/.../navigation/PassengerNavGraph.kt` | **Fix**: agrega ruta `search_destination/{presetDestination}` para "Repetir viaje" pre-llenado |
| `app-driver/.../navigation/DriverNavGraph.kt` | Ruta `driver_rating` con tripId, passengerProfileId, passengerName |

### Parte 2 — Billetera

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/WalletTransaction.kt` | Modelo de transacción de billetera |
| `core/.../data/remote/dto/WalletTransactionDto.kt` | DTO `@Serializable` para `wallet_transactions` |
| `core/.../domain/repository/WalletRepository.kt` | **Fix**: agrega `getEarningsBetween(from, to)` para cálculo server-side |
| `core/.../data/repository/WalletRepositoryImpl.kt` | **Fix**: implementa `getEarningsBetween` con rango de fechas (`gte`/`lt`) |
| `core/.../domain/repository/TopUpRepository.kt` | Interface: `submitTopUpRequest` |
| `core/.../data/remote/dto/TopUpRequestDto.kt` | DTO `@Serializable` para `top_up_requests` |
| `core/.../data/repository/TopUpRepositoryImpl.kt` | Implementación: INSERT en `top_up_requests` |
| `app-passenger/.../feature/wallet/WalletUiState.kt` | Estado de la pantalla de billetera |
| `app-passenger/.../feature/wallet/WalletScreen.kt` | Pantalla: saldo, lista de transacciones paginada, botón Recargar |
| `app-passenger/.../feature/wallet/WalletViewModel.kt` | ViewModel con balance + transacciones paginadas |
| `app-passenger/.../feature/wallet/TopUpRequestScreen.kt` | Pantalla: formulario de recarga con validación |
| `app-passenger/.../feature/wallet/TopUpRequestViewModel.kt` | ViewModel: validación de monto, INSERT en `top_up_requests` |
| `app-driver/.../feature/earnings/EarningsUiState.kt` | Estado de ganancias del conductor |
| `app-driver/.../feature/earnings/EarningsScreen.kt` | Pantalla: saldo, hoy/semana/mes, lista de ganancias |
| `app-driver/.../feature/earnings/EarningsViewModel.kt` | **Fix**: usa `getEarningsBetween` server-side para hoy/semana/mes (evita subestimación por paginación) |
| `supabase/migrations/20240101000018_top_up_requests.sql` | Tabla `top_up_requests` con RLS (solo crea tabla nueva) |

### Parte 3 — Historial de viajes

| Archivo | Cambio |
|---|---|
| `core/.../domain/repository/TripRepository.kt` | Agrega `getPassengerTripHistory(limit, offset)` |
| `core/.../data/repository/TripRepositoryImpl.kt` | **Fix HIGH**: elimina segunda declaración duplicada de la clase; `cleanupScope` externo para `removeChannel` |
| `core/.../domain/usecase/trip/GetTripHistoryUseCase.kt` | Use case de historial de viajes |
| `app-passenger/.../feature/trip_history/TripHistoryUiState.kt` | Estado del historial |
| `app-passenger/.../feature/trip_history/TripHistoryScreen.kt` | **Fix LOW**: "Repetir viaje" ahora pasa el destino como argumento de navegación |
| `app-passenger/.../feature/trip_history/TripHistoryViewModel.kt` | ViewModel con paginación de 20 registros |
| `app-passenger/.../feature/search_destination/SearchDestinationScreen.kt` | **Fix**: agrega parámetro `presetQuery` para pre-llenar destino al repetir viaje |

### Parte 4 — Chat en viaje

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/ChatMessage.kt` | Modelo de mensaje de chat |
| `core/.../feature/chat/ChatViewModel.kt` | **Fix MEDIUM**: verifica pertenencia al viaje antes de suscribirse al canal (RLS + comprobación de passenger_id/driver profile_id); expone `error: StateFlow` |
| `app-passenger/.../feature/chat/ChatScreen.kt` | **Fix**: muestra mensaje de error si el usuario no tiene acceso al viaje |
| `app-driver/.../feature/chat/ChatScreen.kt` | **Fix**: ídem, título "Chat con el pasajero" |

### Parte 5 — Notificaciones FCM

| Archivo | Cambio |
|---|---|
| `supabase/functions/notify-trip-status/index.ts` | **Fix LOW**: lee `FIREBASE_SERVICE_ACCOUNT_JSON` sin `!`, degrada a "sin notificación" (200) si falta la variable |
| `supabase/functions/assign-driver/index.ts` | **Fix**: elimina `const FIREBASE_SERVICE_ACCOUNT_JSON = Deno.env.get(...)!`; lee con guard dentro de `findAndAssignDriver` |
| `app-driver/.../feature/active_trip/DriverActiveTripViewModel.kt` | Llama a `notify-trip-status` al presionar "Llegué" y "Finalizar" |

### Parte 6 — Panel admin Next.js

| Archivo | Cambio |
|---|---|
| `admin-panel/src/actions/users.ts` | **Fix HIGH**: agrega `requireAdmin()` (verifica sesión + rol) antes de cada operación |
| `admin-panel/src/actions/reports.ts` | **Fix HIGH**: agrega `requireAdmin()`; valida `status` contra enum `ReportStatus` |
| `admin-panel/src/actions/top-ups.ts` | **Fix HIGH**: agrega `requireAdmin()`; firma `approveTopUp` recibe solo `requestId` (el RPC deriva user_id/amount de la fila) |
| `admin-panel/src/components/top-ups/TopUpsTable.tsx` | **Fix LOW**: `handleApprove` con try/catch y estado `approveError` visible; `RejectModal` ídem |
| `admin-panel/src/components/users/UsersTable.tsx` | **Fix**: `handleToggleActive` con resultado y estado `actionError` visible |
| `admin-panel/src/components/reports/ReportsTable.tsx` | **Fix**: `handleSave` con try/catch |
| `admin-panel/src/app/(admin)/dashboard/` | Movido bajo `(admin)/dashboard/` → URL real `/dashboard/page` |
| `admin-panel/src/app/(admin)/dashboard/trips/` | **Fix HIGH**: movido desde `(admin)/trips/` → URL real `/dashboard/trips` |
| `admin-panel/src/app/(admin)/dashboard/trips/[id]/` | Detalle de viaje en `/dashboard/trips/[id]` |
| `admin-panel/src/app/(admin)/dashboard/users/` | **Fix HIGH**: movido → URL real `/dashboard/users` |
| `admin-panel/src/app/(admin)/dashboard/reports/` | **Fix HIGH**: movido → URL real `/dashboard/reports` |
| `admin-panel/src/app/(admin)/dashboard/top-ups/` | **Fix HIGH**: movido → URL real `/dashboard/top-ups` |
| `admin-panel/src/app/(admin)/dashboard/drivers/` | Movido para consistencia |
| `admin-panel/src/app/(admin)/dashboard/fare-config/` | Movido para consistencia |
| `supabase/migrations/20240101000019_approve_top_up_rpc.sql` | **Fix HIGH**: firma cambia a `(p_request_id UUID)` — user_id y amount se derivan de la fila; chequea llamador (service_role o admin); verifica `status = 'pending'`; `REVOKE EXECUTE FROM authenticated, anon` |
| `supabase/migrations/20240101000020_find_nearby_drivers_params.sql` | **Fix LOW**: agrega `WHERE distance_km <= radius_km` en CTE para radio exacto (antes solo bounding box, ~1.4x el radio) |
| `README.md` | Fase D marcada ✅, checklist de verificación, sección Firebase |

---

## 2. Decisiones de implementación por finding

| Finding | Solución adoptada |
|---|---|
| **TripRepositoryImpl duplicado** | Eliminada la segunda declaración (líneas 127–fin). La primera copia es la completa con `getPassengerTripHistory`. |
| **RPC approve_top_up_request inseguro** | Firma reducida a `(p_request_id UUID)`. Chequeo de llamador al inicio (service_role JWT claim o `auth.user_role() = 'admin'`). Verifica `status = 'pending'` antes de modificar nada. `REVOKE EXECUTE FROM authenticated, anon`. |
| **Server Actions sin auth** | Todas las acciones del panel ahora llaman a `requireAdmin()` al inicio: crea cliente con cookies, llama `getUser()`, verifica `role = 'admin'`. |
| **Rutas del panel inalcanzables** | Páginas movidas de `(admin)/trips\|users\|reports\|top-ups` a `(admin)/dashboard/trips\|users\|reports\|top-ups`. Las URLs reales ahora coinciden con los hrefs del Sidebar. `revalidatePath('/dashboard/...')` invalida rutas reales. |
| **Ganancias subestimadas** | `EarningsViewModel` usa `getEarningsBetween(from, to)` para cada período, que trae todas las transacciones del rango vía postgrest sin límite de página. |
| **Leak de canales Realtime** | `TripRepositoryImpl` y `RatingRepositoryImpl` usan `cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)` que sobrevive a la cancelación del `callbackFlow`. |
| **Canal de chat sin control de pertenencia** | `ChatViewModel.start()` consulta la fila del viaje (filtrada por RLS: solo el pasajero o conductor la ve), verifica que `passenger_id` o `drivers.profile_id` coincida con `auth.uid()`. Si no hay membresía, emite `error` y no abre el canal. Las `ChatScreen` de ambas apps muestran el mensaje de error. |
| **Aprobación sin feedback de error** | `TopUpsTable.handleApprove` tiene try/catch completo y estado `approveError` visible sobre la tabla. `RejectModal` ídem. |
| **Estado de reporte sin validar** | `updateReportStatus` valida contra la lista `['open','in_review','resolved','dismissed']` y retorna error 400 si el valor no es válido. |
| **Radio de búsqueda aproximado** | `find_nearby_drivers` ahora usa CTE, calcula `distance_km`, y filtra `WHERE distance_km <= radius_km` antes del `ORDER BY`. |
| **notify-trip-status sin guard** | Lee `FIREBASE_SERVICE_ACCOUNT_JSON` con `Deno.env.get(...)` (sin `!`); si es undefined, retorna `{success:true, reason:'Sin configuración FCM'}` con status 200. `assign-driver` hace lo mismo: continúa la asignación sin FCM si falta la variable. |
| **Repetir viaje sin destino** | `SearchDestinationScreen` acepta `presetQuery?: String`, `PassengerNavGraph` agrega ruta `search_destination/{presetDestination}`, y `TripHistoryScreen.onRepeatTrip` navega a esa ruta con el `destinationAddress` del viaje. |

---

## 3. Cómo probar cada feature

### Calificación pasajero → conductor
1. Completar un viaje como pasajero.
2. App navega a `RatingScreen` con nombre y foto del conductor.
3. Seleccionar estrellas (1-5), opcionalmente escribir comentario.
4. "Enviar calificación" → INSERT en `ratings`; trigger actualiza `drivers.avg_rating`.
5. "Omitir" → navega al Home sin insertar.

### Calificación conductor → pasajero
1. Conductor finaliza viaje → navega a `DriverRatingScreen`.
2. Seleccionar estrellas y "Enviar" → INSERT con `rater_id=conductor`.

### Billetera (pasajero)
1. Navegar a Billetera desde el Home.
2. Ver saldo y últimas 20 transacciones con tipo, monto (+/-), fecha.
3. "Recargar saldo" → formulario con validación (1-100 USD), selector de método.
4. "Solicitar recarga" → INSERT en `top_up_requests` + mensaje de confirmación.

### Aprobar recarga (admin)
1. Panel admin → `/dashboard/top-ups` → filtrar "Pendientes".
2. "Aprobar" → llama `approveTopUp(requestId)` server action.
3. La server action verifica sesión admin → llama RPC `approve_top_up_request(p_request_id)`.
4. RPC verifica status=pending, actualiza wallet + inserta transacción + marca approved. Atómico.

### Ganancias (conductor)
1. `DriverStatusScreen` → "Ver ganancias".
2. Ve saldo, ganancias hoy/semana/mes (agregadas server-side), lista de `trip_earning`.

### Historial de viajes (pasajero)
1. Home → Historial.
2. Lista paginada con badges de estado, tipo, monto.
3. En viajes completados: "Repetir viaje" → abre `SearchDestinationScreen` con el destino pre-llenado.

### Chat en viaje
1. Durante viaje activo, presionar "Chat".
2. Sistema verifica membresía (RLS + comprobación de IDs). Si no es parte del viaje: mensaje de error.
3. Chat en tiempo real (Broadcast). Propios a la derecha (azul), otros a la izquierda (gris).
4. Mensajes en memoria — se pierden al cerrar.

### Notificaciones FCM
1. Conductor acepta viaje → pasajero recibe "Conductor en camino".
2. Conductor presiona "Llegué" → pasajero recibe "Tu conductor llegó".
3. Conductor finaliza viaje → pasajero recibe "Viaje completado. ¡Califica!".
4. Sin `FIREBASE_SERVICE_ACCOUNT_JSON` configurada: las notificaciones se omiten silenciosamente (HTTP 200).

---

## 4. Checklist completo del proyecto

### Fase A — Base de datos y auth
- [x] 20+ migraciones SQL ejecutan sin errores
- [x] RLS en todas las tablas
- [x] Wallets solo modificables con service_role
- [x] Trigger: conductor no puede poner is_online=true si status != 'approved'
- [x] Login y registro de pasajero y conductor
- [x] Pantalla "Pendiente de aprobación" para conductores
- [x] Panel admin: aprobar/bloquear conductores

### Fase B — Pedir viaje
- [x] Google Maps y Google Places integrados
- [x] Home con mapa y buscador
- [x] Confirmar punto de partida
- [x] Selección de servicio con precio calculado
- [x] Pantalla "Buscando conductor" con timeout
- [x] Realtime para transición a viaje activo

### Fase C — App del conductor y FCM
- [x] DriverStatusScreen con toggle En línea/Desconectado
- [x] LocationBroadcastService
- [x] Edge Function assign-driver
- [x] TripRequestScreen con timer
- [x] DriverActiveTripScreen: Llegué → Iniciar → Finalizar
- [x] Edge Function process-payment
- [x] ActiveTripScreen con conductor en tiempo real

### Fase D — Funcionalidades completas
- [x] Calificación pasajero → conductor
- [x] Calificación conductor → pasajero
- [x] Billetera: saldo + transacciones paginadas
- [x] Solicitud de recarga con validación
- [x] Admin aprueba/rechaza recargas con RPC atómica y segura
- [x] Ganancias del conductor (server-side, todas las páginas)
- [x] Historial de viajes del pasajero (paginado, repetir viaje pre-llena destino)
- [x] Chat Realtime Broadcast (en memoria, con verificación de pertenencia)
- [x] FCM: conductor acepta, llega y finaliza notifica al pasajero
- [x] FCM: degrada silenciosamente si falta configuración
- [x] Panel admin: viajes con filtros y Realtime en URLs reales
- [x] Panel admin: usuarios con activar/desactivar (con auth guard)
- [x] Panel admin: reportes con edición de estado (con auth guard + validación enum)
- [x] Panel admin: recargas pendientes (con auth guard, RPC segura)
- [x] Panel admin: dashboard con métricas en tiempo real
- [x] Server Actions con `requireAdmin()` en todas las actions del panel

---

## 5. Instrucciones para Firebase

### google-services.json
1. Ve a https://console.firebase.google.com/
2. Crea un nuevo proyecto o usa uno existente.
3. Ve a Configuración del proyecto → Tus apps.
4. Para app-passenger:
   - Haz clic en 'Agregar app' → Android.
   - Package name: `com.rideapp.passenger`
   - Descarga `google-services.json`.
   - Cópialo a `rideshare-android/app-passenger/google-services.json`.
5. Para app-driver:
   - Haz clic en 'Agregar app' → Android.
   - Package name: `com.rideapp.driver`
   - Descarga `google-services.json`.
   - Cópialo a `rideshare-android/app-driver/google-services.json`.
6. Habilita Firebase Cloud Messaging (FCM) en tu proyecto Firebase.

### FIREBASE_SERVICE_ACCOUNT_JSON (para Edge Functions)
1. En Firebase Console → Configuración del proyecto → Cuentas de servicio.
2. Haz clic en 'Generar nueva clave privada'.
3. Descarga el archivo JSON.
4. En Supabase: Dashboard → Edge Functions → Secrets.
5. Agrega variable: `FIREBASE_SERVICE_ACCOUNT_JSON` = (contenido completo del JSON descargado).

---

## 6. Limitaciones conocidas

| Limitación | Descripción |
|---|---|
| **Chat sin historial** | Los mensajes son en memoria (Realtime Broadcast). Al cerrar la app o reabrir se pierden. Por diseño — no se persisten en DB. |
| **API Broadcast interna** | supabase-kt 2.4.2 no expone `broadcastFlow` como API pública; el listener usa `callbackManager.addBroadcastCallback` (`@SupabaseInternal`). Si se actualiza supabase-kt, migrar a `broadcastFlow`. |
| **Viajes totales en UsersTable** | La columna muestra "—" porque requiere una consulta extra (COUNT en `trips`). Se puede optimizar con una View o columna desnormalizada. |
| **Email en UsersTable** | Los emails están en `auth.users` (no accesible via RLS). El panel muestra nombre y teléfono. Para mostrar email: agregar Server Action con service_role. |
| **google-services.json** | Los archivos son placeholders. Reemplazar con los reales de Firebase Console antes de compilar. |
| **Sin build ejecutado** | No se ejecutó `./gradlew build` ni `npm run build` (restricción del paso). La verificación se hizo inspeccionando el código contra las APIs de supabase-kt 2.4.2. |
