# Plan de Implementación — Fase B: Pedir viaje y mapa (app-passenger)

> **Monorepo**: `d:\Users\Juan Pablo\Desktop\Nueva carpeta\rideshare-android\`
> **Módulos tocados**: `:core`, `:app-passenger`
> **Módulos intocables**: `:app-driver`, `supabase/`
> **Verificación**: Android Studio → Sync + Build (sin instalar paquetes ni correr builds en este paso de planificación)

---

## Resumen de decisiones de diseño

| Decisión | Elección | Razón |
|---|---|---|
| **Directions API** | HTTP REST directo con Ktor (ya disponible) | La app no usa el SDK de Navigation; Ktor (ktor-client-android 2.3.11) ya está en el classpath de core vía supabase-kt, así que no añade dependencia nueva. |
| **DataStore para recientes** | Segundo `preferencesDataStore` con nombre `"recent_destinations"` | No se contamina el `"session"` existente. Se guarda una lista JSON serializada de máx 5 items. |
| **Reverse geocoding** | Places API – Geocoding REST endpoint | Ya se declara `places:3.4.0`; evita añadir el SDK de Geocoding por separado. La clave llega por `BuildConfig.GOOGLE_MAPS_API_KEY`. |
| **Timeout de búsqueda** | `kotlinx.coroutines.withTimeout(120_000)` dentro del ViewModel | Simple, cancelable, sin estado externo. Al expirar lanza `CancellationException` que el ViewModel captura para cancelar el viaje y mostrar mensaje. |
| **Hilo de Realtime** | `supabase.realtime.channel("trips_<tripId>")` con filtro `eq("id", tripId)` sobre la tabla `trips` | Reutiliza el `Realtime` ya instalado en `SupabaseClientProvider`. |
| **Cálculo de tarifa** | En el cliente (ViewModel), leyendo `fare_config` de Supabase | Fase B no incluye Edge Function de cálculo. La fórmula `max(base + km×per_km + min×per_min, minimum)` se aplica con los datos reales leídos de Supabase. |
| **Destino → confirmación de partida** | Se pasa con argumentos de navegación (`NavType.FloatType` × 2 + `String` codificado en URL) | Patrón estándar de Navigation Compose; no requiere `SavedStateHandle` compartido ni ViewModel global. |
| **`active_trip` placeholder** | Pantalla simple con texto "Viaje en curso" | Fase C lo reemplaza; el grafo solo necesita el destino declarado. |

---

## Dependencias de los items

```
1 (toml + build.gradle) → 2 (Manifest) → 3 (DTOs + modelos)
                                        → 4 (Repositorios)   → 5 (Use cases)
                                                               → 6 (DI AppModule)
3 → 6
5 → 6
6 → 7 (HomeScreen)
6 → 8 (SearchDestination)
6 → 9 (ConfirmPickup)
6 → 10 (SelectService)
6 → 11 (SearchingDriver)
7–11 → 12 (NavGraph)
1–12 → 13 (Shared components en core)  ← en realidad se crean antes de las pantallas,
                                         pero sin dependencias de los ViewModels.
        (13 puede ejecutarse entre 2 y 6)
```

---

## Implementation Plan

- [ ] 1. **Registrar las cinco dependencias de Maps en el catálogo de versiones y en ambos build.gradle.kts. Agregar `BuildConfig` field `GOOGLE_MAPS_API_KEY` en app-passenger.**

  Añadir en `gradle/libs.versions.toml`:
  - Sección `[versions]`: `maps-compose = "4.3.3"`, `play-services-maps = "18.2.0"`, `play-services-location = "21.2.0"`, `places = "3.4.0"`, `google-maps-utils = "3.8.0"`.
  - Sección `[libraries]`:
    ```toml
    maps-compose           = { group = "com.google.maps.android",        name = "maps-compose",           version.ref = "maps-compose" }
    play-services-maps     = { group = "com.google.android.gms",         name = "play-services-maps",     version.ref = "play-services-maps" }
    play-services-location = { group = "com.google.android.gms",         name = "play-services-location", version.ref = "play-services-location" }
    places                 = { group = "com.google.android.libraries.places", name = "places",             version.ref = "places" }
    google-maps-utils      = { group = "com.google.maps.android",        name = "android-maps-utils",     version.ref = "google-maps-utils" }
    ```

  En `core/build.gradle.kts` → bloque `dependencies { }`: agregar `implementation(libs.maps.compose)`, `implementation(libs.play.services.maps)`, `implementation(libs.play.services.location)`, `implementation(libs.places)`, `implementation(libs.google.maps.utils)`.

  En `app-passenger/build.gradle.kts`:
  - Bloque `dependencies { }`: mismas cinco líneas.
  - Bloque `defaultConfig { }`: añadir después del campo `SUPABASE_ANON_KEY`:
    ```kotlin
    buildConfigField(
        "String", "GOOGLE_MAPS_API_KEY",
        "\"${localProperties["GOOGLE_MAPS_API_KEY"] ?: ""}\""
    )
    ```

  **Archivos**: `rideshare-android/gradle/libs.versions.toml`, `rideshare-android/core/build.gradle.kts`, `rideshare-android/app-passenger/build.gradle.kts`

  **Verify**: Abrir el proyecto en Android Studio y ejecutar **Gradle Sync** (o `./gradlew :app-passenger:dependencies`). El sync debe completar sin errores; las cinco dependencias deben aparecer en el árbol.

---

- [ ] 2. **Actualizar `AndroidManifest.xml` de app-passenger: agregar permisos de ubicación y el `<meta-data>` de la API key de Maps.**

  En `app-passenger/src/main/AndroidManifest.xml`:
  - Añadir permisos después de `INTERNET`:
    ```xml
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    ```
  - Dentro de `<application>`, añadir antes de `<activity>`:
    ```xml
    <meta-data
        android:name="com.google.android.geo.API_KEY"
        android:value="${GOOGLE_MAPS_API_KEY}" />
    ```
    El placeholder `${GOOGLE_MAPS_API_KEY}` lo resuelve AGP leyendo el `BuildConfig` field definido en el item 1; esta es la convención estándar para Maps SDK for Android.

  **Archivos**: `rideshare-android/app-passenger/src/main/AndroidManifest.xml`

  **Verify**: `./gradlew :app-passenger:processDebugManifest` debe terminar con `BUILD SUCCESSFUL` y el manifest merged resultante debe contener la entrada `com.google.android.geo.API_KEY`.

---

- [ ] 3. **Crear los DTOs y los modelos de dominio nuevos en `core`.**

  ### DTOs en `core/src/main/kotlin/com/rideapp/core/data/remote/dto/`

  **`TripDto.kt`** — mapea la tabla `trips`:
  ```kotlin
  @Serializable
  data class TripDto(
      @SerialName("id") val id: String,
      @SerialName("passenger_id") val passengerId: String,
      @SerialName("driver_id") val driverId: String? = null,
      @SerialName("vehicle_type") val vehicleType: String,
      @SerialName("status") val status: String,
      @SerialName("origin_lat") val originLat: Double,
      @SerialName("origin_lng") val originLng: Double,
      @SerialName("origin_address") val originAddress: String? = null,
      @SerialName("destination_lat") val destinationLat: Double,
      @SerialName("destination_lng") val destinationLng: Double,
      @SerialName("destination_address") val destinationAddress: String? = null,
      @SerialName("estimated_distance_km") val estimatedDistanceKm: Double? = null,
      @SerialName("estimated_duration_min") val estimatedDurationMin: Double? = null,
      @SerialName("calculated_fare") val calculatedFare: Double? = null,
      @SerialName("payment_method") val paymentMethod: String,
      @SerialName("requested_at") val requestedAt: String? = null,
      @SerialName("cancelled_at") val cancelledAt: String? = null
  )
  ```

  **`FareConfigDto.kt`** — mapea la tabla `fare_config`:
  ```kotlin
  @Serializable
  data class FareConfigDto(
      @SerialName("id") val id: String,
      @SerialName("vehicle_type") val vehicleType: String,
      @SerialName("base_fare") val baseFare: Double,
      @SerialName("per_km") val perKm: Double,
      @SerialName("per_minute") val perMinute: Double,
      @SerialName("minimum_fare") val minimumFare: Double,
      @SerialName("is_active") val isActive: Boolean = true
  )
  ```

  **`WalletDto.kt`** — mapea la tabla `wallets`:
  ```kotlin
  @Serializable
  data class WalletDto(
      @SerialName("id") val id: String,
      @SerialName("profile_id") val profileId: String,
      @SerialName("balance") val balance: Double
  )
  ```

  ### Modelos de dominio en `core/src/main/kotlin/com/rideapp/core/domain/model/`

  **`TripStatus.kt`**:
  ```kotlin
  enum class TripStatus {
      REQUESTED, ACCEPTED, DRIVER_ARRIVED, IN_PROGRESS, COMPLETED, CANCELLED;
      companion object {
          fun fromString(value: String): TripStatus = when (value.lowercase()) {
              "accepted"       -> ACCEPTED
              "driver_arrived" -> DRIVER_ARRIVED
              "in_progress"    -> IN_PROGRESS
              "completed"      -> COMPLETED
              "cancelled"      -> CANCELLED
              else             -> REQUESTED
          }
      }
  }
  ```

  **`PaymentMethod.kt`**:
  ```kotlin
  enum class PaymentMethod { CASH, BALANCE }
  ```

  **`Trip.kt`** — modelo de dominio completo con todos los campos relevantes para las pantallas de Fase B.

  **`FareConfig.kt`** — modelo de dominio:
  ```kotlin
  data class FareConfig(
      val vehicleType: VehicleType,
      val baseFare: Double,
      val perKm: Double,
      val perMinute: Double,
      val minimumFare: Double
  )
  ```

  **`TripCreationData.kt`** — data class que agrupa todos los campos del INSERT:
  ```kotlin
  data class TripCreationData(
      val vehicleType: VehicleType,
      val originLat: Double,
      val originLng: Double,
      val originAddress: String,
      val destinationLat: Double,
      val destinationLng: Double,
      val destinationAddress: String,
      val estimatedDistanceKm: Double,
      val estimatedDurationMin: Double,
      val calculatedFare: Double,
      val paymentMethod: PaymentMethod
  )
  ```

  **`RecentDestination.kt`** — data class usada para DataStore:
  ```kotlin
  @Serializable
  data class RecentDestination(
      val name: String,
      val lat: Double,
      val lng: Double
  )
  ```
  (Necesita la anotación `@Serializable` de `kotlinx.serialization` porque se serializa a JSON para DataStore.)

  **Archivos**:
  - `core/src/main/kotlin/com/rideapp/core/data/remote/dto/TripDto.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/remote/dto/FareConfigDto.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/remote/dto/WalletDto.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/TripStatus.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/PaymentMethod.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/Trip.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/FareConfig.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/TripCreationData.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/model/RecentDestination.kt`

  **Verify**: `./gradlew :core:compileDebugKotlin` → `BUILD SUCCESSFUL`, sin errores de compilación.

---

- [ ] 4. **Crear los repositorios en `core`: interfaces + implementaciones.**

  ### Interfaces en `core/src/main/kotlin/com/rideapp/core/domain/repository/`

  **`TripRepository.kt`**:
  ```kotlin
  interface TripRepository {
      suspend fun createTrip(data: TripCreationData): Result<Trip>
      suspend fun cancelTrip(tripId: String): Result<Unit>
      fun observeTripStatus(tripId: String): Flow<TripStatus>
  }
  ```

  **`FareRepository.kt`**:
  ```kotlin
  interface FareRepository {
      suspend fun getFareConfig(): Result<List<FareConfig>>
      suspend fun calculateFare(
          vehicleType: VehicleType,
          distanceKm: Double,
          durationMin: Double
      ): Result<Double>
  }
  ```

  **`WalletRepository.kt`**:
  ```kotlin
  interface WalletRepository {
      suspend fun getWalletBalance(): Result<Double>
  }
  ```

  ### Implementaciones en `core/src/main/kotlin/com/rideapp/core/data/repository/`

  **`TripRepositoryImpl.kt`**:
  - `createTrip`: construye un `buildJsonObject` con los campos de `TripCreationData` y llama a `supabase.postgrest.from("trips").insert(...)`. El `passenger_id` se lee de `supabase.auth.currentUserOrNull()?.id`. Devuelve `Result.success(trip)` decodificando el `TripDto` retornado con `select().decodeSingle()`.
  - `cancelTrip`: llama a `supabase.postgrest.from("trips").update({ set("status", "cancelled") }) { filter { eq("id", tripId) } }`. Devuelve `Result.success(Unit)`.
  - `observeTripStatus`: crea `supabase.realtime.channel("trip_status_$tripId")`, añade listener `PostgresChangeEvent.UPDATE` sobre tabla `trips` con filtro `id=eq.$tripId`, mapea el payload a `TripStatus` vía `TripStatus.fromString(...)`, y retorna como `Flow<TripStatus>` usando `callbackFlow`. Cierra el canal en `awaitClose`.

  **`FareRepositoryImpl.kt`**:
  - `getFareConfig`: `supabase.postgrest.from("fare_config").select().decodeList<FareConfigDto>()`, mapea a `List<FareConfig>`.
  - `calculateFare`: obtiene la config del tipo correcto (o llama `getFareConfig()` y filtra), aplica `max(base + km*perKm + min*perMin, minimum)`.

  **`WalletRepositoryImpl.kt`**:
  - `getWalletBalance`: `supabase.postgrest.from("wallets").select().decodeSingle<WalletDto>()`. El RLS de Supabase ya filtra por `profile_id = auth.uid()`, por lo que no se necesita filtro explícito. Devuelve `Result.success(dto.balance)`.

  Todas las implementaciones usan `runCatching { ... }.fold(onSuccess = { Result.success(it) }, onFailure = { Result.failure(it) })` siguiendo el patrón de `AuthRepositoryImpl` (que usa `runCatching(...).getOrElse`).

  **Archivos**:
  - `core/src/main/kotlin/com/rideapp/core/domain/repository/TripRepository.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/repository/FareRepository.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/repository/WalletRepository.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/repository/TripRepositoryImpl.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/repository/FareRepositoryImpl.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/repository/WalletRepositoryImpl.kt`

  **Verify**: `./gradlew :core:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 5. **Crear los use cases en `core`.**

  Cada use case sigue exactamente el patrón de `SignInUseCase`: clase con `@Inject constructor`, un único método `operator fun invoke`.

  - **`CreateTripUseCase`**: `suspend operator fun invoke(data: TripCreationData): Result<Trip>` → delega en `TripRepository.createTrip`.
  - **`CancelTripUseCase`**: `suspend operator fun invoke(tripId: String): Result<Unit>` → delega en `TripRepository.cancelTrip`.
  - **`ObserveTripStatusUseCase`**: `operator fun invoke(tripId: String): Flow<TripStatus>` → delega en `TripRepository.observeTripStatus`.
  - **`GetFareConfigUseCase`**: `suspend operator fun invoke(): Result<List<FareConfig>>` → delega en `FareRepository.getFareConfig`.
  - **`CalculateFareUseCase`**: `suspend operator fun invoke(vehicleType: VehicleType, distanceKm: Double, durationMin: Double): Result<Double>` → delega en `FareRepository.calculateFare`.
  - **`GetWalletBalanceUseCase`**: `suspend operator fun invoke(): Result<Double>` → delega en `WalletRepository.getWalletBalance`.

  **Archivos**:
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/trip/CreateTripUseCase.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/trip/CancelTripUseCase.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/trip/ObserveTripStatusUseCase.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/fare/GetFareConfigUseCase.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/fare/CalculateFareUseCase.kt`
  - `core/src/main/kotlin/com/rideapp/core/domain/usecase/wallet/GetWalletBalanceUseCase.kt`

  **Verify**: `./gradlew :core:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 6. **Crear los componentes compartidos de UI en `core` y el `RecentDestinationsPreferences`.**

  ### Componentes en `core/src/main/kotlin/com/rideapp/core/ui/components/`

  **`MapComponent.kt`** — composable que envuelve `GoogleMap` de `maps-compose`:
  ```kotlin
  @Composable
  fun MapComponent(
      modifier: Modifier = Modifier,
      cameraPositionState: CameraPositionState,
      onMapClick: ((LatLng) -> Unit)? = null,
      content: @Composable (GoogleMapComposable () -> Unit)? = null
  )
  ```
  Configura `MapProperties(isMyLocationEnabled = false)` (la ubicación real se muestra con un marcador manual para controlar el comportamiento) y `UiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)`.

  **`RoutePolyline.kt`** — composable que dibuja una `Polyline` sobre el mapa:
  ```kotlin
  @Composable
  fun GoogleMapScope.RoutePolyline(points: List<LatLng>)
  ```
  Usa color `Primary` (#1A56DB) del tema, anchura 6.dp, `JointType.ROUND`.

  **`ServiceCard.kt`** — tarjeta de selección Taxi/Moto:
  ```kotlin
  @Composable
  fun ServiceCard(
      vehicleType: VehicleType,
      estimatedArrivalMin: Int,
      fare: Double,
      isSelected: Boolean,
      walletBalance: Double,
      selectedPaymentMethod: PaymentMethod,
      onSelect: () -> Unit,
      onPaymentMethodChange: (PaymentMethod) -> Unit
  )
  ```
  Muestra: ícono (`Icons.Filled.DirectionsCar` para Taxi, `Icons.Filled.TwoWheeler` para Moto), nombre del servicio, tiempo estimado ("~5–10 min" placeholder), precio formateado como "$X.XX", y un `Row` con dos `FilterChip` (Efectivo / Saldo). Si `selectedPaymentMethod == PaymentMethod.BALANCE && walletBalance < fare`, deshabilita el chip de Saldo y muestra "Saldo insuficiente ($X.XX disponibles)" en rojo debajo. La tarjeta seleccionada usa `borderColor = MaterialTheme.colorScheme.primary` con `BorderStroke(2.dp, ...)`.

  ### DataStore para destinos recientes en `core/src/main/kotlin/com/rideapp/core/data/local/preferences/`

  **`RecentDestinationsPreferences.kt`**:
  - Usa un `preferencesDataStore` con nombre `"recent_destinations"` (distinto del `"session"` existente, usando una propiedad de extensión en un archivo separado para evitar colisiones con la extensión de `SessionPreferences`).
  - Guarda una única `stringPreferencesKey("destinations")` con el JSON serializado de `List<RecentDestination>` (máx 5 items).
  - Métodos: `val destinationsFlow: Flow<List<RecentDestination>>` y `suspend fun addDestination(dest: RecentDestination)` (inserta al inicio, trunca a 5, persiste).

  **Archivos**:
  - `core/src/main/kotlin/com/rideapp/core/ui/components/MapComponent.kt`
  - `core/src/main/kotlin/com/rideapp/core/ui/components/RoutePolyline.kt`
  - `core/src/main/kotlin/com/rideapp/core/ui/components/ServiceCard.kt`
  - `core/src/main/kotlin/com/rideapp/core/data/local/preferences/RecentDestinationsPreferences.kt`

  **Verify**: `./gradlew :core:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 7. **Actualizar `AppModule.kt` de app-passenger para proveer los repositorios y use cases nuevos.**

  Añadir en `app-passenger/src/main/kotlin/com/rideapp/passenger/di/AppModule.kt` (manteniendo todo lo existente):

  ```kotlin
  // Repositorios nuevos
  @Provides @Singleton
  fun provideTripRepository(supabase: SupabaseClient): TripRepository =
      TripRepositoryImpl(supabase)

  @Provides @Singleton
  fun provideFareRepository(supabase: SupabaseClient): FareRepository =
      FareRepositoryImpl(supabase)

  @Provides @Singleton
  fun provideWalletRepository(supabase: SupabaseClient): WalletRepository =
      WalletRepositoryImpl(supabase)

  @Provides @Singleton
  fun provideRecentDestinationsPreferences(@ApplicationContext context: Context): RecentDestinationsPreferences =
      RecentDestinationsPreferences(context)

  // Use cases nuevos
  @Provides fun provideCreateTripUseCase(repo: TripRepository) = CreateTripUseCase(repo)
  @Provides fun provideCancelTripUseCase(repo: TripRepository) = CancelTripUseCase(repo)
  @Provides fun provideObserveTripStatusUseCase(repo: TripRepository) = ObserveTripStatusUseCase(repo)
  @Provides fun provideGetFareConfigUseCase(repo: FareRepository) = GetFareConfigUseCase(repo)
  @Provides fun provideCalculateFareUseCase(repo: FareRepository) = CalculateFareUseCase(repo)
  @Provides fun provideGetWalletBalanceUseCase(repo: WalletRepository) = GetWalletBalanceUseCase(repo)
  ```

  **Archivos**: `rideshare-android/app-passenger/src/main/kotlin/com/rideapp/passenger/di/AppModule.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL` (Hilt genera los componentes sin error).

---

- [ ] 8. **Implementar la pantalla Home (`feature/home`).**

  ### Archivos nuevos en `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/home/`

  **`HomeViewModel.kt`**:
  - `@HiltViewModel`, inyecta `GetCurrentUserUseCase`, `RecentDestinationsPreferences`.
  - `uiState: StateFlow<HomeUiState>` con campos: `userName: String`, `recentDestinations: List<RecentDestination>`, `passengerLat: Double?`, `passengerLng: Double?`.
  - Al init, carga el nombre del usuario y se suscribe al `RecentDestinationsPreferences.destinationsFlow`.
  - Solicita permisos de ubicación y obtiene la posición GPS con `FusedLocationProviderClient` (inyectado a través del `Context` disponible en el ViewModel mediante `@ApplicationContext`). Actualiza `passengerLat`/`passengerLng` en el estado.

  **`HomeUiState.kt`**:
  ```kotlin
  data class HomeUiState(
      val userName: String = "",
      val recentDestinations: List<RecentDestination> = emptyList(),
      val passengerLat: Double? = null,
      val passengerLng: Double? = null
  )
  ```

  **`HomeScreen.kt`**:
  - `Scaffold` sin `BottomBar` ni `TopBar` propio.
  - Capa inferior: `MapComponent` a pantalla completa, `CameraPositionState` centrado en Loja (-3.9985, -79.2047) con zoom 14f. Si `passengerLat != null`, muestra un `Marker` en la posición del pasajero con el ícono estándar de Maps.
  - Capa superior (superpuesta con `Box`):
    - **TopRow**: `Surface` con elevación, contiene una barra de búsqueda no editable (toca → navega a `search_destination`) con icono de búsqueda a la izquierda y texto "¿A dónde vas?" en gris; ícono de perfil a la derecha (navega a pantalla de perfil — placeholder, solo `popBackStack` por ahora).
    - **BottomCard**: `Surface` anclada al fondo con `LazyColumn` que muestra las últimas 5 entradas de `recentDestinations`. Cada item muestra el nombre del destino con ícono de reloj. Si la lista está vacía, muestra "No hay destinos recientes" en gris.
  - Solicitar permiso `ACCESS_FINE_LOCATION` con el lanzador `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` al entrar a la pantalla si no fue concedido.

  **Archivos**:
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/home/HomeViewModel.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/home/HomeUiState.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/home/HomeScreen.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 9. **Implementar la pantalla de búsqueda de destino (`feature/search_destination`).**

  ### Archivos nuevos en `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/search_destination/`

  **`SearchDestinationViewModel.kt`**:
  - `@HiltViewModel`, inyecta `RecentDestinationsPreferences` y `@ApplicationContext context: Context`.
  - Expone `uiState: StateFlow<SearchDestinationUiState>`.
  - Inicializa el `PlacesClient` usando `Places.createClient(context)`. La API key viene de `BuildConfig.GOOGLE_MAPS_API_KEY` (inicializar Places con `Places.initializeWithNewPlacesApiEnabled(context, BuildConfig.GOOGLE_MAPS_API_KEY)` si no fue inicializado antes; usar `Places.isInitialized()` para evitar doble init).
  - `fun onQueryChange(query: String)`: debounce de 300 ms (usando `kotlinx.coroutines.delay` dentro de un `Job` cancelable), llama a `FindAutocompletePredictionsRequest.builder().setQuery(query).setCountries(listOf("EC")).build()`. Actualiza `suggestions` en el estado.
  - `fun onDestinationSelected(prediction: AutocompletePrediction)`: llama a `FetchPlaceRequest` para obtener `Place.Field.LAT_LNG` y `Place.Field.NAME`, guarda en `RecentDestinationsPreferences`, emite evento de navegación con la lat, lng y nombre del lugar.

  **`SearchDestinationUiState.kt`**:
  ```kotlin
  data class SearchDestinationUiState(
      val query: String = "",
      val suggestions: List<AutocompletePrediction> = emptyList(),
      val recentDestinations: List<RecentDestination> = emptyList(),
      val isLoading: Boolean = false,
      val error: String? = null
  )
  ```

  **`SearchDestinationScreen.kt`**:
  - `TopAppBar` con botón de regreso y `TextField` auto-enfocado (`FocusRequester`).
  - Si `query.isEmpty()`: muestra lista de `recentDestinations` con ícono de reloj.
  - Si `query.isNotEmpty()`: muestra `suggestions` con la función `getPrimaryText()` y `getSecondaryText()` de cada `AutocompletePrediction`.
  - Al seleccionar cualquier item: llama `viewModel.onDestinationSelected(...)`, y navega a `confirm_pickup/{destinationLat}/{destinationLng}/{destinationName}`.

  **Archivos**:
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/search_destination/SearchDestinationViewModel.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/search_destination/SearchDestinationUiState.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/search_destination/SearchDestinationScreen.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 10. **Implementar la pantalla de confirmación de punto de partida (`feature/confirm_pickup`).**

  ### Archivos nuevos en `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/confirm_pickup/`

  **`ConfirmPickupViewModel.kt`**:
  - `@HiltViewModel`, inyecta `@ApplicationContext context: Context`.
  - Recibe `destinationLat`, `destinationLng`, `destinationName` como parámetros del `SavedStateHandle`.
  - `uiState: StateFlow<ConfirmPickupUiState>` con campos: `pickupLat`, `pickupLng`, `pickupAddress`, `isLoadingAddress`, `destinationLat`, `destinationLng`, `destinationName`.
  - Al init: lee la posición GPS actual con `FusedLocationProviderClient` y la asigna como `pickupLat`/`pickupLng` iniciales.
  - `fun onPickupMoved(latLng: LatLng)`: actualiza `pickupLat`/`pickupLng` y dispara reverse geocoding con un debounce de 400 ms.
  - Reverse geocoding: `Geocoder(context).getFromLocation(lat, lng, 1)` (API síncrona, llamar en `Dispatchers.IO`). Si falla o devuelve null, mostrar las coordenadas como texto.

  **`ConfirmPickupUiState.kt`**:
  ```kotlin
  data class ConfirmPickupUiState(
      val pickupLat: Double = 0.0,
      val pickupLng: Double = 0.0,
      val pickupAddress: String = "",
      val isLoadingAddress: Boolean = false,
      val destinationLat: Double = 0.0,
      val destinationLng: Double = 0.0,
      val destinationName: String = ""
  )
  ```

  **`ConfirmPickupScreen.kt`**:
  - `Box` a pantalla completa. Capa inferior: `MapComponent` con `CameraPositionState` centrado en `pickupLat`/`pickupLng`.
  - En el centro del mapa (posición fija en pantalla, no como `Marker` del mapa): un `Icon(Icons.Filled.LocationOn, ...)` grande de color `Secondary` (#F97316). El pin es estático en el centro de la pantalla; al moverse el mapa se llama `onPickupMoved(cameraPositionState.position.target)` en `LaunchedEffect(cameraPositionState.isMoving)` cuando `!isMoving` (el usuario soltó el mapa).
  - Capa superior: `TopAppBar` con botón de regreso.
  - Capa inferior (anclada al fondo): `Surface` con elevación que muestra la dirección actual (`pickupAddress` o spinner si `isLoadingAddress`), y el botón `RideAppButton("Confirmar punto de partida")`. Al pulsar navega a `select_service/{pickupLat}/{pickupLng}/{pickupAddress}/{destinationLat}/{destinationLng}/{destinationName}`.

  **Archivos**:
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/confirm_pickup/ConfirmPickupViewModel.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/confirm_pickup/ConfirmPickupUiState.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/confirm_pickup/ConfirmPickupScreen.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 11. **Implementar la pantalla de selección de servicio (`feature/select_service`).**

  ### Archivos nuevos en `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/select_service/`

  **`SelectServiceViewModel.kt`**:
  - `@HiltViewModel`, inyecta `GetFareConfigUseCase`, `CalculateFareUseCase`, `GetWalletBalanceUseCase`, `CreateTripUseCase`, `@ApplicationContext context: Context`.
  - Recibe todos los parámetros de ruta vía `SavedStateHandle`.
  - Al init: llama `GetFareConfigUseCase` para obtener las tarifas de Taxi y Moto; llama `GetWalletBalanceUseCase`; hace la llamada HTTP a Directions API para obtener `distanceKm` y `durationMin` entre origen y destino.

  **Llamada a Directions API**: `GET https://maps.googleapis.com/maps/api/directions/json?origin={lat},{lng}&destination={lat},{lng}&key={BuildConfig.GOOGLE_MAPS_API_KEY}`. Usa el `HttpClient` de Ktor (ya disponible como `ktor-client-android`). Parsear con `kotlinx.serialization.json` los campos `routes[0].legs[0].distance.value` (metros) y `routes[0].legs[0].duration.value` (segundos). Convertir a km y minutos. Los puntos codificados `routes[0].overview_polyline.points` se decodifican con `PolyUtil.decode(encodedPolyline)` de `android-maps-utils` para dibujar la ruta.

  - Calcula el fare para cada tipo con `CalculateFareUseCase` una vez que tiene distancia y duración.
  - `fun onServiceSelected(vehicleType: VehicleType)`: actualiza el tipo seleccionado.
  - `fun onPaymentMethodSelected(method: PaymentMethod)`: actualiza el método.
  - `fun onConfirm()`: construye `TripCreationData` y llama `CreateTripUseCase`. En éxito emite evento de navegación a `searching_driver/{tripId}`.

  **`SelectServiceUiState.kt`**:
  ```kotlin
  data class SelectServiceUiState(
      val isLoading: Boolean = true,
      val error: String? = null,
      val routePoints: List<LatLng> = emptyList(),
      val taxiFare: Double? = null,
      val motoFare: Double? = null,
      val walletBalance: Double = 0.0,
      val selectedVehicleType: VehicleType? = null,
      val selectedPaymentMethod: PaymentMethod = PaymentMethod.CASH,
      val distanceKm: Double = 0.0,
      val durationMin: Double = 0.0,
      val isCreatingTrip: Boolean = false
  )
  ```

  **`SelectServiceScreen.kt`**:
  - Mapa a pantalla completa con `RoutePolyline(uiState.routePoints)`. Marcadores en origen y destino.
  - `BottomSheet` (o `Surface` anclada al fondo con scroll) que contiene:
    - Dos `ServiceCard` apiladas verticalmente (Taxi, luego Moto).
    - `RideAppButton("Solicitar [Taxi/Moto]")` deshabilitado hasta que `selectedVehicleType != null` y el método de pago sea válido (si Saldo, balance ≥ fare).
  - Spinner de carga mientras `isLoading == true`. Mensaje de error si `error != null`.

  **Archivos**:
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/select_service/SelectServiceViewModel.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/select_service/SelectServiceUiState.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/select_service/SelectServiceScreen.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 12. **Implementar la pantalla de búsqueda de conductor (`feature/searching_driver`).**

  ### Archivos nuevos en `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/searching_driver/`

  **`SearchingDriverViewModel.kt`**:
  - `@HiltViewModel`, inyecta `ObserveTripStatusUseCase`, `CancelTripUseCase`.
  - Recibe `tripId` vía `SavedStateHandle`.
  - Al init: lanza `viewModelScope.launch { withTimeout(120_000L) { observeTripStatus() } }`. El `catch` de `TimeoutCancellationException` llama a `cancelTrip(tripId)` y actualiza el estado con `timedOut = true`.
  - Dentro del timeout: `ObserveTripStatusUseCase(tripId).collect { status -> if (status == TripStatus.ACCEPTED) emitNavEvent(NavEvent.GoToActiveTrip(tripId)) }`.
  - `fun onCancelClicked()`: llama `CancelTripUseCase(tripId)` y emite `NavEvent.GoToHome`.

  **`SearchingDriverUiState.kt`**:
  ```kotlin
  data class SearchingDriverUiState(
      val isCancelling: Boolean = false,
      val timedOut: Boolean = false,
      val error: String? = null
  )
  ```

  **`SearchingDriverScreen.kt`**:
  - Pantalla centrada con:
    - Animación de pulso: `InfiniteTransition` que hace `animateFloat` entre 0.8f y 1.2f para escalar un `Icon(Icons.Filled.DirectionsCar)` grande de color `Primary`.
    - Texto "Buscando conductor..." en `headlineMedium`.
    - Si `timedOut`: texto "No encontramos conductor disponible. Intenta de nuevo." y botón "Volver al inicio".
    - Botón `RideAppButton("Cancelar", isLoading = isCancelling)` siempre visible (a menos que `timedOut`).
  - `LaunchedEffect(navEvent)` para observar los eventos de navegación del ViewModel.

  **Archivos**:
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/searching_driver/SearchingDriverViewModel.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/searching_driver/SearchingDriverUiState.kt`
  - `app-passenger/src/main/kotlin/com/rideapp/passenger/feature/searching_driver/SearchingDriverScreen.kt`

  **Verify**: `./gradlew :app-passenger:compileDebugKotlin` → `BUILD SUCCESSFUL`.

---

- [ ] 13. **Actualizar `PassengerNavGraph.kt` con el grafo completo de Fase B.**

  Reemplazar el contenido actual de `PassengerNavGraph.kt`. El objeto `Routes` pasa a incluir:

  ```kotlin
  const val HOME = "home"
  const val SEARCH_DESTINATION = "search_destination"
  const val CONFIRM_PICKUP = "confirm_pickup/{destinationLat}/{destinationLng}/{destinationName}"
  const val SELECT_SERVICE = "select_service/{pickupLat}/{pickupLng}/{pickupAddress}/{destinationLat}/{destinationLng}/{destinationName}"
  const val SEARCHING_DRIVER = "searching_driver/{tripId}"
  const val ACTIVE_TRIP = "active_trip/{tripId}"
  ```

  Funciones helper para construir las rutas con argumentos escapados:
  ```kotlin
  fun confirmPickupRoute(destLat: Double, destLng: Double, destName: String) =
      "confirm_pickup/$destLat/$destLng/${Uri.encode(destName)}"
  fun selectServiceRoute(pickupLat: Double, pickupLng: Double, pickupAddress: String,
                         destLat: Double, destLng: Double, destName: String) =
      "select_service/$pickupLat/$pickupLng/${Uri.encode(pickupAddress)}/$destLat/$destLng/${Uri.encode(destName)}"
  fun searchingDriverRoute(tripId: String) = "searching_driver/$tripId"
  fun activeTripRoute(tripId: String) = "active_trip/$tripId"
  ```

  Cada `composable(Routes.CONFIRM_PICKUP) { ... }` declara `arguments = listOf(navArgument("destinationLat") { type = NavType.FloatType }, ...)`. Los `String` se declaran con `NavType.StringType` y se decodifican con `Uri.decode`.

  `composable(Routes.ACTIVE_TRIP)` → muestra un `Scaffold` con texto "Viaje en curso" (placeholder de Fase C).

  Eliminar `HomePlaceholder()` y reemplazar `composable(Routes.HOME)` por `HomeScreen(onNavigateToSearch = { navController.navigate(Routes.SEARCH_DESTINATION) }, onNavigateToProfile = { /* placeholder */ })`.

  **Archivos**: `rideshare-android/app-passenger/src/main/kotlin/com/rideapp/passenger/navigation/PassengerNavGraph.kt`

  **Verify**: `./gradlew :app-passenger:assembleDebug` → `BUILD SUCCESSFUL` (el APK de debug se genera sin errores).

---

## Digest

### Archivos tocados y bloque modificado

| Archivo | Bloque | Test que lo cubre |
|---|---|---|
| `gradle/libs.versions.toml` | Secciones `[versions]` y `[libraries]` — añadir 5 entradas de Maps | Gradle Sync / `:app-passenger:dependencies` |
| `core/build.gradle.kts` | Bloque `dependencies` — añadir 5 implementaciones | `:core:compileDebugKotlin` |
| `app-passenger/build.gradle.kts` | `defaultConfig.buildConfigField` + `dependencies` | `:app-passenger:compileDebugKotlin` |
| `app-passenger/src/main/AndroidManifest.xml` | `<uses-permission>` ×2 + `<meta-data>` Maps key | `:app-passenger:processDebugManifest` |
| `app-passenger/src/main/kotlin/.../di/AppModule.kt` | Añadir provides para 3 repos + 1 prefs + 6 use cases | `:app-passenger:compileDebugKotlin` |
| `app-passenger/src/main/kotlin/.../navigation/PassengerNavGraph.kt` | Reemplazar completamente | `:app-passenger:assembleDebug` |

### Archivos nuevos en `core`

| Archivo | Función clave |
|---|---|
| `data/remote/dto/TripDto.kt` | `TripDto` serializable |
| `data/remote/dto/FareConfigDto.kt` | `FareConfigDto` serializable |
| `data/remote/dto/WalletDto.kt` | `WalletDto` serializable |
| `domain/model/TripStatus.kt` | Enum + `fromString` |
| `domain/model/PaymentMethod.kt` | Enum |
| `domain/model/Trip.kt` | Modelo de dominio |
| `domain/model/FareConfig.kt` | Modelo de dominio |
| `domain/model/TripCreationData.kt` | Payload del INSERT |
| `domain/model/RecentDestination.kt` | `@Serializable` data class |
| `domain/repository/TripRepository.kt` | Interface |
| `domain/repository/FareRepository.kt` | Interface |
| `domain/repository/WalletRepository.kt` | Interface |
| `data/repository/TripRepositoryImpl.kt` | Realtime + Postgrest |
| `data/repository/FareRepositoryImpl.kt` | Postgrest + cálculo inline |
| `data/repository/WalletRepositoryImpl.kt` | Postgrest |
| `domain/usecase/trip/CreateTripUseCase.kt` | Delega en repo |
| `domain/usecase/trip/CancelTripUseCase.kt` | Delega en repo |
| `domain/usecase/trip/ObserveTripStatusUseCase.kt` | Delega en repo |
| `domain/usecase/fare/GetFareConfigUseCase.kt` | Delega en repo |
| `domain/usecase/fare/CalculateFareUseCase.kt` | Delega en repo |
| `domain/usecase/wallet/GetWalletBalanceUseCase.kt` | Delega en repo |
| `ui/components/MapComponent.kt` | Composable GoogleMap |
| `ui/components/RoutePolyline.kt` | Polyline sobre mapa |
| `ui/components/ServiceCard.kt` | Tarjeta Taxi/Moto |
| `data/local/preferences/RecentDestinationsPreferences.kt` | DataStore destinos |

### Archivos nuevos en `app-passenger`

| Archivo | Función clave |
|---|---|
| `feature/home/HomeViewModel.kt` + `HomeUiState.kt` + `HomeScreen.kt` | Pantalla inicio |
| `feature/search_destination/SearchDestinationViewModel.kt` + `SearchDestinationUiState.kt` + `SearchDestinationScreen.kt` | Autocomplete Places |
| `feature/confirm_pickup/ConfirmPickupViewModel.kt` + `ConfirmPickupUiState.kt` + `ConfirmPickupScreen.kt` | Pin draggable + geocoding |
| `feature/select_service/SelectServiceViewModel.kt` + `SelectServiceUiState.kt` + `SelectServiceScreen.kt` | Ruta + tarifas + pago |
| `feature/searching_driver/SearchingDriverViewModel.kt` + `SearchingDriverUiState.kt` + `SearchingDriverScreen.kt` | Realtime + timeout |

### Comandos de verificación (en orden de ejecución)

```bash
# Desde rideshare-android/
./gradlew :core:compileDebugKotlin          # tras items 3, 4, 5, 6
./gradlew :app-passenger:compileDebugKotlin # tras items 7, 8, 9, 10, 11, 12
./gradlew :app-passenger:assembleDebug      # verificación final (item 13)
```

En Windows con PowerShell: reemplazar `./gradlew` por `.\gradlew.bat`.

### Restricciones verificadas en el plan

1. `GOOGLE_MAPS_API_KEY` solo se lee de `local.properties` vía `BuildConfig` — nunca literal en código.
2. No se toca ningún archivo en `supabase/` ni en `app-driver/`.
3. No se instalan paquetes ni se corren builds en este paso de planificación.
4. Todo el texto visible en español (mensajes, etiquetas, placeholders).
5. Código completo y funcional descrito con precisión suficiente para implementación directa.
6. No se planifica nada de Fase C.
7. Las pantallas `login`, `register`, `forgot_password` y sus ViewModels no se tocan.
8. No se modifica el esquema SQL — el INSERT en `trips` y la lectura de `fare_config`/`wallets` corresponden exactamente a las tablas y columnas definidas en `rideshare-architecture.md`.
