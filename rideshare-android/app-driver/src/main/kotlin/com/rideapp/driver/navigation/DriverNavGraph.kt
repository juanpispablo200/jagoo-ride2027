package com.rideapp.driver.navigation

import android.net.Uri
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.Composable
import com.rideapp.driver.feature.auth.presentation.DriverLoginScreen
import com.rideapp.driver.feature.auth.presentation.DriverRegisterScreen
import com.rideapp.driver.feature.auth.presentation.PendingApprovalScreen
import com.rideapp.driver.feature.status.DriverStatusScreen
import com.rideapp.driver.feature.trip_request.TripRequestScreen
import com.rideapp.driver.feature.active_trip.DriverActiveTripScreen
import com.rideapp.driver.feature.rating.DriverRatingPlaceholderScreen

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val PENDING_APPROVAL = "pending_approval"
    const val HOME = "home"
    const val DRIVER_STATUS = "driver_status"
    const val TRIP_REQUEST = "trip_request/{tripId}/{originAddress}/{destinationAddress}/{estimatedFare}/{vehicleType}"
    const val DRIVER_ACTIVE_TRIP = "driver_active_trip/{tripId}"
    const val DRIVER_RATING = "driver_rating"
}

fun tripRequestRoute(
    tripId: String,
    originAddress: String,
    destinationAddress: String,
    estimatedFare: Double,
    vehicleType: String,
): String = "trip_request/$tripId/${Uri.encode(originAddress)}/${Uri.encode(destinationAddress)}/$estimatedFare/$vehicleType"

fun driverActiveTripRoute(tripId: String): String = "driver_active_trip/$tripId"

@Composable
fun DriverNavGraph(
    navController: NavHostController = rememberNavController()
) {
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
                onTripRequestReceived = { tripId ->
                    // Sin datos de FCM aquí; la navegación real la maneja MainActivity
                }
            )
        }

        // ── Panel del conductor ───────────────────────────────────────────────

        composable(Routes.DRIVER_STATUS) {
            DriverStatusScreen(
                onTripRequestReceived = { tripId ->
                    // Sin datos de FCM aquí; la navegación real la maneja MainActivity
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
                onTripCompleted = {
                    navController.navigate(Routes.DRIVER_RATING) {
                        popUpTo(Routes.DRIVER_STATUS)
                    }
                }
            )
        }

        // ── Calificación (Fase D) ─────────────────────────────────────────────

        composable(Routes.DRIVER_RATING) {
            DriverRatingPlaceholderScreen(
                onDone = {
                    navController.navigate(Routes.DRIVER_STATUS) {
                        popUpTo(Routes.DRIVER_STATUS) { inclusive = true }
                    }
                }
            )
        }
    }
}
