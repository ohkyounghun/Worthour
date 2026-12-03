package com.worthour.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.worthour.ui.account.AccountScreen
import com.worthour.ui.add.AddSubscriptionScreen
import com.worthour.ui.detail.SubscriptionDetailScreen
import com.worthour.ui.home.HomeScreen
import com.worthour.ui.insights.InsightsScreen
import com.worthour.ui.notification.NotificationScreen
import com.worthour.ui.permission.PermissionScreen
import com.worthour.ui.qr.QrImportPreviewScreen
import com.worthour.ui.qr.QrSharingScreen

object Screen {
    const val HOME = "home"
    const val ADD_SUBSCRIPTION = "add_subscription"
    const val EDIT_SUBSCRIPTION = "edit_subscription/{subscriptionId}"
    const val PERMISSION = "permission"
    const val DETAIL = "detail/{subscriptionId}"
    const val INSIGHTS = "insights"
    const val NOTIFICATIONS = "notifications"
    const val ACCOUNT = "account"
    const val QR_SHARING = "qr_sharing"
    const val QR_IMPORT_PREVIEW = "qr_import_preview/{scannedJson}"

    fun detailRoute(subscriptionId: Long) = "detail/$subscriptionId"
    fun editRoute(subscriptionId: Long) = "edit_subscription/$subscriptionId"
    fun qrImportPreviewRoute(scannedJson: String) = "qr_import_preview/${android.net.Uri.encode(scannedJson)}"
}

@Composable
fun WorthourNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.HOME,
    deepLinkSubscriptionId: Long? = null
) {
    LaunchedEffect(deepLinkSubscriptionId) {
        if (deepLinkSubscriptionId != null && deepLinkSubscriptionId > 0L) {
            navController.navigate(Screen.detailRoute(deepLinkSubscriptionId))
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Screen.HOME) {
            HomeScreen(
                onNavigateToAdd = { navController.navigate(Screen.ADD_SUBSCRIPTION) },
                onNavigateToDetail = { id -> navController.navigate(Screen.detailRoute(id)) },
                onNavigateToInsights = { navController.navigate(Screen.INSIGHTS) },
                onNavigateToNotifications = { navController.navigate(Screen.NOTIFICATIONS) },
                onNavigateToPermission = { navController.navigate(Screen.PERMISSION) },
                onNavigateToAccount = { navController.navigate(Screen.ACCOUNT) },
                onNavigateToQrSharing = { navController.navigate(Screen.QR_SHARING) }
            )
        }

        composable(Screen.ADD_SUBSCRIPTION) {
            AddSubscriptionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EDIT_SUBSCRIPTION,
            arguments = listOf(navArgument("subscriptionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val subscriptionId = backStackEntry.arguments?.getLong("subscriptionId") ?: 0L
            AddSubscriptionScreen(
                subscriptionId = subscriptionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.PERMISSION) {
            PermissionScreen(
                onPermissionGranted = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.DETAIL,
            arguments = listOf(navArgument("subscriptionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val subscriptionId = backStackEntry.arguments?.getLong("subscriptionId") ?: 0L
            SubscriptionDetailScreen(
                subscriptionId = subscriptionId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEdit = { id -> navController.navigate(Screen.editRoute(id)) }
            )
        }

        composable(Screen.INSIGHTS) {
            InsightsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.NOTIFICATIONS) {
            NotificationScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ACCOUNT) {
            AccountScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.QR_SHARING) {
            QrSharingScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToImportPreview = { jsonString ->
                    navController.navigate(Screen.qrImportPreviewRoute(jsonString))
                }
            )
        }

        composable(
            route = Screen.QR_IMPORT_PREVIEW,
            arguments = listOf(navArgument("scannedJson") { type = NavType.StringType })
        ) { backStackEntry ->
            val scannedJson = backStackEntry.arguments?.getString("scannedJson") ?: "[]"
            QrImportPreviewScreen(
                scannedJsonString = scannedJson,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.popBackStack(Screen.HOME, inclusive = false)
                }
            )
        }
    }
}
