package com.samyukthayoga.studio.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelfImprovement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.samyukthayoga.studio.ui.screens.mindfulness.MindfulnessScreen
import com.samyukthayoga.studio.ui.screens.mindfulness.MindfulnessViewModel
import com.samyukthayoga.studio.ui.screens.progress.ProgressScreen
import com.samyukthayoga.studio.ui.screens.studymaterials.StudyMaterialsScreen
import com.samyukthayoga.studio.ui.screens.studymaterials.StudyMaterialsViewModel
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft

private data class ClientNavDestination(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun StudioAppShell(
    repository: StudioRepository,
    currentUserId: String,
    verifiedMemberId: String? = null,
    onLogout: () -> Unit = {}
) {
    val studioId = StudioRepository.DEFAULT_STUDIO_ID
    val vmKey = remember(currentUserId, studioId) { "${currentUserId}_$studioId" }
    val factory = remember(repository, studioId) { StudioViewModelFactory(repository, studioId) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val clientDestinations = remember {
        listOf(
            ClientNavDestination(AppRoute.MemberPortal, "Profile", Icons.Default.Person, "nav_member_portal"),
            ClientNavDestination(AppRoute.BreathingStudio, "Breathing", Icons.Default.Air, "nav_breathing_studio"),
            ClientNavDestination(AppRoute.Mindfulness, "Mindfulness", Icons.Default.SelfImprovement, "nav_mindfulness_studio"),
            ClientNavDestination(AppRoute.StudyMaterials, "Study", Icons.Default.MenuBook, "nav_study_materials"),
            ClientNavDestination(AppRoute.Progress, "Progress", Icons.Default.EmojiEvents, "nav_progress_studio")
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialCream)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = BookTrialCream,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    StudioBottomNavBar(
                        navController = navController,
                        destinations = clientDestinations
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    StudioSideNavRail(
                        navController = navController,
                        destinations = clientDestinations,
                        onLogout = onLogout
                    )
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
                        ClientNavHost(
                            vmKey = vmKey,
                            navController = navController,
                            verifiedMemberId = verifiedMemberId,
                            repository = repository,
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

@Composable
private fun StudioBottomNavBar(
    navController: NavHostController,
    destinations: List<ClientNavDestination>
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val navBarColors = NavigationBarItemDefaults.colors(
        selectedIconColor = BookTrialClayDark,
        selectedTextColor = BookTrialClayDark,
        indicatorColor = BookTrialClaySoft,
        unselectedIconColor = BookTrialInkSoft,
        unselectedTextColor = BookTrialInkMuted
    )

    Column {
        HorizontalDivider(color = BookTrialBorder)
        NavigationBar(containerColor = BookTrialCardSurface) {
            destinations.forEach { item ->
                val selected = currentDest?.hasRoute(item.route::class) == true
                val onClick = remember(navController, item.route) {
                    { navigateTopLevel(navController, item.route) }
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = onClick,
                    icon = { Icon(item.icon, contentDescription = item.label) },
                    label = {
                        Text(
                            text = item.label,
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 11.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = navBarColors,
                    modifier = Modifier.testTag(item.testTag)
                )
            }
        }
    }
}

@Composable
private fun StudioSideNavRail(
    navController: NavHostController,
    destinations: List<ClientNavDestination>,
    onLogout: () -> Unit
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val railColors = NavigationRailItemDefaults.colors(
        selectedIconColor = BookTrialClayDark,
        selectedTextColor = BookTrialClayDark,
        indicatorColor = BookTrialClaySoft,
        unselectedIconColor = BookTrialInkSoft,
        unselectedTextColor = BookTrialInkMuted
    )

    NavigationRail(
        containerColor = BookTrialCardSurface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        destinations.forEach { item ->
            val selected = currentDest?.hasRoute(item.route::class) == true
            val onClick = remember(navController, item.route) {
                { navigateTopLevel(navController, item.route) }
            }
            NavigationRailItem(
                selected = selected,
                onClick = onClick,
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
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
                    Icons.AutoMirrored.Filled.ExitToApp,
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
private fun ClientNavHost(
    vmKey: String,
    navController: NavHostController,
    verifiedMemberId: String?,
    repository: StudioRepository,
    factory: StudioViewModelFactory,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    val sharedPortalVm: MemberPortalViewModel = viewModel(key = vmKey, factory = factory)
    LaunchedEffect(verifiedMemberId) {
        sharedPortalVm.setTargetMemberId(verifiedMemberId)
    }

    NavHost(
        navController = navController,
        startDestination = AppRoute.MemberPortal,
        enterTransition = { fadeIn(animationSpec = tween(150)) },
        exitTransition = { fadeOut(animationSpec = tween(120)) },
        popEnterTransition = { fadeIn(animationSpec = tween(150)) },
        popExitTransition = { fadeOut(animationSpec = tween(120)) }
    ) {
        composable<AppRoute.MemberPortal> {
            MemberPortalScreen(
                viewModel = sharedPortalVm,
                snackbarHostState = snackbarHostState,
                onOpenRewards = { navigateTopLevel(navController, AppRoute.Progress) },
                onLogout = onLogout
            )
        }
        composable<AppRoute.BreathingStudio> {
            val context = LocalContext.current
            val breathingFactory = remember(context) { BreathingViewModel.Factory(context) }
            val vm: BreathingViewModel = viewModel(key = "${vmKey}_breathing", factory = breathingFactory)
            BreathingStudioScreen(viewModel = vm)
        }
        composable<AppRoute.Mindfulness> {
            val mindfulnessFactory = remember(repository) {
                MindfulnessViewModel.Factory(repository)
            }
            val vm: MindfulnessViewModel = viewModel(key = "${vmKey}_mindfulness", factory = mindfulnessFactory)
            MindfulnessScreen(
                viewModel = vm,
                snackbarHostState = snackbarHostState
            )
        }
        composable<AppRoute.StudyMaterials> {
            val studyFactory = remember(repository) {
                StudyMaterialsViewModel.Factory(repository)
            }
            val vm: StudyMaterialsViewModel = viewModel(key = "${vmKey}_study", factory = studyFactory)
            StudyMaterialsScreen(
                viewModel = vm,
                snackbarHostState = snackbarHostState
            )
        }
        composable<AppRoute.Progress> {
            ProgressScreen(
                viewModel = sharedPortalVm,
                snackbarHostState = snackbarHostState
            )
        }
    }
}
