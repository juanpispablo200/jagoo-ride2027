# Revisión — RideApp Fase C

## Resumen de evidencias

Archivos leídos: `assign-driver/index.ts`, `process-payment/index.ts`, migraciones 16 y 17, `LocationBroadcastService.kt`, `DriverFirebaseMessagingService.kt`, `PassengerFirebaseMessagingService.kt`, `DriverStatusScreen.kt`, `TripRequestScreen.kt`, `TripRequestViewModel.kt`, `DriverActiveTripScreen.kt`, `DriverActiveTripViewModel.kt`, `ActiveTripScreen.kt`, `ActiveTripViewModel.kt`, manifests de ambas apps, ambos `google-services.json`, `libs.versions.toml`, `PassengerNavGraph.kt`, `DriverNavGraph.kt`.

---

## Criterio 1 — CRÍTICO: Sin llaves hardcodeadas

- `assign-driver/index.ts` líneas 4–6: todas las credenciales (`SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `FIREBASE_SERVICE_ACCOUNT_JSON`) se obtienen exclusivamente via `Deno.env.get()`. ✅
- `process-payment/index.ts` líneas 3–4: igual. ✅
- Búsqueda de patrones `AIza…`, `AAAA…`, tokens FCM literales: sin coincidencias en ningún archivo. ✅
- `google-services.json` (ambos): valores marcados explícitamente como `REEMPLAZAR_CON_*`. ✅

---

## Criterio 2 — CRÍTICO: foregroundServiceType="location"

`app-driver/AndroidManifest.xml`: `<service android:name=".service.LocationBroadcastService" android:foregroundServiceType="location" android:exported="false" />`. ✅  
Permisos `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_LOCATION` declarados. ✅

---

## Criterio 3 — CRÍTICO: google-services.json con placeholders

Ambos archivos contienen `"_comment": "PLACEHOLDER — Reemplazar con…"` y todos los valores sensibles son cadenas `REEMPLAZAR_CON_*`. La estructura JSON es válida. ✅

---

## Criterio 4 — CRÍTICO: Pantallas de Fase A/B no modificadas

Pantallas de Fase A (`LoginScreen`, `RegisterScreen`, `ForgotPasswordScreen`, `DriverLoginScreen`, `DriverRegisterScreen`, `PendingApprovalScreen`) y Fase B (`HomeScreen`, `SearchDestinationScreen`, `ConfirmPickupScreen`, `SelectServiceScreen`, `SearchingDriverScreen`) están presentes sin modificación de contenido.

Los archivos permitidos de modificar sí fueron tocados: `ActiveTripScreen.kt` (reemplazado con implementación real), `PassengerNavGraph.kt` (añadida la ruta `active_trip`), `DriverNavGraph.kt` (añadidas rutas `trip_request`, `driver_active_trip`, `driver_rating`), `PassengerApp.kt` y `DriverApp.kt` (aceptados). ✅

---

## Criterio 5 — ALTO: Edge Functions usan service role key desde env

Ambas funciones leen `SUPABASE_SERVICE_ROLE_KEY` vía `Deno.env.get()` y nunca la exponen en respuestas. ✅

---

## Criterio 6 — ALTO: TripRequestScreen con timer de 15 segundos

`TripRequestViewModel.startTimer()` lanza una corrutina que decrementa `seconds` de 15 a 0 con `delay(1000)` por iteración, actualiza `timerProgress = seconds / 15f` y `timerSeconds`. Al llegar a 0 llama `rejectInternal(timeout = true)`.  
`TripRequestScreen` muestra `CircularProgressIndicator` con `progress = { uiState.timerProgress }` y el contador numérico `${uiState.timerSeconds}s`. ✅

---

## Criterio 7 — ALTO: DriverActiveTripScreen con 3 botones secuenciales

```
"accepted"      → botón "Llegué al pasajero"  (viewModel.markArrived)
"driver_arrived" → botón "Iniciar viaje"        (viewModel.startTrip)
"in_progress"   → botón "Finalizar viaje"       (viewModel.finishTrip)
```
Cada `when` branch es mutuamente excluyente; los botones anteriores desaparecen cuando el estado avanza. ✅

---

## Criterio 8 — ALTO: ActiveTripScreen con suscripción Realtime a trip_locations

`ActiveTripViewModel.subscribeToDriverLocation()` abre un canal Realtime con `postgresChangeFlow<PostgresAction.Insert>` sobre `trip_locations` filtrado por `trip_id=eq.$tripId`. Cada `INSERT` actualiza `driverLocation` en el `UiState`, y `ActiveTripScreen` mueve el marcador y la cámara vía `LaunchedEffect(uiState.driverLocation)`. ✅

---

## Criterio 9 — ALTO: Migraciones SQL con RLS para trip_assignments

Migración 16 incluye `ALTER TABLE … ENABLE ROW LEVEL SECURITY` y tres políticas:
- Conductor ve sus propias asignaciones (SELECT).
- Conductor actualiza su propia respuesta (UPDATE).
- Admin ve todas (SELECT).

Adicionalmente añade política en `trips` para que el conductor asignado pueda hacer el `UPDATE requested → accepted`. ✅

---

## Criterio 10 — MEDIO: Firebase services declarados en manifests

- `app-driver/AndroidManifest.xml`: `DriverFirebaseMessagingService` declarado con `<intent-filter>` para `com.google.firebase.MESSAGING_EVENT`. ✅
- `app-passenger/AndroidManifest.xml`: `PassengerFirebaseMessagingService` declarado igual. ✅

---

## Criterio 11 — MEDIO: Coil para avatar del conductor

`ActiveTripScreen.kt` usa `coil.compose.AsyncImage` con `model = uiState.driverInfo.avatarUrl ?: "https://ui-avatars.com/api/?…"` como fallback. `libs.versions.toml` incluye `coil = "2.6.0"` y la entrada de librería `coil-compose`. ✅

---

## Criterio 12 — MEDIO: Todo el texto visible en español

Revisión de todos los `Text(…)` en las pantallas nuevas: "Nueva solicitud", "Llegué al pasajero", "Iniciar viaje", "Finalizar viaje", "Conductor en camino", "Conductor llegó", "Viaje en curso", "Llamar", "Chat", "SOS", etc. ✅

---

## BLOQUEADOR ENCONTRADO

### JWT de FCM usa Base64 estándar en lugar de Base64URL

**Archivo:** `supabase/functions/assign-driver/index.ts`, líneas 33–38  
**Código:**
```typescript
const header = btoa(JSON.stringify({ alg: 'RS256', typ: 'JWT' }))
const body   = btoa(JSON.stringify(payload))
const signingInput = `${header}.${body}`
...
const jwt = `${signingInput}.${btoa(String.fromCharCode(...new Uint8Array(signature)))}`
```

**Problema:** La especificación JWT (RFC 7519) exige Base64URL (`+`→`-`, `/`→`_`, sin padding `=`). `btoa()` produce Base64 estándar. Google OAuth2 (`https://oauth2.googleapis.com/token`) rechazará el JWT con un error `invalid_grant` o `invalid_signature`, impidiendo obtener el access token FCM.

**Consecuencia:** Ninguna notificación FCM llega al conductor; la asignación siempre falla silenciosamente en `sendFcmNotification()` (retorna `false`), y todos los viajes terminan en `no_driver_found`.

**Corrección requerida:**
```typescript
function toBase64Url(str: string): string {
  return btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

const header = toBase64Url(JSON.stringify({ alg: 'RS256', typ: 'JWT' }))
const body   = toBase64Url(JSON.stringify(payload))
const signingInput = `${header}.${body}`
...
const sigB64 = toBase64Url(String.fromCharCode(...new Uint8Array(signature)))
const jwt = `${signingInput}.${sigB64}`
```

---

## Veredicto

**CHANGES_REQUESTED** — Un bloqueador de severidad HIGH impide el funcionamiento de la asignación de conductores en producción.
