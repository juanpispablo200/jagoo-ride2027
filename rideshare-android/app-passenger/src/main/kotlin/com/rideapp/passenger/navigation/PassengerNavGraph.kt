package com.rideapp.passenger.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rideapp.core.domain.model.UserRole
import com.rideapp.passenger.feature.active_trip.ActiveTripScreen
import com.rideapp.passenger.feature.auth.presentation.AuthViewModel
import com.rideapp.passenger.feature.auth.presentation.ForgotPasswordScreen
import com.rideapp.passenger.feature.auth.presentation.LoginScreen
import com.rideapp.passenger.feature.auth.presentation.RegisterScreen
import com.rideapp.passenger.feature.auth.presentation.WelcomeScreen
import com.rideapp.passenger.feature.chat.ChatScreen
import com.rideapp.passenger.feature.help.HelpCenterScreen
import com.rideapp.passenger.feature.home.HomeScreen
import com.rideapp.passenger.feature.pick_location.PickLocationOnMapScreen
import com.rideapp.passenger.feature.profile.ProfileScreen
import com.rideapp.passenger.feature.rating.RatingScreen
import com.rideapp.passenger.feature.safety.SafetyCenterScreen
import com.rideapp.passenger.feature.search_destination.SearchDestinationScreen
import com.rideapp.passenger.feature.searching_driver.SearchingDriverScreen
import com.rideapp.passenger.feature.select_service.SelectServiceScreen
import com.rideapp.passenger.feature.services.ServicesScreen
import com.rideapp.passenger.feature.trip_history.TripHistoryScreen
import com.rideapp.passenger.feature.wallet.TopUpRequestScreen
import com.rideapp.passenger.feature.wallet.WalletScreen
import com.rideapp.passenger.ui.PassengerTab

private object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val REGISTER_WITH_PHONE = "register/{presetPhone}"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val OPTIONS = "options"
    const val SEARCH_DESTINATION = "search_destination?preset={preset}&vehicle={vehicle}"
    const val PICK_LOCATION_MAP = "pick_location_map/{pickupLat}/{pickupLng}/{pickupAddress}/{preferredVehicle}"
    const val SELECT_SERVICE = "select_service/{pickupLat}/{pickupLng}/{pickupAddress}/{destinationLat}/{destinationLng}/{destinationName}?preferredVehicle={preferredVehicle}"
    const val SEARCHING_DRIVER = "searching_driver/{tripId}"
    const val ACTIVE_TRIP = "active_trip/{tripId}"
    const val RATING_PLACEHOLDER = "rating_placeholder/{tripId}/{driverProfileId}/{driverName}/{driverAvatarUrl}"
    const val WALLET = "wallet"
    const val TOP_UP_REQUEST = "top_up_request"
    const val TRIP_HISTORY = "trip_history"
    const val PROFILE = "profile"
    const val SAFETY_CENTER = "safety_center"
    const val HELP_CENTER = "help_center"
    const val CHAT = "chat/{tripId}"
}

// ─── Helpers para construir rutas con parámetros ──────────────────────────────

fun searchDestinationRoute(
    presetDestination: String = "",
    preferredVehicle: String = "taxi",
): String = "search_destination?preset=${Uri.encode(presetDestination)}&vehicle=${Uri.encode(preferredVehicle)}"

fun pickLocationMapRoute(
    pickupLat: Double,
    pickupLng: Double,
    pickupAddress: String,
    preferredVehicle: String = "taxi",
): String = "pick_location_map/$pickupLat/$pickupLng/${Uri.encode(pickupAddress.ifBlank { "Ubicación actual · Loja" })}/${Uri.encode(preferredVehicle)}"

fun selectServiceRoute(
    pickupLat: Double,
    pickupLng: Double,
    pickupAddress: String,
    destLat: Double,
    destLng: Double,
    destName: String,
    preferredVehicle: String = "taxi",
): String = "select_service/$pickupLat/$pickupLng/${Uri.encode(pickupAddress.ifBlank { "Ubicación actual · Loja" })}/$destLat/$destLng/${Uri.encode(destName.ifBlank { "Destino en Loja" })}?preferredVehicle=${Uri.encode(preferredVehicle)}"

fun searchingDriverRoute(tripId: String): String = "searching_driver/$tripId"
fun activeTripRoute(tripId: String): String = "active_trip/$tripId"
fun ratingRoute(
    tripId: String,
    driverProfileId: String,
    driverName: String,
    driverAvatarUrl: String?,
): String = "rating_placeholder/$tripId/$driverProfileId/${Uri.encode(driverName)}/${Uri.encode(driverAvatarUrl ?: "no_avatar")}"

fun chatRoute(tripId: String): String = "chat/$tripId"

@Composable
fun PassengerNavGraph(
    navController: NavHostController = rememberNavController(),
    pendingTripId: String? = null,
    onConsumePendingTrip: () -> Unit = {},
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val activeSessionUser by authViewModel.activeSessionUser.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(activeSessionUser, currentRoute, pendingTripId) {
        val user = activeSessionUser
        if (user != null && user.role == UserRole.PASSENGER) {
            if (!pendingTripId.isNullOrBlank()) {
                val target = pendingTripId
                onConsumePendingTrip()
                navController.navigate(activeTripRoute(target)) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            } else if (currentRoute == Routes.LOGIN || currentRoute == Routes.WELCOME) {
                navController.navigate(Routes.HOME) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    val navigateToTab: (PassengerTab) -> Unit = { tab ->
        val route = when (tab) {
            PassengerTab.HOME -> Routes.HOME
            PassengerTab.OPTIONS -> Routes.OPTIONS
            PassengerTab.ACTIVITY -> Routes.TRIP_HISTORY
            PassengerTab.ACCOUNT -> Routes.PROFILE
        }
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.WELCOME,
    ) {

        // ── Bienvenida ────────────────────────────────────────────────────────

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onContinueWithPhone = { phone ->
                    if (phone.isNotBlank()) {
                        navController.navigate("register/${Uri.encode(phone)}")
                    } else {
                        navController.navigate(Routes.REGISTER)
                    }
                },
                onContinueWithEmail = { navController.navigate(Routes.LOGIN) },
                onFindAccount = { navController.navigate(Routes.LOGIN) },
            )
        }

        // ── Auth ──────────────────────────────────────────────────────────────

        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.REGISTER_WITH_PHONE,
            arguments = listOf(navArgument("presetPhone") { type = NavType.StringType }),
        ) { backStackEntry ->
            val presetPhone = Uri.decode(backStackEntry.arguments?.getString("presetPhone") ?: "")
            RegisterScreen(
                presetPhone = presetPhone,
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Inicio (sin mapa en vivo) ─────────────────────────────────────────

        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToSearch = { preferredVehicle ->
                    navController.navigate(searchDestinationRoute(preferredVehicle = preferredVehicle))
                },
                onNavigateToSearchWithPreset = { preset, preferredVehicle ->
                    navController.navigate(
                        searchDestinationRoute(
                            presetDestination = preset,
                            preferredVehicle = preferredVehicle,
                        )
                    )
                },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToSafety = { navController.navigate(Routes.SAFETY_CENTER) },
                onSelectTab = navigateToTab,
            )
        }

        // ── Opciones (solo Taxi y Moto) ───────────────────────────────────────

        composable(Routes.OPTIONS) {
            ServicesScreen(
                onRequestTaxi = {
                    navController.navigate(searchDestinationRoute(preferredVehicle = "taxi"))
                },
                onRequestMoto = {
                    navController.navigate(searchDestinationRoute(preferredVehicle = "moto"))
                },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToHistory = { navigateToTab(PassengerTab.ACTIVITY) },
                onSelectTab = navigateToTab,
            )
        }

        // ── Planifica tu viaje (pantalla completa + teclado automático) ──────

        composable(
            route = Routes.SEARCH_DESTINATION,
            arguments = listOf(
                navArgument("preset") { type = NavType.StringType; defaultValue = "" },
                navArgument("vehicle") { type = NavType.StringType; defaultValue = "taxi" },
            ),
        ) { backStackEntry ->
            val preset = Uri.decode(backStackEntry.arguments?.getString("preset") ?: "")
            val preferredVehicle = Uri.decode(backStackEntry.arguments?.getString("vehicle") ?: "taxi")
            SearchDestinationScreen(
                onNavigateBack = { navController.popBackStack() },
                onDestinationSelected = { pickupLat, pickupLng, pickupAddress, destName, destLat, destLng ->
                    navController.navigate(
                        selectServiceRoute(
                            pickupLat = pickupLat,
                            pickupLng = pickupLng,
                            pickupAddress = pickupAddress,
                            destLat = destLat,
                            destLng = destLng,
                            destName = destName,
                            preferredVehicle = preferredVehicle,
                        )
                    )
                },
                onPickOnMap = { pickupLat, pickupLng, pickupAddress ->
                    navController.navigate(
                        pickLocationMapRoute(
                            pickupLat = pickupLat,
                            pickupLng = pickupLng,
                            pickupAddress = pickupAddress,
                            preferredVehicle = preferredVehicle,
                        )
                    )
                },
                presetQuery = preset.takeIf { it.isNotBlank() },
            )
        }

        // ── Establecer la ubicación en el mapa (pin central) ─────────────────

        composable(
            route = Routes.PICK_LOCATION_MAP,
            arguments = listOf(
                navArgument("pickupLat") { type = NavType.FloatType },
                navArgument("pickupLng") { type = NavType.FloatType },
                navArgument("pickupAddress") { type = NavType.StringType },
                navArgument("preferredVehicle") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val pickupLat = backStackEntry.arguments?.getFloat("pickupLat")?.toDouble() ?: -3.9985
            val pickupLng = backStackEntry.arguments?.getFloat("pickupLng")?.toDouble() ?: -79.2047
            val pickupAddress = Uri.decode(backStackEntry.arguments?.getString("pickupAddress") ?: "")
            val preferredVehicle = Uri.decode(backStackEntry.arguments?.getString("preferredVehicle") ?: "taxi")

            PickLocationOnMapScreen(
                onNavigateBack = { navController.popBackStack() },
                onLocationConfirmed = { destName, destLat, destLng ->
                    navController.navigate(
                        selectServiceRoute(
                            pickupLat = pickupLat,
                            pickupLng = pickupLng,
                            pickupAddress = pickupAddress,
                            destLat = destLat,
                            destLng = destLng,
                            destName = destName,
                            preferredVehicle = preferredVehicle,
                        )
                    ) {
                        popUpTo(Routes.PICK_LOCATION_MAP) { inclusive = true }
                    }
                },
            )
        }

        // ── Elige un viaje (mapa con ruta + Taxi y Moto) ──────────────────────

        composable(
            route = Routes.SELECT_SERVICE,
            arguments = listOf(
                navArgument("pickupLat") { type = NavType.FloatType },
                navArgument("pickupLng") { type = NavType.FloatType },
                navArgument("pickupAddress") { type = NavType.StringType },
                navArgument("destinationLat") { type = NavType.FloatType },
                navArgument("destinationLng") { type = NavType.FloatType },
                navArgument("destinationName") { type = NavType.StringType },
                navArgument("preferredVehicle") { type = NavType.StringType; defaultValue = "taxi" },
            ),
        ) {
            SelectServiceScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSearchingDriver = { tripId ->
                    navController.navigate(searchingDriverRoute(tripId)) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }

        // ── Buscando conductor ────────────────────────────────────────────────

        composable(
            route = Routes.SEARCHING_DRIVER,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) {
            SearchingDriverScreen(
                onNavigateToActiveTrip = { tripId ->
                    navController.navigate(activeTripRoute(tripId)) {
                        popUpTo(Routes.HOME)
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                onNavigateToSafety = {
                    navController.navigate(Routes.SAFETY_CENTER)
                },
            )
        }

        // ── Viaje en curso ────────────────────────────────────────────────────

        composable(
            route = Routes.ACTIVE_TRIP,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            ActiveTripScreen(
                tripId = tripId,
                onTripCompleted = { driverProfileId, driverName, driverAvatarUrl ->
                    navController.navigate(
                        ratingRoute(tripId, driverProfileId, driverName, driverAvatarUrl)
                    ) {
                        popUpTo(Routes.HOME)
                    }
                },
                onTripCancelled = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                onNavigateToChat = { tid ->
                    navController.navigate(chatRoute(tid))
                },
            )
        }

        // ── Calificación ──────────────────────────────────────────────────────

        composable(
            route = Routes.RATING_PLACEHOLDER,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("driverProfileId") { type = NavType.StringType },
                navArgument("driverName") { type = NavType.StringType },
                navArgument("driverAvatarUrl") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            val driverProfileId = backStackEntry.arguments?.getString("driverProfileId") ?: ""
            val driverName = Uri.decode(backStackEntry.arguments?.getString("driverName") ?: "")
            val driverAvatarUrl = backStackEntry.arguments?.getString("driverAvatarUrl")
                ?.let { Uri.decode(it) }
                ?.takeIf { it.isNotBlank() && it != "no_avatar" }

            RatingScreen(
                tripId = tripId,
                driverProfileId = driverProfileId,
                driverName = driverName,
                driverAvatarUrl = driverAvatarUrl,
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
            )
        }

        // ── Billetera ─────────────────────────────────────────────────────────

        composable(Routes.WALLET) {
            WalletScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToTopUp = { navController.navigate(Routes.TOP_UP_REQUEST) },
            )
        }

        composable(Routes.TOP_UP_REQUEST) {
            TopUpRequestScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Actividad (Historial de viajes) ───────────────────────────────────

        composable(Routes.TRIP_HISTORY) {
            TripHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onRepeatTrip = { destinationAddress ->
                    navController.navigate(searchDestinationRoute(presetDestination = destinationAddress))
                },
                onRequestTrip = {
                    navController.navigate(searchDestinationRoute())
                },
                onSelectTab = navigateToTab,
            )
        }

        // ── Cuenta (Perfil) ───────────────────────────────────────────────────

        composable(Routes.PROFILE) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToHistory = { navigateToTab(PassengerTab.ACTIVITY) },
                onNavigateToSafety = { navController.navigate(Routes.SAFETY_CENTER) },
                onNavigateToHelp = { navController.navigate(Routes.HELP_CENTER) },
                onSignedOut = {
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSelectTab = navigateToTab,
            )
        }

        // ── Centro de seguridad ───────────────────────────────────────────────

        composable(Routes.SAFETY_CENTER) {
            SafetyCenterScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // ── Centro de ayuda ───────────────────────────────────────────────────

        composable(Routes.HELP_CENTER) {
            HelpCenterScreen(
                onNavigateBack = { navController.popBackStack() },
                onViewAllTrips = {
                    navController.popBackStack()
                    navigateToTab(PassengerTab.ACTIVITY)
                },
            )
        }

        // ── Chat en viaje ─────────────────────────────────────────────────────

        composable(
            route = Routes.CHAT,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            ChatScreen(
                tripId = tripId,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
