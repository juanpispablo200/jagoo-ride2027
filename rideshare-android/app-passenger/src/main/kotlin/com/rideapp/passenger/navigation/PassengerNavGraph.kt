package com.rideapp.passenger.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.rideapp.passenger.feature.confirm_pickup.ConfirmPickupScreen
import com.rideapp.passenger.feature.home.HomeScreen
import com.rideapp.passenger.feature.search_destination.SearchDestinationScreen
import com.rideapp.passenger.feature.searching_driver.SearchingDriverScreen
import com.rideapp.passenger.feature.select_service.SelectServiceScreen

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val SEARCH_DESTINATION = "search_destination"
    const val CONFIRM_PICKUP = "confirm_pickup/{destinationLat}/{destinationLng}/{destinationName}"
    const val SELECT_SERVICE = "select_service/{pickupLat}/{pickupLng}/{pickupAddress}/{destinationLat}/{destinationLng}/{destinationName}"
    const val SEARCHING_DRIVER = "searching_driver/{tripId}"
    const val ACTIVE_TRIP = "active_trip/{tripId}"
    const val RATING_PLACEHOLDER = "rating_placeholder"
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

@Composable
fun PassengerNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {

        // ── Auth ──────────────────────────────────────────────────────────────

        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Home ──────────────────────────────────────────────────────────────

        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToSearch = { navController.navigate(Routes.SEARCH_DESTINATION) },
                onNavigateToProfile = { /* Fase D */ }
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
                onTripCompleted = {
                    navController.navigate(Routes.RATING_PLACEHOLDER) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }

        // ── Calificación (Fase D) ─────────────────────────────────────────────

        composable(Routes.RATING_PLACEHOLDER) {
            RatingPlaceholderScreen(
                onDone = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }
    }
}

/** Placeholder de calificación — se implementa en Fase D */
@Composable
private fun RatingPlaceholderScreen(onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "¡Viaje completado!",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "La calificación del conductor estará disponible en la Fase D.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al inicio")
        }
    }
}
