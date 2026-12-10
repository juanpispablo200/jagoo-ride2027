# RideApp — Fase D ✅

App de transporte de pasajeros para Loja, Ecuador. Dos servicios: **Taxi** y **Moto**. Dos apps Android nativas (pasajero y conductor) más un panel web de administración. **Fases A, B, C y D completadas**: el sistema está completo y funcional.

---

## 1. Descripción del proyecto

RideApp es un sistema de transporte urbano para la ciudad de Loja, Ecuador, con solo dos servicios: Taxi y Moto. El stack usa Android (Kotlin + Jetpack Compose) para las apps móviles, Supabase como backend completo (Auth, Postgres, Realtime, Storage) y Next.js 14 para el panel de administración web.

**Estado actual: Fase D completada.** El sistema completo está listo: esquema de base de datos, autenticación, registro, flujo de viaje end-to-end, calificaciones mutuas, billetera, historial de viajes, chat en tiempo real, notificaciones FCM y panel admin completo.

---

## 2. Estructura del repositorio

```
Nueva carpeta/
├── supabase/               ← migraciones SQL, seed, políticas RLS y Edge Functions
│   ├── migrations/         ← 20 archivos .sql numerados en orden (001 → 020)
│   ├── seed/               ← tarifas iniciales de Taxi/Moto y usuario admin
│   └── functions/          ← 5 Edge Functions implementadas (assign-driver, calculate-fare, notify-trip-status, process-payment, send-fcm-notification)
├── rideshare-android/      ← monorepo Android: módulos core, app-passenger y app-driver
│   ├── core/               ← modelos, cliente Supabase, repositorio de auth, tema visual
│   ├── app-passenger/      ← app del pasajero (login, registro, recuperación de contraseña)
│   └── app-driver/         ← app del conductor (login, registro con documentos, pantalla pendiente)
├── admin-panel/            ← panel web Next.js 14 (login admin, conductores, tarifas)
│   ├── src/app/            ← rutas del panel (dashboard, drivers, fare-config, trips, users)
│   └── src/components/     ← componentes de UI por sección
└── .agents/tasks/          ← reportes y documentos de cada paso de la Fase A
```

---

## 3. Requisitos previos

- **Node.js 18+** (para el panel admin)
- **Android Studio Hedgehog (2023.1.1)** o superior con SDK de Android 34
- **JDK 17**
- **Supabase CLI** (para migraciones locales, opcional)
- **Docker Desktop** (para `supabase start`, opcional)
- **Cuenta de Supabase** (plan gratuito es suficiente)
- **Cuenta de Google Cloud** con Maps SDK habilitado (solo se usa en Fase B; en Fase A la key puede estar vacía)

---

## 4. Cómo ejecutar cada parte

### 4a. Supabase (base de datos)

**Opción A — CLI local con Docker**

```bash
# Instalar Supabase CLI si no está instalado
npm install -g supabase

# Desde la raíz del proyecto, enlazar el proyecto remoto
supabase login
supabase link --project-ref TU_PROJECT_REF

# Aplicar todas las migraciones y el seed
supabase db push

# O para un entorno local completo con Docker:
supabase start
supabase db reset   # aplica las 15 migraciones + seed desde cero
```

**Opción B — SQL Editor de Supabase (sin Docker)**

1. Entra a tu proyecto en [supabase.com](https://supabase.com).
2. Ve a **SQL Editor** en el panel lateral.
3. Ejecuta cada archivo de `supabase/migrations/` en orden: `001_...sql`, `002_...sql`, ..., `015_...sql`.
4. Ejecuta el archivo `supabase/seed.sql` al final.

### 4b. Android

```bash
# 1. Copiar el archivo de credenciales
cp rideshare-android/local.properties.example rideshare-android/local.properties

# 2. Editar rideshare-android/local.properties con las credenciales reales
#    (ver sección 7 para saber qué poner en cada campo)
```

3. Abre Android Studio: **File → Open** → selecciona la carpeta `rideshare-android/`.
4. Espera a que Gradle sincronice (`Sync Now` si aparece el aviso).
5. Para la app del pasajero: selecciona la configuración **app-passenger** en el menú de run y pulsa ▶.
6. Para la app del conductor: selecciona **app-driver** y pulsa ▶.

> Sin credenciales reales, las apps arrancan y muestran las pantallas de login, pero cualquier llamada a Supabase falla con un error en español.

### 4c. Panel admin

```bash
cd admin-panel
npm install
cp .env.example .env.local
# Editar .env.local con las credenciales reales (ver sección 7)
npm run dev
# Abrir http://localhost:3000
```

---

## 5. Guía paso a paso: crear el proyecto en Supabase

1. **Crear cuenta y proyecto:** entra a [supabase.com](https://supabase.com), crea una cuenta gratuita y luego crea un nuevo proyecto. Elige una contraseña de base de datos fuerte y anótala.

2. **Copiar Project URL y anon key:** en el panel del proyecto ve a **Settings → API**. Copia el valor de **Project URL** (formato `https://xxxx.supabase.co`) y el de **anon public key** (cadena que empieza con `eyJ...`).

3. **Copiar service_role key:** en la misma pantalla de **Settings → API**, copia el valor de **service_role secret**. Esta clave tiene acceso total a la base de datos y nunca debe exponerse en el cliente Android; solo va en el servidor del panel admin.

4. **Opción A — CLI:** con la CLI instalada, ejecuta `supabase link --project-ref TU_REF` y luego `supabase db push`. Esto aplica las 15 migraciones y el seed automáticamente.

5. **Opción B — SQL Editor:** ejecuta cada migración en el SQL Editor en orden estricto (`001` → `015`), y al terminar ejecuta `seed.sql`. Si alguna migración falla, corrígela antes de continuar con la siguiente.

6. **Crear buckets de Storage** (si la migración 015 no los creó automáticamente): ve a **Storage** en el panel lateral y crea dos buckets:
   - `driver-documents` → acceso **privado**
   - `avatars` → acceso **público**

7. **Crear el usuario admin:**
   - Ve a **Authentication → Users → Add user** e introduce el email y contraseña del administrador.
   - Copia el UUID del usuario recién creado.
   - En **SQL Editor**, ejecuta:
     ```sql
     UPDATE public.profiles SET role = 'admin' WHERE id = 'UUID_DEL_USUARIO_ADMIN';
     ```

---

## 6. Guía paso a paso: activar Google Maps

> Google Maps solo se usa a partir de la Fase B. En la Fase A puedes dejar `GOOGLE_MAPS_API_KEY` vacío en `local.properties` y las apps compilarán sin errores.

1. Entra a [Google Cloud Console](https://console.cloud.google.com) y crea un proyecto nuevo (o usa uno existente).

2. Ve a **APIs & Services → Library** y habilita estas tres APIs:
   - Maps SDK for Android
   - Places API
   - Directions API

3. Ve a **APIs & Services → Credentials → Create Credentials → API key**. Copia la clave generada.

4. Restringe la clave para mayor seguridad: en la misma pantalla, en **Application restrictions**, elige **Android apps** y agrega dos entradas:
   - SHA-1 de tu keystore + nombre de paquete `com.rideapp.passenger`
   - SHA-1 de tu keystore + nombre de paquete `com.rideapp.driver`

5. Pega la clave en `rideshare-android/local.properties`:
   ```properties
   GOOGLE_MAPS_API_KEY=AIzaSy...tu-clave-maps
   ```

---

## 7. Variables de entorno y credenciales

| Variable | Archivo | Dónde obtenerla | Usada en |
|---|---|---|---|
| `SUPABASE_URL` | `local.properties` / `.env.local` | Supabase → Settings → API | Android + Admin |
| `SUPABASE_ANON_KEY` | `local.properties` / `.env.local` | Supabase → Settings → API | Android + Admin |
| `SUPABASE_SERVICE_ROLE_KEY` | `.env.local` (**NUNCA en Android**) | Supabase → Settings → API | Solo panel admin (server) |
| `GOOGLE_MAPS_API_KEY` | `local.properties` | Google Cloud Console | Android (Fase B) |

Ambos archivos (`local.properties` y `.env.local`) están en `.gitignore`. Nunca commitees credenciales reales.

---

## 8. Checklist de verificación — Fase A

Confirma cada punto antes de avanzar a la Fase B:

- [ ] `supabase db reset` corre sin errores (o las 15 migraciones se aplicaron en orden en el SQL Editor)
- [ ] Las tablas aparecen en el Table Editor de Supabase con RLS activado
- [ ] El bucket `driver-documents` existe y es privado; `avatars` existe y es público
- [ ] Se creó un usuario admin y su `profiles.role = 'admin'`
- [ ] `app-passenger` compila y muestra la pantalla de login
- [ ] `app-driver` compila y muestra la pantalla de login
- [ ] Registro de pasajero crea fila en `profiles` y `wallets`
- [ ] Registro de conductor crea fila en `profiles`, `wallets` y `drivers` con `status = 'pending'`
- [ ] Los documentos del conductor aparecen en el bucket `driver-documents` de Storage
- [ ] El panel admin arranca en `localhost:3000`
- [ ] Login de admin funciona (redirige al dashboard)
- [ ] Un usuario no-admin no puede entrar al panel (recibe error)
- [ ] La página de conductores muestra el conductor pendiente recién registrado
- [ ] Aprobar el conductor cambia su `status` a `'approved'` en la tabla `drivers`
- [ ] Los documentos se ven correctamente en la página de detalle del conductor
- [ ] Editar tarifas actualiza la tabla `fare_config`

---

## 9. Qué viene en cada fase

| Fase | Qué se construye |
|---|---|
| **Fase A ✅** | Base de datos, auth, registro completo, panel admin básico |
| **Fase B ✅** | Google Maps, pedir viaje, selección Taxi/Moto, cálculo de tarifa |
| **Fase C ✅** | App del conductor completa, asignación en tiempo real, FCM, estados del viaje |
| **Fase D ✅** | Calificaciones, billetera, historial, panel admin completo |

El proyecto está **completo**. Para desplegarlo a producción consulta la sección de credenciales y Firebase.

---

## Verificación Fase D

- [ ] Calificación pasajero → conductor funciona (INSERT en ratings)
- [ ] Calificación conductor → pasajero funciona
- [ ] Billetera muestra saldo y transacciones
- [ ] Solicitud de recarga crea registro en top_up_requests
- [ ] Admin puede aprobar/rechazar recargas
- [ ] Historial de viajes muestra lista paginada
- [ ] Chat en viaje funciona en tiempo real (Broadcast)
- [ ] Notificación FCM al pasajero cuando conductor acepta
- [ ] Notificación FCM al pasajero cuando conductor llega
- [ ] Notificación FCM al pasajero cuando viaje completa
- [ ] Panel admin: trips con filtros y Realtime
- [ ] Panel admin: usuarios con desactivar cuenta
- [ ] Panel admin: reportes con cambio de estado
- [ ] Panel admin: recargas pendientes aprobables
- [ ] Panel admin: dashboard con métricas en tiempo real

---

## Configurar Firebase

### Pasos para obtener google-services.json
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

### Pasos para obtener FIREBASE_SERVICE_ACCOUNT_JSON
1. En Firebase Console → Configuración del proyecto → Cuentas de servicio.
2. Haz clic en 'Generar nueva clave privada'.
3. Descarga el archivo JSON.
4. En Supabase: Dashboard → Edge Functions → Secrets.
5. Agrega variable: `FIREBASE_SERVICE_ACCOUNT_JSON` = (contenido completo del JSON descargado).

---

## 10. Notas técnicas importantes

- El bucket `driver-documents` es privado. Los documentos se acceden solo mediante signed URLs generadas server-side desde el panel admin. Nunca expongas la `service_role` key en el cliente Android.

- El trigger `handle_new_user` crea automáticamente las filas en `profiles` y `wallets` al registrar un usuario nuevo en Supabase Auth. No es necesario insertarlas manualmente.

- Un conductor con `status != 'approved'` no puede poner `is_online = true`. Este comportamiento está bloqueado por un trigger en la base de datos.

- Las 5 Edge Functions en `supabase/functions/` (`assign-driver`, `calculate-fare`, `notify-trip-status`, `process-payment` y `send-fcm-notification`) están implementadas. Las de FCM degradan de forma segura si falta `FIREBASE_SERVICE_ACCOUNT_JSON`.

- `local.properties` y `.env.local` están en `.gitignore`. Nunca commitees credenciales reales.
