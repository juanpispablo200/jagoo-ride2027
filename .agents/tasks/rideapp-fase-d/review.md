# Fase D: correcciones al primer review — 11 findings cerrados

El commit `fix: Fase D — corregir 11 findings del review` aborda los 11 hallazgos del primer pase (4 HIGH, 2 MEDIUM, 5 LOW). Esta revisión verifica cada corrección contra el código presente en disco y busca concerns nuevos.

**Watch for:** la verificación de pertenencia en `ChatViewModel.start()` consulta `drivers(profile_id)` con un join anidado y parsea el resultado como `JsonObject` crudo. Cuando el viaje aún no tiene conductor asignado (`driver_id IS NULL`), PostgREST devuelve `"drivers": null`; el bloque `when` cae en `else -> null` y `driverProfileId` queda `null`. Si un conductor intenta abrir el chat de su propio viaje en ese intervalo de tiempo (justo después de que `driver_id` se persiste en DB pero antes de que la app actualice su fila local), RLS devuelve la fila pero `driverProfileId` es `null`, y el conductor recibe "No tienes acceso al chat" aunque el viaje sea suyo.

**Verdict**: APPROVED

## High-level view

Los cuatro HIGH están corregidos y verificados en disco. `TripRepositoryImpl.kt` tiene ahora una sola declaración de clase con `getPassengerTripHistory` completo y `cleanupScope` externo. El RPC `approve_top_up_request` recibe solo `p_request_id`, deriva `user_id` y `amount` de la fila con `FOR UPDATE`, verifica `status = 'pending'`, chequea el rol del llamador (service_role o admin autenticado), y al final revoca `EXECUTE` a `authenticated` y `anon`. Las tres Server Actions (`top-ups.ts`, `users.ts`, `reports.ts`) llaman a `requireAdmin()` como primera operación — crea cliente con cookies, llama `getUser()`, verifica `role = 'admin'`. Las páginas del panel se movieron a `(admin)/dashboard/{trips,users,reports,top-ups,...}` y el middleware ya cubre `/dashboard/:path*`, así que rutas, hrefs del sidebar y `revalidatePath` están alineados.

Los dos MEDIUM están resueltos. `EarningsViewModel` lanza tres `getEarningsBetween(from, to)` en paralelo; `WalletRepositoryImpl.getEarningsBetween` consulta sin `range()`, trayendo todas las filas del periodo. `RatingRepositoryImpl` y `TripRepositoryImpl` usan el mismo patrón `cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)` para el `removeChannel` en `awaitClose`, y `ChatViewModel.onCleared` lo aplica también.

La corrección del chat va más allá de lo pedido: `ChatViewModel.start()` consulta la fila del viaje filtrada por RLS antes de abrir el canal Broadcast, y emite `_error` si el usuario no es pasajero ni conductor. El riesgo residual está en la ventana de tiempo entre que `driver_id` se escribe en DB y llega a la app del conductor; si el conductor abre el chat en ese intervalo, la comprobación niega acceso aunque el viaje sea suyo.

<details>
<summary>Issues (1)</summary>

1. **Ventana de acceso negado al conductor en ChatViewModel** — Si el conductor abre el chat justo después de aceptar el viaje pero antes de que `driver_id` se propague a la fila local que ve la app, la consulta a `trips(passenger_id, drivers(profile_id))` devuelve `"drivers": null`, `driverProfileId` queda `null`, y el conductor recibe "No tienes acceso al chat". Mitigación: reintentar la comprobación con backoff antes de emitir el error, o diferir la apertura del chat hasta que el `tripId` llegue con estado `accepted` confirmado. **likely**

</details>

<details>
<summary>Details</summary>

### Verificación de los 11 findings del primer review

Los HIGH, MEDIUM y LOW se verificaron leyendo los archivos directamente desde disco. Los cambios críticos se detallan a continuación; el resto se confirma en la lista.

**RPC approve_top_up_request** lee `user_id`/`amount`/`status` de la fila con `FOR UPDATE` antes de modificar nada. El chequeo de rol usa `current_setting('request.jwt.claims')` para detectar service_role y `auth.user_role()` para detectar admin autenticado; cualquier otra combinación eleva `EXCEPTION`. El wallet también se bloquea con `FOR UPDATE` antes del `UPDATE`, evitando race conditions entre aprobaciones concurrentes. `REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(UUID) FROM anon, authenticated` al final de la migración. **confirmed fixed**

**Server Actions** — `requireAdmin()` crea `createServerClient()` (el cliente que lee cookies de la request), llama `auth.getUser()` (no `getSession()`), y verifica `profile?.role !== 'admin'`. Lanza `Error` si falla cualquier paso. Cada action importada como `export async function` la llama antes de instanciar el cliente admin. **confirmed fixed**

**Rutas del panel** — `src/app/(admin)/dashboard/` contiene `trips/page.tsx`, `trips/[id]/page.tsx`, `users/page.tsx`, `reports/page.tsx`, `top-ups/page.tsx`, `drivers/page.tsx`, `drivers/[id]/page.tsx`, `fare-config/page.tsx`. El sidebar y los `revalidatePath` usan `/dashboard/...` coherentemente. **confirmed fixed**

**EarningsViewModel** — usa `async { walletRepository.getEarningsBetween(from, to) }` para los tres periodos, con las fechas calculadas en UTC desde `startOfDay` hasta `now`. `WalletRepositoryImpl.getEarningsBetween` usa `gte`/`lt` sobre `created_at` sin `range()`. **confirmed fixed**

**Leak de canales** — `RatingRepositoryImpl` y `TripRepositoryImpl` usan `cleanupScope.launch { runCatching { removeChannel(channel) } }` en `awaitClose`. `ChatViewModel.onCleared` usa el mismo `cleanupScope` para remover el canal antes de cancelar el scope. **confirmed fixed**

**notify-trip-status / assign-driver** — `Deno.env.get('FIREBASE_SERVICE_ACCOUNT_JSON')` sin `!`; guard antes de `JSON.parse` retorna `{success:true, reason:'Sin configuración FCM'}` con status 200. **confirmed fixed**

Los restantes (duplicado de clase, feedback de error en TopUpsTable/RejectModal/UsersTable, validación de enum en reports.ts, filtro exacto en find_nearby_drivers) se confirmaron con la misma lectura directa de los archivos.

### Ventana de acceso negado al conductor en ChatViewModel

La verificación de pertenencia funciona así:

```kotlin
val driverNode = membership?.get("drivers")
val driverProfileId = when (driverNode) {
    is JsonObject -> driverNode["profile_id"]?.jsonPrimitive?.contentOrNull
    is JsonArray  -> (driverNode.firstOrNull() as? JsonObject)
                      ?.get("profile_id")?.jsonPrimitive?.contentOrNull
    else -> null  // null cuando driver_id IS NULL en la fila del viaje
}

if (!isPassenger && driverProfileId != user.id) {
    _error.value = "No tienes acceso al chat de este viaje."
    return@launch
}
```

Cuando el viaje todavía tiene `driver_id = null` en la DB (el conductor acaba de aceptar pero el trigger aún no confirmó la escritura, o hay latencia de red), PostgREST devuelve `"drivers": null`. El `when` cae en `else`, `driverProfileId` es `null`, y la condición deniega acceso al conductor. En la práctica esto solo ocurre en la ventana entre que el conductor presiona "Aceptar" y que la fila del viaje se actualiza; después de eso el chat abre sin problema. Es poco probable en condiciones normales pero puede aparecer en dispositivos lentos o conexiones inestables. Un reintento con un delay breve (~500ms) antes de emitir el error resolvería el caso edge sin cambios estructurales. **likely**

</details>

<details>
<summary>File map</summary>

Cambios en este commit (`fix: Fase D — corregir 11 findings`):

- `rideshare-android/core/.../repository/TripRepositoryImpl.kt` — segunda declaración eliminada; `cleanupScope` añadido
- `rideshare-android/core/.../repository/RatingRepositoryImpl.kt` — `cleanupScope` externo para `removeChannel`
- `rideshare-android/core/.../repository/WalletRepositoryImpl.kt` — agrega `getEarningsBetween(from, to)`
- `rideshare-android/core/.../domain/repository/WalletRepository.kt` — `getEarningsBetween` en la interfaz
- `rideshare-android/core/.../feature/chat/ChatViewModel.kt` — verificación de pertenencia; expone `error: StateFlow`
- `rideshare-android/app-driver/.../chat/ChatScreen.kt` — muestra error de pertenencia
- `rideshare-android/app-passenger/.../chat/ChatScreen.kt` — ídem
- `rideshare-android/app-driver/.../earnings/EarningsViewModel.kt` — `getEarningsBetween` server-side
- `rideshare-android/app-passenger/.../search_destination/SearchDestinationScreen.kt` — `presetQuery` para "Repetir viaje"
- `rideshare-android/app-passenger/.../navigation/PassengerNavGraph.kt` — ruta `search_destination/{presetDestination}`
- `admin-panel/src/actions/top-ups.ts` — `requireAdmin()` + firma simplificada
- `admin-panel/src/actions/users.ts` — `requireAdmin()`
- `admin-panel/src/actions/reports.ts` — `requireAdmin()` + validación de enum
- `admin-panel/src/components/top-ups/TopUpsTable.tsx` — manejo de error en `handleApprove` y `RejectModal`
- `admin-panel/src/components/users/UsersTable.tsx` — manejo de error en `handleToggleActive`
- `admin-panel/src/components/reports/ReportsTable.tsx` — `try/catch` en `handleSave`
- `admin-panel/src/app/(admin)/dashboard/{trips,trips/[id],users,reports,top-ups,drivers,drivers/[id],fare-config}` — páginas movidas bajo `/dashboard/`
- `supabase/migrations/20240101000019_approve_top_up_rpc.sql` — firma reducida, `FOR UPDATE`, chequeo de rol, `REVOKE`
- `supabase/migrations/20240101000020_find_nearby_drivers_params.sql` — CTE con `WHERE distance_km <= radius_km`
- `supabase/functions/notify-trip-status/index.ts` — guard de variable de entorno FCM
- `supabase/functions/assign-driver/index.ts` — mismo patrón de guard
- `.agents/tasks/rideapp-fase-d/SUMMARY.md` — actualizado con decisiones por finding

Diff completo: `git diff HEAD~1...HEAD` en la raíz del monorepo.

</details>
