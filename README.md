# Employee Directory - Android (Kotlin)

An Android application built in Kotlin for IDZ Digital's Assignment 2 specification, demonstrating **MVVM Architecture**, **Retrofit & OkHttp**, **Kotlin Coroutines & StateFlow**, and **Material 3 Design** (with Day/Night support).

---

## 📱 Features

- **Remote Employee Fetching (HTTPS)**: Fetches employee records from `https://aamras.com/dummy/EmployeeDetails.json` using Retrofit 2 and OkHttp 4 with explicit timeouts and `BuildConfig.DEBUG`-gated body logging.
- **Null-Safe & Dual-Schema JSON Parsing**: Uses a custom Gson `JsonDeserializer<Employee>` and array extraction in `NetworkUtils.parseEmployeesJson` to handle both wrapped objects (`{"employees": [...]}` / `{"data": [...]}`) and root arrays (`[...]`), safely defaulting `null` or missing keys and stringified numbers without crashing.
- **RecyclerView Directory (`MainActivity`)**: Renders employee cards (`MaterialCardView`) with deterministic initials badges, age, monthly salary, pull-to-refresh (`SwipeRefreshLayout`), centered loading indicator, empty state, and offline/network error state with an actionable **Retry** button.
- **Employee Detail Screen (`EmployeeDetailActivity`)**: Tapping any employee opens the detail activity via `@Parcelize` `Intent` extra (using Android 13+ type-safe `getParcelableExtra` with backward-compatible fallback), displaying full name, age, monthly salary, annual package, and status badge.
- **Material 3 Light & Dark Mode**: Supports `Theme.Material3.DayNight.NoActionBar` with matching `values` and `values-night` color palettes.

---

## 🛠️ Architecture & Tech Stack

### MVVM & Unidirectional Data Flow

```text
MainActivity (collects StateFlow via repeatOnLifecycle(STARTED))
      ▲
      │  StateFlow<UiState<List<Employee>>>  (Loading | Success | Error | Empty)
      │
EmployeeViewModel (viewModelScope + Job cancellation on retry/refresh)
      ▲
      │  suspend Result<List<Employee>>
      │
EmployeeRepository (safeApiCall on Dispatchers.IO)
      ▲
      │  Response<ResponseBody>
      │
ApiService (Retrofit) ──▶ https://aamras.com/dummy/EmployeeDetails.json
```

- **MVVM**: `MainActivity` observes `EmployeeViewModel.uiState` and renders `UiState` (`Loading`, `Success`, `Error`, `Empty`), keeping networking and state decoupled from Android lifecycle recreation.
- **Retrofit & OkHttp**: `RetrofitClient` configures OkHttp (15s connect/read/write timeouts, `retryOnConnectionFailure(true)`, debug-only `HttpLoggingInterceptor`) and `ApiService` defines `@GET("dummy/EmployeeDetails.json")`.
- **Kotlin Coroutines**: `EmployeeRepository` executes requests on `Dispatchers.IO` via `NetworkUtils.safeApiCall` (preserving `CancellationException` and mapping `UnknownHostException`, `ConnectException`, `SocketTimeoutException`, `SSLException`, `HttpException`, and `JsonParseException` into readable `Result.failure` messages). `EmployeeViewModel` cancels any prior in-flight `Job` before launching a new fetch on retry or refresh.
- **StateFlow**: `EmployeeViewModel` exposes an immutable `StateFlow<UiState<List<Employee>>>`, collected lifecycle-safely in `MainActivity` using `repeatOnLifecycle(Lifecycle.State.STARTED)`.
- **Material 3**: Uses `Theme.Material3.DayNight.NoActionBar`, `MaterialToolbar`, `MaterialCardView`, `MaterialButton`, `CoordinatorLayout`, `ConstraintLayout`, `RecyclerView` (`ListAdapter` + `DiffUtil`), `SwipeRefreshLayout`, and ViewBinding.

### Key Project Structure

```text
app/src/main/java/com/example/employeedetails/
├── adapter/
│   └── EmployeeAdapter.kt              # ListAdapter + DiffUtil + string-resource binding
├── model/
│   └── Employee.kt                     # @Parcelize data class & formatting helpers
├── network/
│   ├── ApiService.kt                   # Retrofit GET endpoint
│   ├── NetworkUtils.kt                 # safeApiCall, connectivity check, null-safe Gson parsing
│   └── RetrofitClient.kt               # OkHttp & Retrofit singleton
├── repository/
│   └── EmployeeRepository.kt           # Suspend repository returning Result<List<Employee>>
├── ui/
│   ├── AvatarUtils.kt                  # Shared deterministic avatar palette & safe tinting
│   ├── EmployeeDetailActivity.kt       # Detail screen displaying selected Employee
│   └── MainActivity.kt                 # Employee list, loading/error/empty states, retry
└── viewmodel/
    ├── EmployeeViewModel.kt            # viewModelScope & StateFlow state management
    └── UiState.kt                      # Sealed interface (Loading, Success, Error, Empty)
```

---

## 🚀 Building & Running

### Prerequisites
- **JDK 17** (`JAVA_HOME` configured)
- **Android SDK** with **Platform 34** (`compileSdk = 34`, `targetSdk = 34`, `minSdk = 24`) and **Build-Tools 34.0.0**
- Either `ANDROID_HOME` set in your environment or `sdk.dir` configured in `local.properties`

### Build Debug APK & Run Tests (Gradle Wrapper)

```bash
# macOS / Linux
./gradlew testDebugUnitTest
./gradlew assembleDebug

# Windows (PowerShell / CMD)
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### Run on a Connected Device or Emulator
1. Open the project in Android Studio (or connect a device/emulator via `adb`).
2. Run `./gradlew installDebug` (or click **Run** in Android Studio).
3. To test offline error & retry behavior, disable Wi-Fi/Mobile Data or enable Airplane Mode, launch or refresh the app, verify the error message and **Retry** button appear, then re-enable connectivity and tap **Retry**.

---

## 🧪 Unit Testing & Lint

Unit tests live under `app/src/test/`:
- `NetworkUtilsTest.kt`: Verifies wrapped object (`"employees"`, `"data"`), direct root array, `null`/missing keys, `null` array elements, stringified numbers, invalid numbers, and empty/null payloads.
- `EmployeeViewModelTest.kt`: Verifies `StateFlow` transitions for `Success`, `Empty`, and offline `Error` -> `Retry` -> `Success` recovery.

Run unit tests and Android Lint:
```bash
./gradlew testDebugUnitTest lintDebug
```
