package com.rideapp.passenger.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rideapp.passenger.feature.active_trip.ActiveTripScreen
import com.rideapp.passenger.feature.auth.presentation.ForgotPasswordScreen
import com.rideapp.passenger.feature.auth.presentation.LoginScreen
import com.rideapp.passenger.feature.auth.presentation.RegisterScreen
import com.rideapp.passenger.feature.auth.presentation.WelcomeScreen
import com.rideapp.passenger.feature.chat.ChatScreen
import com.rideapp.passenger.feature.confirm_pickup.ConfirmPickupScreen
import com.rideapp.passenger.feature.home.HomeScreen
import com.rideapp.passenger.feature.profile.ProfileScreen
import com.rideapp.passenger.feature.rating.RatingScreen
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
    const val SEARCH_DESTINATION = "search_destination"
    const val SEARCH_DESTINATION_WITH_PRESET = "search_destination/{presetDestination}"
    const val CONFIRM_PICKUP = "confirm_pickup/{destinationLat}/{destinationLng}/{destinationName}"
    const val SELECT_SERVICE = "select_service/{pickupLat}/{pickupLng}/{pickupAddress}/{destinationLat}/{destinationLng}/{destinationName}"
    const val SEARCHING_DRIVER = "searching_driver/{tripId}"
    const val ACTIVE_TRIP = "active_trip/{tripId}"
    const val RATING_PLACEHOLDER = "rating_placeholder/{tripId}/{driverProfileId}/{driverName}/{driverAvatarUrl}"
    const val WALLET = "wallet"
    const val TOP_UP_REQUEST = "top_up_request"
    const val TRIP_HISTORY = "trip_history"
    const val PROFILE = "profile"
    const val CHAT = "chat/{tripId}"
}

// ─── Helpers para construir rutas con parámetros ──────────────────────────────

fun confirmPickupRoute(destLat: Double, destLng: Double, destName: String): String =
    "confirm_pickup/$destLat/$destLng/${Uri.encode(destName)}"

fun selectServiceRoute(
    pickupLat: Double, pickupLng: Double, pickupAddress: String,
    destLat: Double, destLng: Double, destName: String,
): String = "select_service/$pickupLat/$pickupLng/${Uri.encode(pickupAddress)}/$destLat/$destLng/${Uri.encode(destName)}"

fun searchingDriverRoute(tripId: String): String = "searching_driver/$tripId"
fun activeTripRoute(tripId: String): String = "active_trip/$tripId"
fun ratingRoute(
    tripId: String,
    driverProfileId: String,
    driverName: String,
    driverAvatarUrl: String?,
): String = "rating_placeholder/$tripId/$driverProfileId/${Uri.encode(driverName)}/${Uri.encode(driverAvatarUrl ?: "no_avatar")}"

fun chatRoute(tripId: String): String = "chat/$tripId"
fun searchDestinationWithPresetRoute(presetDestination: String): String =
    "search_destination/${Uri.encode(presetDestination)}"

@Composable
fun PassengerNavGraph(
    navController: NavHostController = rememberNavController()
) {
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
        startDestination = Routes.WELCOME
    ) {

        // ── Bienvenida (estilo Uber en paleta RideApp) ────────────────────────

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
                        popUpTo(Routes.WELCOME) { inclusive = true }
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
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.REGISTER_WITH_PHONE,
            arguments = listOf(
                navArgument("presetPhone") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val presetPhone = Uri.decode(backStackEntry.arguments?.getString("presetPhone") ?: "")
            RegisterScreen(
                presetPhone = presetPhone,
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Home (Inicio) ────────────────────────────────────────────────────

        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToSearch = { navController.navigate(Routes.SEARCH_DESTINATION) },
                onNavigateToSearchWithPreset = { preset ->
                    navController.navigate(searchDestinationWithPresetRoute(preset))
                },
                onNavigateToProfile = { navigateToTab(PassengerTab.ACCOUNT) },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToTripHistory = { navigateToTab(PassengerTab.ACTIVITY) },
                onSelectTab = navigateToTab,
            )
        }

        // ── Opciones (Taxi / Moto) ───────────────────────────────────────────

        composable(Routes.OPTIONS) {
            ServicesScreen(
                onRequestTaxi = { navController.navigate(Routes.SEARCH_DESTINATION) },
                onRequestMoto = { navController.navigate(Routes.SEARCH_DESTINATION) },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToHistory = { navigateToTab(PassengerTab.ACTIVITY) },
                onSelectTab = navigateToTab,
            )
        }

        // ── Búsqueda de destino ───────────────────────────────────────────────

        composable(Routes.SEARCH_DESTINATION) {
            SearchDestinationScreen(
                onNavigateBack = { navController.popBackStack() },
                onDestinationSelected = { name, lat, lng ->
                    navController.navigate(confirmPickupRoute(lat, lng, name))
                }
            )
        }

        // Con destino pre-llenado (desde "Repetir viaje")
        composable(
            route = Routes.SEARCH_DESTINATION_WITH_PRESET,
            arguments = listOf(
                navArgument("presetDestination") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val preset = Uri.decode(backStackEntry.arguments?.getString("presetDestination") ?: "")
            SearchDestinationScreen(
                onNavigateBack = { navController.popBackStack() },
                onDestinationSelected = { name, lat, lng ->
                    navController.navigate(confirmPickupRoute(lat, lng, name))
                },
                presetQuery = preset,
            )
        }

        // ── Confirmar punto de partida ────────────────────────────────────────

        composable(
            route = Routes.CONFIRM_PICKUP,
            arguments = listOf(
                navArgument("destinationLat") { type = NavType.FloatType },
                navArgument("destinationLng") { type = NavType.FloatType },
                navArgument("destinationName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val destLat = backStackEntry.arguments?.getFloat("destinationLat")?.toDouble() ?: 0.0
            val destLng = backStackEntry.arguments?.getFloat("destinationLng")?.toDouble() ?: 0.0
            val destName = Uri.decode(backStackEntry.arguments?.getString("destinationName") ?: "")
            ConfirmPickupScreen(
                onNavigateBack = { navController.popBackStack() },
                onPickupConfirmed = { pickupLat, pickupLng, pickupAddress ->
                    navController.navigate(
                        selectServiceRoute(pickupLat, pickupLng, pickupAddress, destLat, destLng, destName)
                    )
                }
            )
        }

        // ── Selección de servicio ─────────────────────────────────────────────

        composable(
            route = Routes.SELECT_SERVICE,
            arguments = listOf(
                navArgument("pickupLat") { type = NavType.FloatType },
                navArgument("pickupLng") { type = NavType.FloatType },
                navArgument("pickupAddress") { type = NavType.StringType },
                navArgument("destinationLat") { type = NavType.FloatType },
                navArgument("destinationLng") { type = NavType.FloatType },
                navArgument("destinationName") { type = NavType.StringType }
            )
        ) {
            SelectServiceScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSearchingDriver = { tripId ->
                    navController.navigate(searchingDriverRoute(tripId)) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }

        // ── Buscando conductor ────────────────────────────────────────────────

        composable(
            route = Routes.SEARCHING_DRIVER,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType }
            )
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
                }
            )
        }

        // ── Viaje en curso ────────────────────────────────────────────────────

        composable(
            route = Routes.ACTIVE_TRIP,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType }
            )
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
                onNavigateToChat = { tid ->
                    navController.navigate(chatRoute(tid))
                }
            )
        }

        // ── Calificación (Fase D) ─────────────────────────────────────────────

        composable(
            route = Routes.RATING_PLACEHOLDER,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("driverProfileId") { type = NavType.StringType },
                navArgument("driverName") { type = NavType.StringType },
                navArgument("driverAvatarUrl") { type = NavType.StringType; nullable = true; defaultValue = null },
            )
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
                }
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
            TopUpRequestScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // ── Historial de viajes (Actividad) ──────────────────────────────────

        composable(Routes.TRIP_HISTORY) {
            TripHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onRepeatTrip = { destinationAddress ->
                    if (destinationAddress.isNotBlank()) {
                        navController.navigate(searchDestinationWithPresetRoute(destinationAddress))
                    } else {
                        navController.navigate(Routes.SEARCH_DESTINATION)
                    }
                },
                onSelectTab = navigateToTab,
            )
        }

        // ── Perfil y cuenta ──────────────────────────────────────────────────

        composable(Routes.PROFILE) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToWallet = { navController.navigate(Routes.WALLET) },
                onNavigateToHistory = { navigateToTab(PassengerTab.ACTIVITY) },
                onSignedOut = {
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSelectTab = navigateToTab,
            )
        }

        // ── Chat en viaje ─────────────────────────────────────────────────────

        composable(
            route = Routes.CHAT,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            // El ChatViewModel resuelve el usuario actual desde Supabase Auth
            ChatScreen(
                tripId = tripId,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
