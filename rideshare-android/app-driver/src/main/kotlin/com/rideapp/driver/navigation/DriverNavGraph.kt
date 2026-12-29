package com.rideapp.driver.navigation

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
import com.rideapp.driver.feature.active_trip.DriverActiveTripScreen
import com.rideapp.driver.feature.auth.presentation.DriverAuthViewModel
import com.rideapp.driver.feature.auth.presentation.DriverLoginScreen
import com.rideapp.driver.feature.auth.presentation.DriverNavEvent
import com.rideapp.driver.feature.auth.presentation.DriverRegisterScreen
import com.rideapp.driver.feature.auth.presentation.PendingApprovalScreen
import com.rideapp.driver.feature.chat.ChatScreen
import com.rideapp.driver.feature.earnings.EarningsScreen
import com.rideapp.driver.feature.earnings.WithdrawScreen
import com.rideapp.driver.feature.history.DriverTripHistoryScreen
import com.rideapp.driver.feature.profile.DriverProfileScreen
import com.rideapp.driver.feature.rating.DriverRatingScreen
import com.rideapp.driver.feature.status.DriverStatusScreen
import com.rideapp.driver.feature.trip_request.TripRequestScreen

import com.rideapp.driver.ui.DriverTab

data class IncomingTripPayload(
    val tripId: String,
    val originAddress: String,
    val destinationAddress: String,
    val estimatedFare: Double,
    val vehicleType: String,
)

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val PENDING_APPROVAL = "pending_approval"
    const val HOME = "home"
    const val DRIVER_STATUS = "driver_status"
    const val TRIP_REQUEST = "trip_request/{tripId}/{originAddress}/{destinationAddress}/{estimatedFare}/{vehicleType}"
    const val DRIVER_ACTIVE_TRIP = "driver_active_trip/{tripId}"
    const val DRIVER_RATING = "driver_rating/{tripId}/{passengerProfileId}/{passengerName}"
    const val EARNINGS = "earnings"
    const val DRIVER_HISTORY = "driver_history"
    const val WITHDRAW = "withdraw"
    const val DRIVER_PROFILE = "driver_profile"
    const val DRIVER_CHAT = "driver_chat/{tripId}"
}

fun tripRequestRoute(
    tripId: String,
    originAddress: String,
    destinationAddress: String,
    estimatedFare: Double,
    vehicleType: String,
): String = "trip_request/$tripId/${Uri.encode(originAddress)}/${Uri.encode(destinationAddress)}/$estimatedFare/$vehicleType"

fun driverActiveTripRoute(tripId: String): String = "driver_active_trip/$tripId"

fun driverRatingRoute(
    tripId: String,
    passengerProfileId: String,
    passengerName: String,
): String = "driver_rating/$tripId/$passengerProfileId/${Uri.encode(passengerName)}"

fun driverChatRoute(tripId: String): String = "driver_chat/$tripId"

@Composable
fun DriverNavGraph(
    navController: NavHostController = rememberNavController(),
    pendingTripRequest: IncomingTripPayload? = null,
    onConsumePendingTripRequest: () -> Unit = {},
) {
    val authViewModel: DriverAuthViewModel = hiltViewModel()
    val activeSessionUser by authViewModel.activeSessionUser.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(activeSessionUser, currentRoute) {
        val user = activeSessionUser
        if (user != null && user.role == UserRole.DRIVER && currentRoute == Routes.LOGIN) {
            authViewModel.restoreSessionIfDriver(user)
        }
    }

    LaunchedEffect(authViewModel) {
        authViewModel.navEvents.collect { event ->
            if (currentRoute == Routes.LOGIN) {
                when (event) {
                    DriverNavEvent.NavigateToHome -> navController.navigate(Routes.DRIVER_STATUS) {
                        popUpTo(0) { inclusive = true }
                    }
                    DriverNavEvent.NavigateToPendingApproval -> navController.navigate(Routes.PENDING_APPROVAL) {
                        popUpTo(0) { inclusive = true }
                    }
                    else -> Unit
                }
            }
        }
    }

    LaunchedEffect(pendingTripRequest, activeSessionUser, currentRoute) {
        val payload = pendingTripRequest ?: return@LaunchedEffect
        val readyForRequest = currentRoute == Routes.DRIVER_STATUS || currentRoute == Routes.HOME
        if (activeSessionUser != null && readyForRequest) {
            onConsumePendingTripRequest()
            navController.navigate(
                tripRequestRoute(
                    tripId = payload.tripId,
                    originAddress = payload.originAddress.ifBlank { "Origen" },
                    destinationAddress = payload.destinationAddress.ifBlank { "Destino" },
                    estimatedFare = payload.estimatedFare,
                    vehicleType = payload.vehicleType.ifBlank { "taxi" },
                )
            ) {
                launchSingleTop = true
            }
        }
    }

    val openTripRequest: (IncomingTripPayload) -> Unit = { payload ->
        navController.navigate(
            tripRequestRoute(
                tripId = payload.tripId,
                originAddress = payload.originAddress.ifBlank { "Origen" },
                destinationAddress = payload.destinationAddress.ifBlank { "Destino" },
                estimatedFare = payload.estimatedFare,
                vehicleType = payload.vehicleType.ifBlank { "taxi" },
            )
        ) {
            launchSingleTop = true
        }
    }

    val navigateToTab: (DriverTab) -> Unit = { tab ->
        val route = when (tab) {
            DriverTab.HOME -> Routes.DRIVER_STATUS
            DriverTab.EARNINGS -> Routes.EARNINGS
            DriverTab.ACTIVITY -> Routes.DRIVER_HISTORY
            DriverTab.PROFILE -> Routes.DRIVER_PROFILE
        }
        navController.navigate(route) {
            popUpTo(Routes.DRIVER_STATUS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        // ── Auth ──────────────────────────────────────────────────────────────

        composable(Routes.LOGIN) {
            DriverLoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToHome = {
                    navController.navigate(Routes.DRIVER_STATUS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToPendingApproval = {
                    navController.navigate(Routes.PENDING_APPROVAL) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            DriverRegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onNavigateToPendingApproval = {
                    navController.navigate(Routes.PENDING_APPROVAL) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.PENDING_APPROVAL) {
            PendingApprovalScreen(
                onNavigateToLogin = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.PENDING_APPROVAL) { inclusive = true }
                    }
                }
            )
        }

        // HOME redirige a DRIVER_STATUS (compatibilidad con referencias existentes)
        composable(Routes.HOME) {
            DriverStatusScreen(
                onTripRequestReceived = openTripRequest,
                onNavigateToEarnings = {
                    navController.navigate(Routes.EARNINGS)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.DRIVER_HISTORY)
                },
                onNavigateToProfile = {
                    navController.navigate(Routes.DRIVER_PROFILE)
                }
            )
        }

        // ── Panel del conductor ───────────────────────────────────────────────

        composable(Routes.DRIVER_STATUS) {
            DriverStatusScreen(
                onTripRequestReceived = openTripRequest,
                onNavigateToEarnings = {
                    navController.navigate(Routes.EARNINGS)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.DRIVER_HISTORY)
                },
                onNavigateToProfile = {
                    navController.navigate(Routes.DRIVER_PROFILE)
                }
            )
        }

        // ── Solicitud de viaje entrante ───────────────────────────────────────

        composable(
            route = Routes.TRIP_REQUEST,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("originAddress") { type = NavType.StringType },
                navArgument("destinationAddress") { type = NavType.StringType },
                navArgument("estimatedFare") { type = NavType.FloatType },
                navArgument("vehicleType") { type = NavType.StringType },
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            val originAddress = Uri.decode(backStackEntry.arguments?.getString("originAddress") ?: "")
            val destinationAddress = Uri.decode(backStackEntry.arguments?.getString("destinationAddress") ?: "")
            val estimatedFare = backStackEntry.arguments?.getFloat("estimatedFare")?.toDouble() ?: 0.0
            val vehicleType = backStackEntry.arguments?.getString("vehicleType") ?: "taxi"

            TripRequestScreen(
                tripId = tripId,
                originAddress = originAddress,
                destinationAddress = destinationAddress,
                estimatedFare = estimatedFare,
                vehicleType = vehicleType,
                onAccepted = { acceptedTripId ->
                    navController.navigate(driverActiveTripRoute(acceptedTripId)) {
                        popUpTo(Routes.DRIVER_STATUS)
                    }
                },
                onRejected = {
                    navController.popBackStack()
                }
            )
        }

        // ── Viaje activo (conductor) ──────────────────────────────────────────

        composable(
            route = Routes.DRIVER_ACTIVE_TRIP,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            DriverActiveTripScreen(
                tripId = tripId,
                onTripCompleted = { passengerProfileId, passengerName ->
                    navController.navigate(
                        driverRatingRoute(tripId, passengerProfileId, passengerName)
                    ) {
                        popUpTo(Routes.DRIVER_STATUS)
                    }
                },
                onTripCancelled = {
                    navController.navigate(Routes.DRIVER_STATUS) {
                        popUpTo(Routes.DRIVER_STATUS) { inclusive = true }
                    }
                },
                onNavigateToChat = { tid ->
                    navController.navigate(driverChatRoute(tid))
                }
            )
        }

        // ── Calificación (Fase D) ─────────────────────────────────────────────

        composable(
            route = Routes.DRIVER_RATING,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("passengerProfileId") { type = NavType.StringType },
                navArgument("passengerName") { type = NavType.StringType },
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            val passengerProfileId = backStackEntry.arguments?.getString("passengerProfileId") ?: ""
            val passengerName = Uri.decode(backStackEntry.arguments?.getString("passengerName") ?: "")
            DriverRatingScreen(
                tripId = tripId,
                passengerProfileId = passengerProfileId,
                passengerName = passengerName,
                onNavigateToDriverStatus = {
                    navController.navigate(Routes.DRIVER_STATUS) {
                        popUpTo(Routes.DRIVER_STATUS) { inclusive = true }
                    }
                }
            )
        }

        // ── Ganancias y retiros ───────────────────────────────────────────────

        composable(Routes.EARNINGS) {
            EarningsScreen(
                onNavigateBack = { navigateToTab(DriverTab.HOME) },
                onNavigateToWithdraw = { navController.navigate(Routes.WITHDRAW) },
                onSelectTab = navigateToTab,
            )
        }

        composable(Routes.DRIVER_HISTORY) {
            DriverTripHistoryScreen(
                onNavigateToHome = { navigateToTab(DriverTab.HOME) },
                onNavigateToEarnings = { navigateToTab(DriverTab.EARNINGS) },
                onNavigateToProfile = { navigateToTab(DriverTab.PROFILE) },
            )
        }

        composable(Routes.WITHDRAW) {
            WithdrawScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // ── Perfil del conductor ──────────────────────────────────────────────

        composable(Routes.DRIVER_PROFILE) {
            DriverProfileScreen(
                onNavigateBack = { navigateToTab(DriverTab.HOME) },
                onSignedOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSelectTab = navigateToTab,
            )
        }

        // ── Chat en viaje ─────────────────────────────────────────────────────

        composable(
            route = Routes.DRIVER_CHAT,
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
