# Resumen del Paso 2 — Android (core, app-passenger, app-driver)

Monorepo en `rideshare-android/`. Tres módulos Gradle, Kotlin + Jetpack Compose,
inyección de dependencias con Hilt, Supabase-kt 2.4.2 como cliente de backend.

---

## 1. Módulos y archivos creados

### Módulo `core`
Librería Android compartida por las dos apps. No tiene Activity propia.

| Ruta (relativa a `core/src/main/kotlin/com/rideapp/core/`) | Propósito |
|---|---|
| `data/local/preferences/SessionPreferences.kt` | Persiste userId y rol en DataStore |
| `data/remote/SupabaseClientProvider.kt` | Crea el `SupabaseClient` con Auth, Postgrest, Storage y Realtime |
| `data/remote/dto/UserDto.kt` | DTO de Supabase → modelo `User` |
| `data/remote/dto/DriverDto.kt` | DTO de Supabase → modelo `Driver` |
| `data/remote/dto/DriverRegistrationDto.kt` | Datos del formulario de registro de conductor (incluye `Uri` de documentos) |
| `data/repository/AuthRepositoryImpl.kt` | Implementa login, registro de pasajero, registro de conductor (con subida de documentos a Storage) y logout |
| `domain/model/AuthResult.kt` | Sealed class `Loading / Success / Error` |
| `domain/model/User.kt` | Modelo de dominio + enum `UserRole` (PASSENGER, DRIVER, ADMIN) |
| `domain/model/Driver.kt` | Modelo de dominio del conductor |
| `domain/model/DriverStatus.kt` | Enum `PENDING / APPROVED / BLOCKED` |
| `domain/model/VehicleType.kt` | Enum `TAXI / MOTO` |
| `domain/repository/AuthRepository.kt` | Interfaz del repositorio de auth |
| `domain/usecase/auth/SignInUseCase.kt` | Caso de uso: inicio de sesión |
| `domain/usecase/auth/SignUpPassengerUseCase.kt` | Caso de uso: registro de pasajero |
| `domain/usecase/auth/SignUpDriverUseCase.kt` | Caso de uso: registro de conductor |
| `domain/usecase/auth/SignOutUseCase.kt` | Caso de uso: cierre de sesión |
| `domain/usecase/auth/ResetPasswordUseCase.kt` | Caso de uso: recuperación de contraseña |
| `domain/usecase/auth/GetCurrentUserUseCase.kt` | Caso de uso: obtiene el usuario activo como Flow |
| `ui/ValidationUtils.kt` | Funciones de validación en español (email, contraseña, teléfono, placa, nombre) |
| `ui/components/RideAppButton.kt` | Botón primario con estado de carga |
| `ui/components/RideAppTextField.kt` | Campo de texto con soporte de error y teclado personalizable |
| `ui/components/RideAppTopBar.kt` | TopAppBar con botón de regreso opcional |
| `ui/components/LoadingOverlay.kt` | Overlay semitransparente con indicador de progreso |
| `ui/components/ErrorMessage.kt` | Mensaje de error en rojo |
| `ui/theme/Color.kt` | Paleta completa (primario #1A56DB, acción #F97316, fondos claro/oscuro) |
| `ui/theme/Theme.kt` | `RideAppTheme` con esquemas claro y oscuro; dynamic color desactivado |
| `ui/theme/Typography.kt` | Tipografía de Material 3 |
| `src/main/AndroidManifest.xml` | Manifiesto mínimo del módulo librería |

Archivo de versiones compartido:

| Archivo | Propósito |
|---|---|
| `gradle/libs.versions.toml` | Catálogo de versiones (AGP 8.3.2, Kotlin 1.9.23, Compose BOM 2024.05, Hilt 2.51.1, Supabase-kt 2.4.2) |

---

### Módulo `app-passenger`
App independiente para pasajeros (applicationId `com.rideapp.passenger`).

| Archivo | Propósito |
|---|---|
| `src/main/AndroidManifest.xml` | Declara `MainActivity`, permisos de internet |
| `MainActivity.kt` | Punto de entrada; aplica `RideAppTheme` y lanza `PassengerNavGraph` |
| `PassengerApp.kt` | Clase `Application` anotada con `@HiltAndroidApp` |
| `di/AppModule.kt` | Módulo Hilt: provee `SupabaseClient` (URL/key desde `BuildConfig`), `AuthRepository`, todos los use cases |
| `feature/auth/presentation/AuthViewModel.kt` | ViewModel compartido por las tres pantallas de auth; expone `AuthUiState` y un canal de `AuthNavEvent` |
| `feature/auth/presentation/LoginScreen.kt` | Pantalla de inicio de sesión |
| `feature/auth/presentation/RegisterScreen.kt` | Pantalla de registro de pasajero |
| `feature/auth/presentation/ForgotPasswordScreen.kt` | Pantalla de recuperación de contraseña |
| `navigation/PassengerNavGraph.kt` | Grafo de navegación; destinos: `login`, `register`, `forgot_password`, `home` |
| `src/main/res/values/strings.xml` | Recursos de texto en español |
| `src/main/res/values/themes.xml` | Tema XML de respaldo (requerido por AGP) |
| `build.gradle.kts` | Configuración del módulo |

---

### Módulo `app-driver`
App independiente para conductores (applicationId `com.rideapp.driver`).

| Archivo | Propósito |
|---|---|
| `src/main/AndroidManifest.xml` | Declara `MainActivity`, permisos de internet y lectura de archivos |
| `MainActivity.kt` | Punto de entrada; aplica `RideAppTheme` y lanza `DriverNavGraph` |
| `DriverApp.kt` | Clase `Application` anotada con `@HiltAndroidApp` |
| `di/AppModule.kt` | Módulo Hilt: provee `SupabaseClient`, `AuthRepository`, use cases y `SupabaseClient` directo para el ViewModel |
| `feature/auth/presentation/DriverAuthViewModel.kt` | ViewModel de auth del conductor; expone `DriverAuthUiState` y `DriverNavEvent`; verifica el estado del conductor tras el login |
| `feature/auth/presentation/DriverLoginScreen.kt` | Pantalla de inicio de sesión del conductor |
| `feature/auth/presentation/DriverRegisterScreen.kt` | Formulario de registro en dos pasos (datos personales + vehículo y documentos) |
| `feature/auth/presentation/PendingApprovalScreen.kt` | Pantalla de espera tras el registro; muestra mensaje y botón de cerrar sesión |
| `navigation/DriverNavGraph.kt` | Grafo de navegación; destinos: `login`, `register`, `pending_approval`, `home` |
| `src/main/res/values/strings.xml` | Recursos de texto en español |
| `src/main/res/values/themes.xml` | Tema XML de respaldo |
| `build.gradle.kts` | Configuración del módulo |

---

### Archivos raíz del monorepo

| Archivo | Propósito |
|---|---|
| `settings.gradle.kts` | Declara los tres módulos: `:core`, `:app-passenger`, `:app-driver` |
| `build.gradle.kts` | Plugins raíz (AGP, Kotlin, Hilt, KSP, serialization) |
| `local.properties.example` | Plantilla con los tres placeholders de credenciales |

---

## 2. Cómo abrir el proyecto en Android Studio

1. Instala **Android Studio Hedgehog (2023.1.1)** o superior con el SDK de Android 34.
2. Clona o copia la carpeta `rideshare-android/` a tu equipo.
3. Copia `local.properties.example` → `local.properties` y rellena los valores (ver sección 6).
4. En Android Studio: **File → Open** y selecciona la carpeta `rideshare-android/`.
5. Espera a que Gradle sincronice (`Sync Now` si aparece el aviso).
6. Para ejecutar la app del pasajero: selecciona la configuración **app-passenger** en el menú desplegable de run y pulsa ▶.
7. Para ejecutar la app del conductor: selecciona **app-driver** y pulsa ▶.
8. Ambas apps requieren un emulador con API 26 o superior, o un dispositivo físico con Android 8.0+.

> **Sin credenciales reales** las apps arrancan, muestran las pantallas de login y navegan entre ellas, pero cualquier llamada a Supabase falla con un error de red claro en español.

---

## 3. Pantallas disponibles

### app-passenger

| Ruta (nombre interno) | Pantalla | Qué muestra |
|---|---|---|
| `login` | Inicio de sesión | Campos email y contraseña, botón "Iniciar sesión", enlace a recuperación y a registro |
| `register` | Crear cuenta | Campos nombre completo, teléfono, email, contraseña y confirmación; validaciones en tiempo real |
| `forgot_password` | Recuperar contraseña | Campo email, botón "Enviar enlace"; muestra confirmación o error en español |
| `home` | Inicio (placeholder) | Texto "¿A dónde vas?" — se reemplaza en la Fase B con el mapa y el buscador |

### app-driver

| Ruta (nombre interno) | Pantalla | Qué muestra |
|---|---|---|
| `login` | Inicio de sesión (conductor) | Campos email y contraseña; redirige a `pending_approval` si el estado es PENDING, o bloquea si está BLOCKED |
| `register` | Registro de conductor — Paso 1 de 2 | Datos personales: nombre, teléfono, email, contraseña y confirmación |
| `register` | Registro de conductor — Paso 2 de 2 | Tipo de vehículo (Taxi / Moto), placa, marca, modelo, año, color; selector de documentos (cédula, licencia, foto del vehículo) |
| `pending_approval` | Cuenta en revisión | Icono de reloj, mensaje de espera, botón de cerrar sesión |
| `home` | Panel del conductor (placeholder) | Texto "Panel del conductor" — se reemplaza en la Fase C |

---

## 4. Decisiones que requieren confirmación antes del Paso 3

### 4.1 Documentos opcionales vs. obligatorios
El formulario de registro del conductor bloquea el botón "Registrarme" hasta que los tres documentos (cédula, licencia, foto del vehículo) estén seleccionados. Si quieres que alguno sea opcional, indícalo antes de continuar.

### 4.2 Validación del formato de placa
La validación actual solo comprueba que la placa no esté vacía. Ecuador usa formatos como `ABC-1234` (Taxi) y `A001B` o similares (Moto). ¿Deseas agregar una expresión regular estricta o mantener la validación simple?

### 4.3 Signed URLs para documentos
Los documentos subidos al bucket privado `driver-documents` generan una *signed URL* con expiración de 1 hora. Cuando el panel admin consulte un documento, necesitará regenerarla. ¿Es aceptable este comportamiento, o prefieres una URL permanente con otro mecanismo de acceso?

### 4.4 Separación de apps (dos APKs vs. una sola)
El monorepo produce dos APKs independientes: uno para pasajeros y uno para conductores. Este fue el diseño acordado. Confirma si quieres seguir así o si prefieres unificarlos en una sola app con selección de rol.

### 4.5 Pantalla de inicio del pasajero tras el login
Después del login el pasajero ve el placeholder "¿A dónde vas?". En la Fase B esto se reemplaza por el mapa con buscador. ¿Hay algo que quieras en la pantalla de inicio de sesión exitosa antes de que el mapa esté listo (p. ej. nombre del usuario)?

---

## 5. Qué NO está incluido

Las siguientes funcionalidades están reservadas para fases posteriores y **no existen en el código actual**:

| Funcionalidad | Fase prevista |
|---|---|
| Google Maps, rutas y pin de punto de partida | Fase B |
| Buscador de destinos (Google Places) | Fase B |
| Selector de servicio (Taxi / Moto) con precio estimado | Fase B |
| Flujo completo del viaje (solicitar → aceptado → en curso → finalizado) | Fase B / C |
| Pantalla "Buscando conductor" con opción de cancelar | Fase B |
| Viaje en curso: ubicación del conductor en tiempo real | Fase C |
| Botón SOS, chat y llamada al conductor | Fase C |
| Calificación mutua pasajero–conductor | Fase D |
| Historial de viajes ("Reagendar") | Fase D |
| Billetera (saldo, recarga, movimientos) | Fase D |
| Notificaciones push (Firebase Cloud Messaging) | Fase C |
| Botón En línea / Desconectado del conductor | Fase C |
| Solicitud entrante con temporizador de 15 s (conductor) | Fase C |
| Botones Llegué / Iniciar viaje / Finalizar viaje | Fase C |
| Pantalla de ganancias del conductor | Fase D |
| Panel web de administración (Next.js) | Fase D |
| Aprobación / bloqueo de conductores desde la web | Fase D |
| Configuración de tarifas desde el panel | Fase D |

---

## 6. Pasos para conectar las credenciales

### Paso A — Obtener las claves de Supabase

1. Entra a [supabase.com](https://supabase.com) y abre tu proyecto.
2. Ve a **Settings → API**.
3. Copia el valor de **Project URL** (formato `https://xxxx.supabase.co`).
4. Copia el valor de **anon (public) key** (cadena larga que empieza con `eyJ...`).

### Paso B — Obtener la clave de Google Maps

1. Abre [Google Cloud Console](https://console.cloud.google.com).
2. Crea o selecciona un proyecto.
3. Ve a **APIs & Services → Library** y habilita:
   - Maps SDK for Android
   - Places API
   - Directions API
4. Ve a **APIs & Services → Credentials → Create Credentials → API key**.
5. Restringe la clave a tu app (huella SHA-1 + nombre de paquete) para mayor seguridad.
6. Copia la clave generada.

### Paso C — Escribir las credenciales en local.properties

1. En la raíz de `rideshare-android/`, copia el archivo de ejemplo:
   ```
   cp local.properties.example local.properties
   ```
2. Abre `local.properties` y reemplaza los placeholders:
   ```properties
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_ANON_KEY=eyJhbGci...tu-clave-anon
   GOOGLE_MAPS_API_KEY=AIzaSy...tu-clave-maps
   ```
3. Guarda el archivo. **Nunca lo agregues a Git** (ya está en `.gitignore`).
4. Resincroniza Gradle en Android Studio (**File → Sync Project with Gradle Files**).
5. Ejecuta la app. El login ya debería autenticarse contra tu proyecto de Supabase.

> **Verificación rápida:** intenta crear una cuenta de pasajero. Si el registro funciona y aparece el usuario en la tabla `profiles` de Supabase, las credenciales están correctamente configuradas.
