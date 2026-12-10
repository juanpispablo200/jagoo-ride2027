# Fase D: calificaciones, billetera, historial, chat en viaje y panel admin completo

La Fase D cierra el monorepo añadiendo la calificación mutua post-viaje en ambas apps, la billetera del pasajero con solicitudes de recarga aprobadas por el administrador, las ganancias del conductor, el historial de viajes, un chat en memoria sobre Realtime Broadcast, y la conexión real de las páginas de viajes, usuarios, reportes y recargas del panel admin. La recarga se materializa en dos migraciones nuevas (tabla `top_up_requests` y RPC `approve_top_up_request`) más una tercera que reemplaza `find_nearby_drivers` para corregir el bug de Fase A/C que impedía que las notificaciones FCM al conductor y al pasajero se enviaran nunca. El enfoque general sigue las convenciones de las fases anteriores: repositorios en core con Hilt, ViewModels con StateFlow, y Server Actions con cliente service_role en el panel.

**Watch for:** `TripRepositoryImpl.kt` tiene la clase declarada dos veces y no compila; el RPC `approve_top_up_request` es ejecutable por cualquier usuario autenticado y permite auto-acreditar saldo; las Server Actions del panel admin usan service_role sin verificar sesión ni rol; y las páginas nuevas del panel viven en URLs distintas a las que enlazan el sidebar y las tablas (`/trips` real vs `/dashboard/trips` enlazado).

**Verdict**: NEEDS_CHANGES

## High-level view

El bloqueo de compilación está en `TripRepositoryImpl.kt`: la clase `TripRepositoryImpl` aparece dos veces en el mismo archivo (líneas 25 y 127) y la segunda copia está además truncada — no implementa `getPassengerTripHistory`. Mientras no se elimine la segunda declaración, ninguna de las dos apps compila, así que todo lo demás es no verificable en ejecución.

El hueco de seguridad más grave está en la migración 19. `approve_top_up_request` es `SECURITY DEFINER` sin ningún chequeo de rol del llamador, y Postgres otorga `EXECUTE` a `authenticated` por defecto. Cualquier pasajero con la anon key puede llamar a `/rpc/approve_top_up_request` con su propio `user_id` y el monto que quiera, y la función le acredita el wallet sin verificar que exista una solicitud pendiente ni que el monto coincida con ella. Esto rompe la regla de arquitectura de que el saldo solo lo mueven funciones con service_role.

Las Server Actions del panel (`top-ups.ts`, `users.ts`, `reports.ts`) heredan el mismo problema desde el lado web: usan el cliente admin con service_role y no verifican en absoluto quién las invoca. El middleware de Next.js solo cubre `/dashboard/:path*`, y las Server Actions son endpoints POST públicos cuyos IDs son descubribiles, con lo que un atacante sin sesión puede desactivar usuarios, cambiar estados de reportes o aprobar recargas.

El panel admin, además, tiene sus rutas rotas. Las páginas nuevas están bajo el route group `(admin)`, así que responden en `/trips`, `/users`, `/reports` y `/top-ups`, pero el sidebar, `TripsTable` y el botón "Volver a viajes" del detalle enlazan a `/dashboard/trips/...`, URLs donde no existe página. El patrón ya existía en Fase C para conductores y tarifas, pero en esta fase se replica en los cuatro módulos nuevos y en las llamadas a `revalidatePath('/dashboard/top-ups')`, que invalida una ruta inexistente.

Por debajo de eso, la implementación funcional es razonablemente completa: las pantallas de calificación insertan en `ratings` con los argumentos de navegación correctos, la billetera pagina a 20 transacciones, el chat es puramente Broadcast en memoria como se pidió, y el flujo de aprobación de recargas encadena RPC atómico, transacción y actualización de solicitud.

<details>
<summary>Issues (11)</summary>

1. **TripRepositoryImpl duplicado** — `core/.../repository/TripRepositoryImpl.kt` declara la clase dos veces (líneas 25 y 127) y la segunda copia está truncada; el proyecto no compila. Eliminar la segunda declaración.
2. **RPC de recarga sin control de llamador** — `approve_top_up_request` es SECURITY DEFINER sin verificación de rol ni de estado `pending` ni de coherencia monto/solicitud; cualquier usuario autenticado puede auto-acreditar saldo. Añadir `auth.user_role() = 'admin'`, derivar user_id/amount de la fila y revocar EXECUTE a authenticated/anon.
3. **Server Actions admin sin autenticación** — `top-ups.ts`, `users.ts` y `reports.ts` usan service_role sin verificar sesión ni rol; cualquier tercero puede desactivar usuarios o aprobar recargas. Verificar `getUser()` + rol admin en cada action.
4. **Rutas del panel inalcanzables** — páginas en `/trips|/users|/reports|/top-ups` pero sidebar y tablas enlazan `/dashboard/...` (404), y `revalidatePath('/dashboard/top-ups')` invalida una ruta inexistente. Alinear rutas y matcher del middleware.
5. **Ganancias subestimadas** — `EarningsViewModel` calcula hoy/semana/mes solo con las primeras 20 transacciones del wallet. Agregar server-side por rango de fechas.
6. **Leak de canal Realtime** — `awaitClose { launch { removeChannel } }` en `getRatingsForUser` nunca ejecuta; los canales `ratings-$userId` quedan suscritos. Usar un scope externo para la limpieza.
7. **Canal de chat sin control de pertenencia** — `chat:{tripId}` Broadcast es accesible a cualquier autenticado que conozca el tripId; documentarlo o validar participación en el join.
8. **Aprobación de recargas sin feedback de error** — `TopUpsTable.handleApprove` ignora `result.error` y no maneja excepciones; un fallo de la RPC no se muestra. Añadir catch y mensaje.
9. **Estado de reporte sin validar** — `updateReportStatus` acepta `status: string` arbitrario; restringir al enum `ReportStatus` (además del auth del punto 3).
10. **Radio de búsqueda aproximado** — `find_nearby_drivers` filtra solo por bounding box sin `distance_km <= radius_km`; añadir el filtro exacto.
11. **notify-trip-status sin guard de entorno** — si falta `FIREBASE_SERVICE_ACCOUNT_JSON` cada invocación responde 500; degradar a "sin notificación".

</details>

<details>
<summary>Details</summary>

### Doble declaración de TripRepositoryImpl (no compila)

`core/.../data/repository/TripRepositoryImpl.kt` contiene `class TripRepositoryImpl @Inject constructor(...)` en la línea 25 y otra vez en la 127. La segunda copia repite `createTrip`, `cancelTrip` y `observeTripStatus` pero termina en la línea 211 sin `getPassengerTripHistory`, de modo que el archivo ni compila (redeclaración) ni, si se eliminara la primera copia, implementaría el método nuevo que el historial de viajes necesita. La causa parece un append accidental del archivo de Fase C sobre el nuevo. La corrección es conservar la primera declaración (que sí incluye `getPassengerTripHistory`) y borrar desde la línea 127 hasta el final. **confirmed**

```
línea 25:  class TripRepositoryImpl { createTrip, cancelTrip, observeTripStatus,
            getPassengerTripHistory }   ← completa
línea 127: class TripRepositoryImpl { createTrip, cancelTrip, observeTripStatus }
            ← duplicada, truncada, rompe la compilación
```

### RPC approve_top_up_request: cualquier usuario puede acreditarse saldo

La migración 19 crea `approve_top_up_request(p_request_id, p_user_id, p_amount)` como `SECURITY DEFINER` para bypassear RLS, pero no verifica que el llamador sea admin, no comprueba que la solicitud `p_request_id` esté `pending`, no valida que `p_user_id` coincida con el `user_id` de la solicitud, y confía en el `p_amount` que recibe. Postgres concede `EXECUTE` sobre funciones nuevas a `authenticated` y `public` por defecto, así que un pasajero autenticado puede ejecutar desde la app (o con curl) el RPC con su propio UUID y cualquier monto: la función actualiza el wallet, inserta la transacción `top_up` y marca la solicitud aprobada. Además, al no chequear `pending`, una misma solicitud se puede aprobar varias veces. La corrección mínima es dentro de la propia función: `IF auth.user_role() <> 'admin' THEN RAISE EXCEPTION`, `REVOKE EXECUTE ... FROM authenticated, anon`, y derivar `p_user_id`/`p_amount` de la fila de `top_up_requests` en lugar de aceptarlos como parámetros. **confirmed**

### Server Actions del panel admin sin verificación de identidad

`admin-panel/src/actions/top-ups.ts`, `users.ts` y `reports.ts` instancian el cliente service_role (`lib/supabase/admin`) y ejecutan la operación sin leer cookies ni comprobar rol. Las Server Actions de Next.js 14 son endpoints POST alcanzables sin pasar por el layout `(admin)`, y el middleware solo matchea `/dashboard/:path*`; en particular `deactivateUser`/`activateUser` permiten a cualquier tercero desactivar cuentas arbitrarias si obtiene el action ID (están expuestos en el bundle del cliente que usa `TopUpsTable`, `UsersTable` y `ReportsTable`). Cada action debería empezar creando el cliente con cookies (`lib/supabase/server`), llamar a `getUser()`, verificar `role = 'admin'` y solo entonces usar el cliente service_role para la escritura. **confirmed**

`updateReportStatus` acepta además `status: string` sin validarlo contra el enum `ReportStatus`, con lo que una llamada directa puede escribir cualquier valor en `reports.status`. **confirmed**

### Rutas del panel admin inalcanzables y revalidación rota

Las páginas viven en `src/app/(admin)/trips|users|reports|top-ups/`, cuyas URLs reales son `/trips`, `/users`, `/reports`, `/top-ups` (el grupo `(admin)` no aporta segmento). El sidebar enlaza `/dashboard/trips`, `/dashboard/users`, `/dashboard/reports` y el nuevo item "Recargas" a `/dashboard/top-ups`; `TripsTable` enlaza el detalle a `/dashboard/trips/${id}` y el detalle enlaza "Volver" a `/dashboard/trips`. Ninguna de esas rutas tiene página: los cuatro módulos nuevos son 404 desde la navegación y solo alcanzables tecleando la URL raíz a mano. Las llamadas a `revalidatePath('/dashboard/top-ups')` en las actions invalidan igualmente una ruta inexistente, así que la tabla no refresca tras aprobar/rechazar. El patrón viene de Fase C (conductores y tarifas ya enlazaban a `/dashboard/...`), pero en esta fase es lo que hace inoperantes los requisitos 13-17 del panel. Corrección: o mover las páginas bajo `src/app/dashboard/...` o cambiar todos los `href` a las rutas raíz y el matcher del middleware a las rutas reales. **confirmed**

### Ganancias del conductor calculadas sobre una sola página

`EarningsViewModel` pide `getTransactions(limit = 20, offset = 0)` y de ahí filtra `trip_earning` para calcular hoy/semana/mes. Un conductor con más de 20 transacciones totales (o cuyas ganancias no caen en las primeras 20 filas, dominadas por pagos y recargas) verá totales de semana y mes subestimados; `loadMore` solo añade filas a la lista visible, no recalcula los periodos. La solución es agregar server-side: una vista o RPC que sume `wallet_transactions` por rango de fechas para el wallet del conductor, o al menos recorrer todas las páginas antes de calcular. **confirmed**

### Leak de canales Realtime en getRatingsForUser

`RatingRepositoryImpl.getRatingsForUser` hace `awaitClose { job.cancel(); launch { supabase.realtime.removeChannel(channel) } }`. El bloque de `awaitClose` corre después de que el scope del `callbackFlow` fue cancelado, así que ese `launch` nunca ejecuta y el canal `ratings-$userId` queda suscrito cada vez que un consumidor se desuscribe. El patrón ya existía en `observeTripStatus` (Fase C, fuera de alcance), pero aquí es código nuevo que replica el bug. La forma correcta es capturar un scope externo o usar `GlobalScope.launch`/`CoroutineScope(SupervisorJob()).launch` para el `removeChannel`. **confirmed**

### Canal de chat abierto a cualquiera que conozca el tripId

El chat usa `client.realtime.channel("chat:$tripId")` con Broadcast. Los canales Broadcast de Supabase no imponen pertenencia al viaje: cualquier cliente autenticado con la anon key que se suscriba a `chat:{tripId}` puede leer y escribir mensajes en un viaje ajeno, y como no hay persistencia no queda rastro. Para un MVP de soporte al viaje es aceptable, pero conviene al menos documentarlo; si se quiere endurecer, se puede verificar en el servidor (Edge Function o presencia) que el usuario es parte del viaje antes de aceptar el join. **likely** (comportamiento documentado de Realtime Broadcast; no hay chequeo en el código)

### find_nearby_drivers: radio aproximado, no exacto

La migración 20 filtra por bounding box alrededor del origen pero nunca impone `distance_km <= radius_km` sobre la distancia Haversine que ya calcula, así que pueden devolverse conductores hasta ~1.4x el radio pedido (las esquinas del bounding box). Es una aproximación inofensiva para 5-10 km, pero conviene añadir el filtro para que el radio sea real. **confirmed**

### Detalles menores del flujo de recargas y notificaciones

En `TopUpsTable.handleApprove` el `await approveTopUp(...)` está dentro de `try/finally` sin `catch` y el `result.error` devuelto por la action nunca se muestra: un fallo de la RPC deja la tabla sin feedback y la excepción sin manejar. Por su parte `notify-trip-status` hace `Deno.env.get('FIREBASE_SERVICE_ACCOUNT_JSON')!` y `JSON.parse` sin guard: si la variable no está, cada invocación responde 500 en vez de degradar a "sin notificación". **confirmed** ambos.

### Lo que está bien implementado

Las pantallas de calificación insertan en `ratings` con `rater_id` resuelto desde la sesión y navegan correctamente al terminar; el UNIQUE (trip_id, rater_id) existente evita dobles calificaciones. La migración 18 crea solo `top_up_requests` con RLS correcta (el usuario ve y crea lo suyo; el admin ve y actualiza) sin tocar tablas existentes, y el chat cumple exactamente lo pedido: mensajes solo en memoria, sin INSERT en ninguna tabla. No hay credenciales hardcodeadas: las Edge Functions leen de `Deno.env` y las apps siguen usando `BuildConfig` desde `local.properties`.

</details>

<details>
<summary>File map</summary>

- `rideshare-android/core/.../repository/TripRepositoryImpl.kt` — historial de viajes del pasajero añadido, pero clase duplicada (no compila)
- `rideshare-android/core/.../repository/{RatingRepositoryImpl,TopUpRepositoryImpl,WalletRepositoryImpl}.kt` — repositorios de calificaciones, recargas y wallet
- `rideshare-android/core/.../feature/chat/ChatViewModel.kt` — ViewModel de chat Broadcast en memoria
- `rideshare-android/core/.../dto/{RatingDto,TopUpRequestDto,WalletTransactionDto}.kt`, modelos y use cases — soporte de dominio
- `app-passenger/.../rating/RatingScreen.kt` + VM — calificación al conductor
- `app-passenger/.../wallet/{WalletScreen,TopUpRequestScreen}.ktx` + VMs — billetera y solicitud de recarga
- `app-passenger/.../trip_history/TripHistoryScreen.kt` + VM — historial paginado con badges
- `app-passenger/.../chat/ChatScreen.kt`, `app-driver/.../chat/ChatScreen.kt` — UI de chat con burbujas
- `app-driver/.../rating/DriverRatingScreen.kt`, `earnings/EarningsScreen.kt` — calificación al pasajero y ganancias
- `app-{passenger,driver}/di/AppModule.kt` — bindings Hilt de los repositorios nuevos
- `PassengerNavGraph.kt`, `DriverNavGraph.kt` — rutas de rating, wallet, historial, earnings y chat
- `supabase/migrations/20240101000018..20` — top_up_requests, RPC de aprobación, find_nearby_drivers corregida
- `supabase/functions/notify-trip-status/index.ts` — FCM al pasajero en driver_arrived / trip_completed
- `supabase/functions/assign-driver/index.ts` — FCM `trip_accepted` al pasajero + corrección Base64URL
- `admin-panel/src/actions/{top-ups,users,reports}.ts` — Server Actions service_role (sin auth)
- `admin-panel/src/app/(admin)/{trips,users,reports,top-ups,dashboard}` y componentes/hooks — módulos del panel
- `README.md`, `.agents/tasks/rideapp-fase-d/SUMMARY.md` — documentación de fase

Diff completo: `git diff HEAD~1...HEAD` en el raíz del monorepo.

</details>
