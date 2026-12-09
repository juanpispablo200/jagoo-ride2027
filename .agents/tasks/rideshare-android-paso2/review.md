# Review – rideshare-android Paso 2

## Check 1 · Credentials

`SUPABASE_URL` and `SUPABASE_ANON_KEY` are never hardcoded. Both `app-passenger/build.gradle.kts` and `app-driver/build.gradle.kts` read them from `local.properties` via `Properties()` and inject them as `BuildConfig` fields. Both `AppModule.kt` files pass `BuildConfig.SUPABASE_URL` and `BuildConfig.SUPABASE_ANON_KEY` to `createSupabaseClient()`. Only `local.properties.example` (with placeholder strings) is tracked. **PASS**

---

## Check 2 · Completeness

All specified files are present:

| Module | Files |
|--------|-------|
| `core` | `SupabaseClientProvider.kt`, `AuthRepositoryImpl.kt`, `AuthRepository.kt`, `SessionPreferences.kt`, domain models (`User`, `Driver`, `DriverStatus`, `VehicleType`, `AuthResult`), 6 use cases, 5 UI components, theme (`Color.kt`, `Theme.kt`, `Typography.kt`), `ValidationUtils.kt` |
| `app-passenger` | `LoginScreen.kt`, `RegisterScreen.kt`, `ForgotPasswordScreen.kt`, `AuthViewModel.kt`, `PassengerNavGraph.kt`, `AppModule.kt`, `MainActivity.kt`, `PassengerApp.kt` |
| `app-driver` | `DriverLoginScreen.kt`, `DriverRegisterScreen.kt`, `PendingApprovalScreen.kt`, `DriverAuthViewModel.kt`, `DriverNavGraph.kt`, `AppModule.kt`, `MainActivity.kt`, `DriverApp.kt` |

No TODO-only stubs found. **PASS**

---

## Check 3 · AuthRepositoryImpl correctness

- `signInWith(Email)`, `signUpWith(Email)`, `resetPasswordForEmail()` — all use the correct supabase-kt 2.x `auth` extension API. **PASS**
- Spanish error messages are mapped via `mapException()` covering invalid credentials, duplicate email, network errors, and weak password. **PASS**
- Documents upload to the `"driver-documents"` bucket with signed URLs. **PASS**

**BLOCKER — `bucket.upload(path, bytes, upsert = true)` is a compile error against supabase-kt 2.4.2.**  
In supabase-kt 2.0+, the `upload` function signature is:
```kotlin
suspend fun upload(path: String, data: ByteArray, options: UploadOptions.() -> Unit = {}): FileUploadResponse
```
The `upsert` flag lives inside the `UploadOptions` builder, not as a named parameter of `upload()` itself. Passing `upsert = true` as a third argument produces a "None of the following candidates is applicable" compile error. This call appears three times: `AuthRepositoryImpl.kt` lines 115, 124, and 131.

**Required fix** (all three occurrences):
```kotlin
// WRONG (1.x API):
bucket.upload(path, bytes, upsert = true)

// CORRECT (2.x API):
bucket.upload(path, bytes) { upsert = true }
```

`createSignedUrl(path, expiresIn = 3600L)` — `Long` seconds is the correct 2.x signature. **PASS**

---

## Check 4 · Compose screens

- **LoginScreen (passenger)**: email, password fields, `validateEmail`/`validatePassword` on submit, `¿Olvidaste tu contraseña?` and `¿No tienes cuenta?` text buttons, navigates to home/forgot/register. **PASS**
- **RegisterScreen (passenger)**: full name, phone, email, password, confirm password, all 5 validators, navigates to home or back to login. **PASS**
- **ForgotPasswordScreen**: email field, `validateEmail` on submit, success message shown in primary color, error message shown via `ErrorMessage`, back navigation. **PASS**
- **DriverLoginScreen**: email, password, login button, navigate to register, handles `NavigateToHome` / `NavigateToPendingApproval` from nav events. **PASS**

---

## Check 5 · DriverRegisterScreen

- Two-step stepper: step 1 collects personal data, step 2 collects vehicle data and documents. Top bar title reads "Paso 1 de 2" / "Paso 2 de 2". **PASS**
- Vehicle type selector uses `FilterChip` for TAXI and MOTO. **PASS**
- Three `DocumentUploadButton` composables (cédula, licencia, foto del vehículo). After selection the icon changes to `CheckCircle` and the content color changes to `Color(0xFF16A34A)` (green). **PASS**
- "Registrarme" button: `enabled = allDocumentsSelected` where `allDocumentsSelected = cedulaUri != null && licenseUri != null && vehiclePhotoUri != null`. **PASS**

---

## Check 6 · Theme

`Color.kt` defines exact required palette values:

| Token | Value |
|-------|-------|
| `Primary` | `0xFF1A56DB` |
| `Secondary` | `0xFFF97316` |
| `BackgroundDark` | `0xFF111827` |
| `BackgroundLight` | `0xFFF9FAFB` |

`Theme.kt` uses `dynamicColor` is intentionally absent (not passed to `MaterialTheme`), so it is always `false`. The comment explicitly states "Dynamic color is intentionally disabled to preserve the brand palette." **PASS**

---

## Check 7 · supabase/ directory

Git history shows two commits (`9fe8bd5`, `932441a`). Both touch only `rideshare-android/`. No file under `supabase/` appears in either commit's stat. **PASS**

---

## Check 8 · ValidationUtils.kt

`core/src/main/kotlin/com/rideapp/core/ui/ValidationUtils.kt` contains all 7 required functions:

1. `validateEmail` — blank check + `Patterns.EMAIL_ADDRESS`
2. `validatePassword` — blank + length ≥ 8
3. `validatePasswordConfirmation` — blank + match check
4. `validateFullName` — blank + length ≥ 3
5. `validatePhone` — blank + 10-digit or `+593…` regex
6. `validatePlate` — blank check
7. `validateRequired` — generic blank check with field name

All error messages are in Spanish. **PASS**

---

## Check 9 · SessionPreferences

`SessionPreferences.kt` uses `preferencesDataStore(name = "session")` delegate, `stringPreferencesKey`, `booleanPreferencesKey`, `DataStore<Preferences>`, `edit { }` for writes, and `data.map { }` for the read flow. It is `@Singleton` with `@ApplicationContext` injection. **PASS**

---

## Check 10 · Hilt modules

Both `app-passenger/di/AppModule.kt` and `app-driver/di/AppModule.kt` provide:
- `SupabaseClient` (Singleton, reads `BuildConfig`)
- `SessionPreferences` (Singleton)
- `AuthRepository` bound to `AuthRepositoryImpl` (Singleton)
- `SignInUseCase`, `SignUpPassengerUseCase`, `SignUpDriverUseCase`, `SignOutUseCase`, `GetCurrentUserUseCase`, `ResetPasswordUseCase`

**PASS**

---

## Verdict summary

One blocker found: `bucket.upload(path, bytes, upsert = true)` does not compile against supabase-kt 2.4.2. All other checks pass.
