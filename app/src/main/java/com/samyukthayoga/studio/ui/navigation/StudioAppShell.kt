package com.samyukthayoga.studio.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.StudioViewModelFactory
import com.samyukthayoga.studio.ui.screens.breathing.BreathingStudioScreen
import com.samyukthayoga.studio.ui.screens.breathing.BreathingViewModel
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalScreen
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalViewModel
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft

private data class NavDestinationItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun StudioAppShell(
    repository: StudioRepository,
    currentUserId: String,
    verifiedMemberId: String,
    onLogout: () -> Unit = {}
) {
    val studioId = StudioRepository.DEFAULT_STUDIO_ID
    val vmKey = remember(currentUserId, studioId) { "${currentUserId}_$studioId" }
    val factory = remember(repository, studioId) { StudioViewModelFactory(repository, studioId) }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val memberDestinations = remember {
        listOf(
            NavDestinationItem(AppRoute.MemberPortal, "Sanctuary", Icons.Default.Spa, "nav_member_portal"),
            NavDestinationItem(AppRoute.BreathingStudio, "Breathing", Icons.Default.Air, "nav_breathing_studio")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialCream)
    ) {
        val useRail = maxWidth >= 600.dp

        val navBarColors = NavigationBarItemDefaults.colors(
            selectedIconColor = BookTrialClayDark,
            selectedTextColor = BookTrialClayDark,
            indicatorColor = BookTrialClaySoft,
            unselectedIconColor = BookTrialInkSoft,
            unselectedTextColor = BookTrialInkMuted
        )
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = BookTrialClayDark,
            selectedTextColor = BookTrialClayDark,
            indicatorColor = BookTrialClaySoft,
            unselectedIconColor = BookTrialInkSoft,
            unselectedTextColor = BookTrialInkMuted
        )

        Scaffold(
            containerColor = BookTrialCream,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = BookTrialBorder)
                        NavigationBar(containerColor = BookTrialCardSurface) {
                            memberDestinations.forEach { item ->
                                val selected = currentDest?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(navController, item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    colors = navBarColors,
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = BookTrialCardSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        memberDestinations.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(navController, item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                colors = railColors,
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = onLogout,
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Log out",
                                    tint = BookTrialError
                                )
                            },
                            label = { Text("Logout", color = BookTrialError) },
                            colors = railColors,
                            modifier = Modifier.testTag("rail_logout_button")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    ) {
                        MemberNavHost(
                            vmKey = vmKey,
                            navController = navController,
                            verifiedMemberId = verifiedMemberId,
                            factory = factory,
                            snackbarHostState = snackbarHostState,
                            onLogout = onLogout
                        )
                    }
                }
            }
        }
    }
}

private fun navigateTopLevel(navController: NavHostController, route: AppRoute) {
    navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun MemberNavHost(
    vmKey: String,
    navController: NavHostController,
    verifiedMemberId: String,
    factory: StudioViewModelFactory,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.MemberPortal
    ) {
        composable<AppRoute.MemberPortal> {
            val vm: MemberPortalViewModel = viewModel(key = vmKey, factory = factory)
            LaunchedEffect(verifiedMemberId) {
                vm.setTargetMemberId(verifiedMemberId)
            }
            MemberPortalScreen(
                viewModel = vm,
                snackbarHostState = snackbarHostState,
                onOpenBreathing = { navigateTopLevel(navController, AppRoute.BreathingStudio) },
                onLogout = onLogout
            )
        }
        composable<AppRoute.BreathingStudio> {
            val context = LocalContext.current
            val breathingFactory = remember(context) { BreathingViewModel.Factory(context) }
            val vm: BreathingViewModel = viewModel(key = "${vmKey}_breathing", factory = breathingFactory)
            BreathingStudioScreen(viewModel = vm)
        }
    }
}
