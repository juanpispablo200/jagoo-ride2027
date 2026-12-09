# Resumen de la Fase D — Calificaciones, Billetera, Historial, Chat, Notificaciones y Panel Admin Completo

Commit: `feat: Fase D completa — ratings, wallet, history, chat, FCM notifications, admin panel`

---

## 1. Archivos creados y modificados

### Parte 1 — Calificaciones

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/Rating.kt` | Modelo de dominio para calificaciones |
| `core/.../data/remote/dto/RatingDto.kt` | DTO `@Serializable` para tabla `ratings` |
| `core/.../domain/repository/RatingRepository.kt` | Interface: `submitRating`, `getRatingsForUser` |
| `core/.../data/repository/RatingRepositoryImpl.kt` | Implementación con Supabase; INSERT en `ratings`, Flow reactivo |
| `core/.../domain/usecase/rating/SubmitRatingUseCase.kt` | Use case: enviar calificación |
| `core/.../domain/usecase/rating/GetUserRatingsUseCase.kt` | Use case: obtener calificaciones de un usuario |
| `app-passenger/.../feature/rating/RatingUiState.kt` | Estado de la pantalla de calificación |
| `app-passenger/.../feature/rating/RatingScreen.kt` | Pantalla real: 5 estrellas interactivas, comentario, enviar/omitir |
| `app-passenger/.../feature/rating/RatingViewModel.kt` | ViewModel con `SubmitRatingUseCase` |
| `app-driver/.../feature/rating/DriverRatingScreen.kt` | Pantalla real del conductor: califica al pasajero |
| `app-driver/.../feature/rating/DriverRatingUiState.kt` | Estado de la pantalla del conductor |
| `app-driver/.../feature/rating/DriverRatingViewModel.kt` | ViewModel del conductor |
| `app-passenger/.../navigation/PassengerNavGraph.kt` | **Reemplazado**: ruta `rating_placeholder` recibe 4 argumentos; navega a `RatingScreen` real |
| `app-driver/.../navigation/DriverNavGraph.kt` | **Reemplazado**: ruta `driver_rating` recibe tripId, passengerProfileId, passengerName; navega a `DriverRatingScreen` real |

### Parte 2 — Billetera

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/WalletTransaction.kt` | Modelo de transacción de billetera |
| `core/.../data/remote/dto/WalletTransactionDto.kt` | DTO `@Serializable` para `wallet_transactions` |
| `core/.../domain/repository/WalletRepository.kt` | **Modificado**: agrega `getTransactions(limit, offset)` |
| `core/.../data/repository/WalletRepositoryImpl.kt` | **Modificado**: implementa `getTransactions` con paginación |
| `core/.../domain/repository/TopUpRepository.kt` | Interface: `submitTopUpRequest` |
| `core/.../data/remote/dto/TopUpRequestDto.kt` | DTO `@Serializable` para `top_up_requests` |
| `core/.../data/repository/TopUpRepositoryImpl.kt` | Implementación: INSERT en `top_up_requests` |
| `app-passenger/.../feature/wallet/WalletUiState.kt` | Estado de la pantalla de billetera |
| `app-passenger/.../feature/wallet/WalletScreen.kt` | Pantalla: saldo, lista de transacciones paginada, botón Recargar |
| `app-passenger/.../feature/wallet/WalletViewModel.kt` | ViewModel con balance + transacciones paginadas |
| `app-passenger/.../feature/wallet/TopUpRequestScreen.kt` | Pantalla: formulario de recarga con validación, instrucciones bancarias |
| `app-passenger/.../feature/wallet/TopUpRequestViewModel.kt` | ViewModel: validación de monto, INSERT en `top_up_requests` |
| `app-driver/.../feature/earnings/EarningsUiState.kt` | Estado de ganancias del conductor |
| `app-driver/.../feature/earnings/EarningsScreen.kt` | Pantalla: saldo, hoy/semana/mes, lista de ganancias |
| `app-driver/.../feature/earnings/EarningsViewModel.kt` | ViewModel: carga transacciones, filtra `trip_earning`, calcula períodos |
| `supabase/migrations/20240101000018_top_up_requests.sql` | Tabla `top_up_requests` con RLS (solo crea tabla nueva) |

### Parte 3 — Historial de viajes

| Archivo | Cambio |
|---|---|
| `core/.../domain/repository/TripRepository.kt` | **Modificado**: agrega `getPassengerTripHistory(limit, offset)` |
| `core/.../data/repository/TripRepositoryImpl.kt` | **Modificado**: implementa `getPassengerTripHistory` con ORDER BY DESC + paginación |
| `core/.../domain/usecase/trip/GetTripHistoryUseCase.kt` | Use case de historial de viajes |
| `app-passenger/.../feature/trip_history/TripHistoryUiState.kt` | Estado del historial |
| `app-passenger/.../feature/trip_history/TripHistoryScreen.kt` | Pantalla: lista paginada con badges de estado, botón "Repetir viaje" |
| `app-passenger/.../feature/trip_history/TripHistoryViewModel.kt` | ViewModel con paginación de 20 registros |

### Parte 4 — Chat en viaje

| Archivo | Cambio |
|---|---|
| `core/.../domain/model/ChatMessage.kt` | Modelo de mensaje de chat |
| `core/.../feature/chat/ChatViewModel.kt` | HiltViewModel: Supabase Realtime Broadcast, lista en memoria, NO persiste en DB |
| `app-passenger/.../feature/chat/ChatScreen.kt` | Pantalla: burbujas de chat, scroll automático, enviar con Enter/botón |
| `app-driver/.../feature/chat/ChatScreen.kt` | Idéntica a la del pasajero, título "Chat con el pasajero" |
| `app-passenger/.../feature/active_trip/ActiveTripScreen.kt` | **Modificado**: botón Chat navega a `chat/{tripId}` |
| `app-driver/.../feature/active_trip/DriverActiveTripScreen.kt` | **Modificado**: agrega botón "Chat con el pasajero" |

### Parte 5 — Notificaciones FCM

| Archivo | Cambio |
|---|---|
| `supabase/functions/notify-trip-status/index.ts` | Nueva Edge Function: notifica al pasajero en `driver_arrived` y `trip_completed` |
| `supabase/functions/assign-driver/index.ts` | **Modificado**: notifica al pasajero cuando el conductor acepta el viaje |
| `app-driver/.../feature/active_trip/DriverActiveTripViewModel.kt` | **Modificado**: llama a `notify-trip-status` al presionar "Llegué" y "Finalizar" |

### Parte 6 — Panel admin Next.js

| Archivo | Cambio |
|---|---|
| `admin-panel/src/types/database.types.ts` | **Modificado**: agrega `TopUpRequest`, `WalletTransaction`, `ReportStatus`, `TopUpStatus`, campos faltantes en `Profile` y `Trip` |
| `admin-panel/src/components/layout/Sidebar.tsx` | **Modificado**: agrega ítem "Recargas" con icono `CreditCard` |
| `admin-panel/src/hooks/useTrips.ts` | Hook con filtros y suscripción Realtime |
| `admin-panel/src/hooks/useUsers.ts` | Hook con filtros por rol y estado |
| `admin-panel/src/hooks/useReports.ts` | Hook con filtro por estado |
| `admin-panel/src/hooks/useTopUps.ts` | Hook con filtro por estado |
| `admin-panel/src/components/trips/TripsTable.tsx` | Tabla con badges de estado/tipo, link a detalle |
| `admin-panel/src/components/trips/TripFilters.tsx` | Filtros: estado, tipo, fecha |
| `admin-panel/src/components/users/UsersTable.tsx` | Tabla con botón Activar/Desactivar por fila |
| `admin-panel/src/components/reports/ReportsTable.tsx` | Tabla con modal de edición de estado |
| `admin-panel/src/components/top-ups/TopUpsTable.tsx` | Tabla con botones Aprobar/Rechazar, modal de rechazo |
| `admin-panel/src/components/dashboard/StatsCards.tsx` | Componente multi-tarjeta reutilizable |
| `admin-panel/src/components/dashboard/ActiveTripsWidget.tsx` | Widget Realtime de viajes activos |
| `admin-panel/src/actions/users.ts` | Server Actions: `deactivateUser`, `activateUser` |
| `admin-panel/src/actions/reports.ts` | Server Action: `updateReportStatus` |
| `admin-panel/src/actions/top-ups.ts` | Server Actions: `approveTopUp` (vía RPC), `rejectTopUp` |
| `admin-panel/src/app/(admin)/dashboard/page.tsx` | **Reemplazado**: 6 métricas (conductores + viajes hoy + ingresos hoy + activos Realtime) |
| `admin-panel/src/app/(admin)/trips/page.tsx` | **Reemplazado**: tabla completa con filtros y Realtime |
| `admin-panel/src/app/(admin)/trips/[id]/page.tsx` | Página de detalle del viaje |
| `admin-panel/src/app/(admin)/users/page.tsx` | **Reemplazado**: tabla con filtros y acciones |
| `admin-panel/src/app/(admin)/reports/page.tsx` | **Reemplazado**: tabla con filtros y modal de edición |
| `admin-panel/src/app/(admin)/top-ups/page.tsx` | Nueva página de gestión de recargas |
| `supabase/migrations/20240101000019_approve_top_up_rpc.sql` | Función RPC `approve_top_up_request` atómica (SECURITY DEFINER) |
| `supabase/migrations/20240101000020_find_nearby_drivers_params.sql` | **Corrección**: recrea `find_nearby_drivers` con nombres de parámetros que coinciden con `assign-driver` y retorna `id`, `full_name` y `fcm_token` (la versión de Fase A no los retornaba, por lo que el FCM al conductor y la notificación al pasajero nunca se enviaban) |
| `README.md` | **Actualizado**: Fase D marcada ✅, checklist de verificación, sección Firebase |
| `.agents/tasks/rideapp-fase-d/SUMMARY.md` | Este archivo |

---

## 2. Cómo probar cada feature

### Calificación pasajero → conductor
1. Completar un viaje como pasajero (el conductor presiona "Finalizar viaje").
2. La app del pasajero navega a `RatingScreen` con nombre y foto del conductor.
3. Seleccionar estrellas (1-5), opcionalmente escribir comentario.
4. Presionar "Enviar calificación" → INSERT en tabla `ratings`.
5. Verificar en Supabase que `drivers.avg_rating` se actualizó (trigger automático).

### Calificación conductor → pasajero
1. Al completar el viaje, el conductor navega a `DriverRatingScreen` con nombre del pasajero.
2. Seleccionar estrellas y presionar "Enviar".
3. INSERT en `ratings` con `rater_id=conductor`, `rated_id=pasajero`.

### Billetera (pasajero)
1. En la pantalla principal, navegar a Billetera.
2. Ver saldo y lista de últimas 20 transacciones.
3. Presionar "Recargar saldo" → formulario con monto (1-100 USD), selector de método.
4. Presionar "Solicitar recarga" → INSERT en `top_up_requests` con `status=pending`.
5. Aparece mensaje de confirmación.

### Aprobar recarga (admin)
1. En el panel admin, ir a /dashboard/top-ups.
2. Filtrar por "Pendientes".
3. Presionar "Aprobar" en una solicitud → llama a `approveTopUp` server action.
4. La función RPC `approve_top_up_request` actualiza wallet, crea transacción y marca como aprobada.

### Ganancias (conductor)
1. En `DriverStatusScreen`, presionar "Ver ganancias".
2. Ver saldo, ganancias hoy/semana/mes, lista de transacciones `trip_earning`.

### Historial de viajes (pasajero)
1. En la pantalla principal, navegar a Historial.
2. Lista de viajes con estado, tipo, monto, fecha.
3. En viajes completados, "Repetir viaje" navega a búsqueda de destino.
4. Botón "Ver más" carga 20 registros adicionales.

### Chat en viaje
1. Durante un viaje activo (pasajero o conductor), presionar "Chat".
2. Se abre el chat con burbujas: propias a la derecha (azul), otras a la izquierda (gris).
3. Escribir mensaje y enviar → se transmite vía Supabase Realtime Broadcast.
4. Los mensajes son en memoria: se pierden al cerrar la app. No se guardan en DB.

### Notificaciones FCM
1. Conductor acepta el viaje → pasajero recibe notificación "Conductor en camino".
2. Conductor presiona "Llegué" → pasajero recibe "Tu conductor llegó".
3. Conductor finaliza el viaje → pasajero recibe "Viaje completado. ¡Califica!".

---

## 3. Checklist completo del proyecto

### Fase A — Base de datos y auth
- [x] 15+ migraciones SQL ejecutan sin errores
- [x] RLS habilitado en todas las tablas
- [x] Wallets solo modificables por Edge Functions (service_role)
- [x] Trigger: conductor no puede poner is_online=true si status != 'approved'
- [x] Login de pasajero y conductor (Supabase Auth)
- [x] Registro de conductor con documentos en Storage privado
- [x] Panel admin: login y gestión de conductores (aprobar/bloquear)

### Fase B — Pedir viaje
- [x] Google Maps y Google Places integrados
- [x] Pantalla Home con mapa y buscador "¿A dónde vas?"
- [x] Confirmar punto de partida con pin draggable
- [x] Selección de servicio (Taxi/Moto) con precio calculado
- [x] Pantalla "Buscando conductor" con timeout 2 min
- [x] Supabase Realtime para transición a viaje activo

### Fase C — App del conductor y FCM
- [x] DriverStatusScreen con toggle En línea/Desconectado
- [x] LocationBroadcastService: GPS broadcast y actualización de coordenadas
- [x] Edge Function assign-driver: nearest-first, fallback 10km, FCM
- [x] TripRequestScreen con timer regresivo 15s
- [x] DriverActiveTripScreen: Llegué → Iniciar → Finalizar
- [x] Edge Function process-payment: cobro al pasajero
- [x] ActiveTripScreen: mapa con conductor en tiempo real
- [x] FCM en ambas apps (google-services.json placeholder)

### Fase D — Funcionalidades completas
- [x] Calificación pasajero → conductor (5 estrellas + comentario)
- [x] Calificación conductor → pasajero
- [x] Trigger actualiza avg_rating del conductor automáticamente
- [x] Billetera: saldo + transacciones paginadas
- [x] Solicitud de recarga (top_up_requests) con validación 1-100 USD
- [x] Admin aprueba/rechaza recargas con RPC atómica
- [x] Ganancias del conductor (hoy/semana/mes)
- [x] Historial de viajes del pasajero (paginado)
- [x] Chat en viaje Realtime Broadcast (en memoria, sin DB)
- [x] Notificación FCM: conductor acepta viaje
- [x] Notificación FCM: conductor llega
- [x] Notificación FCM: viaje completado
- [x] Panel admin: viajes con filtros y Realtime
- [x] Panel admin: detalle de viaje
- [x] Panel admin: usuarios con activar/desactivar
- [x] Panel admin: reportes con edición de estado
- [x] Panel admin: recargas pendientes aprobables
- [x] Panel admin: dashboard con métricas en tiempo real

---

## 4. Instrucciones para Firebase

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

## 5. Limitaciones conocidas

| Limitación | Descripción |
|---|---|
| **Chat sin historial** | Los mensajes de chat son en memoria (Realtime Broadcast). Al cerrar la app o reabrir se pierden. Por diseño — no se persisten en DB. |
| **API Broadcast interna** | supabase-kt 2.4.2 no expone `broadcastFlow` como API pública; el listener usa `callbackManager.addBroadcastCallback` (API interna marcada `@SupabaseInternal` con `@OptIn`). Si se actualiza supabase-kt en el futuro, migrar a `broadcastFlow`. |
| **Repetir viaje** | El botón "Repetir viaje" navega a `SearchDestinationScreen` sin pre-llenar el destino porque la navegación existente no soporta pasar un destino inicial. Mejora futura: usar `savedStateHandle` para pre-llenar. |
| **Viajes totales en UsersTable** | La columna "Viajes totales" muestra "—" porque requiere una consulta adicional (COUNT en tabla `trips`). Se puede optimizar con una View o columna desnormalizada en `profiles`. |
| **Email en UsersTable** | Los emails están en `auth.users` que no es accesible via RLS desde el cliente. El panel admin muestra nombre y teléfono; el email requiere una Server Action con service_role. |
| **google-services.json** | Los archivos son placeholders. Reemplazar con los reales de Firebase Console antes de compilar. |
| **Compilación sin build** | No se ejecutó `./gradlew build` ni `npm run build` en esta implementación (restricción del paso: no instalar paquetes ni correr builds). La verificación se hizo inspeccionando el código y contrastando contra el código fuente de supabase-kt 2.4.2 (APIs de postgrest `order`/`range`, realtime `broadcast`/`addBroadcastCallback`, functions `invoke`). |
