package com.rideapp.driver.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rideapp.driver.feature.auth.presentation.DriverLoginScreen
import com.rideapp.driver.feature.auth.presentation.DriverRegisterScreen
import com.rideapp.driver.feature.auth.presentation.PendingApprovalScreen

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val PENDING_APPROVAL = "pending_approval"
    const val HOME = "home"
}

@Composable
fun DriverNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            DriverLoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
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

        composable(Routes.HOME) {
            DriverHomePlaceholder()
        }
    }
}

@Composable
private fun DriverHomePlaceholder() {
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Panel del conductor",
                style = MaterialTheme.typography.headlineMedium
            )
        }
    }
}
