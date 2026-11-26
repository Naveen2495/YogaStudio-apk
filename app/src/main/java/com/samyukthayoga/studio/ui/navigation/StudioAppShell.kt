package com.samyukthayoga.studio.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.content.Context
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.local.SeedDataProvider
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.StudioViewModelFactory
import com.samyukthayoga.studio.ui.screens.attendance.AttendanceScreen
import com.samyukthayoga.studio.ui.screens.attendance.AttendanceViewModel
import com.samyukthayoga.studio.ui.screens.breathing.BreathingStudioScreen
import com.samyukthayoga.studio.ui.screens.breathing.BreathingViewModel
import com.samyukthayoga.studio.ui.screens.classes.ClassSchedulingScreen
import com.samyukthayoga.studio.ui.screens.classes.ClassesScreen
import com.samyukthayoga.studio.ui.screens.classes.ClassesViewModel
import com.samyukthayoga.studio.ui.screens.dashboard.DashboardScreen
import com.samyukthayoga.studio.ui.screens.dashboard.DashboardViewModel
import com.samyukthayoga.studio.ui.screens.leads.LeadsScreen
import com.samyukthayoga.studio.ui.screens.leads.LeadsViewModel
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalScreen
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalViewModel
import com.samyukthayoga.studio.ui.screens.membership.MembershipScreen
import com.samyukthayoga.studio.ui.screens.membership.MembershipViewModel
import com.samyukthayoga.studio.ui.screens.packages.PackagesScreen
import com.samyukthayoga.studio.ui.screens.packages.PackagesViewModel
import com.samyukthayoga.studio.ui.screens.settings.SettingsScreen
import com.samyukthayoga.studio.ui.screens.settings.SettingsViewModel
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.StatusDangerBg

private data class NavDestinationItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioAppShell(
    repository: StudioRepository,
    currentUserId: String,
    currentUserEmail: String = "",
    accountRole: UserRole = UserRole.MEMBER,
    verifiedMemberId: String? = null,
    isFreshLogin: Boolean = false,
    onFreshLoginConsumed: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val studioId = StudioRepository.DEFAULT_STUDIO_ID
    val vmKey = remember(currentUserId, studioId) { "${currentUserId}_$studioId" }
    val factory = remember(repository, studioId) { StudioViewModelFactory(repository, studioId) }

    val rolePrefs = remember(currentUserId) {
        context.getSharedPreferences("samyuktha_workspace_prefs", Context.MODE_PRIVATE)
    }
    val rolePrefKey = remember(currentUserId) { "active_role_$currentUserId" }
    val cachedRoleForUser = remember(currentUserId, accountRole) {
        rolePrefs.getString(rolePrefKey, accountRole.name) ?: accountRole.name
    }

    val settingsState by repository.observeSettings(studioId).collectAsStateWithLifecycle(initialValue = null)
    val settings = settingsState ?: SeedDataProvider.defaultSettings.copy(
        id = studioId,
        userId = studioId,
        activeRole = cachedRoleForUser
    )

    val effectiveAccountRole = remember(accountRole, currentUserEmail, settingsState?.email) {
        if (accountRole == UserRole.ADMIN) {
            UserRole.ADMIN
        } else {
            val fromStudioEmail = AuthSessionManager.resolveAccountRole(
                email = currentUserEmail,
                studioAdminEmail = settingsState?.email
            )
            if (fromStudioEmail == UserRole.ADMIN) UserRole.ADMIN else accountRole
        }
    }

    val activeRole = remember(effectiveAccountRole, settings.activeRole, isFreshLogin) {
        val persistedRoleName = if (isFreshLogin && effectiveAccountRole == UserRole.ADMIN) {
            UserRole.ADMIN.name
        } else {
            settings.activeRole
        }
        AuthSessionManager.resolveEffectiveWorkspaceRole(
            accountRole = effectiveAccountRole,
            persistedRoleName = persistedRoleName,
            fallbackRole = effectiveAccountRole
        )
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(currentUserId, studioId, isFreshLogin, effectiveAccountRole) {
        runCatching {
            if (effectiveAccountRole != UserRole.MEMBER) {
                repository.ensureSeededForStudio(studioId)
            }
            if (isFreshLogin) {
                if (effectiveAccountRole == UserRole.ADMIN) {
                    repository.switchWorkspaceRole(UserRole.ADMIN)
                    rolePrefs.edit().putString(rolePrefKey, UserRole.ADMIN.name).apply()
                } else {
                    rolePrefs.edit().putString(rolePrefKey, effectiveAccountRole.name).apply()
                }
                onFreshLoginConsumed()
            }
        }.onFailure { err ->
            snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to sync Firestore workspace")
        }
    }

    LaunchedEffect(settingsState?.activeRole, effectiveAccountRole, isFreshLogin) {
        val persisted = settingsState?.activeRole
        if (!isFreshLogin && persisted != null && effectiveAccountRole == UserRole.ADMIN) {
            rolePrefs.edit().putString(rolePrefKey, persisted).apply()
        }
    }

    var showMoreSheet by remember { mutableStateOf(false) }

    val startDestination: AppRoute = when (activeRole) {
        UserRole.ADMIN -> AppRoute.Dashboard
        UserRole.MANAGER -> AppRoute.Attendance
        UserRole.MEMBER -> AppRoute.MemberPortal
    }

    LaunchedEffect(activeRole) {
        navigateTopLevel(navController, startDestination)
    }

    val staffDestinations = remember(activeRole) {
        buildList {
            if (activeRole == UserRole.ADMIN) {
                add(NavDestinationItem(AppRoute.Dashboard, "Dashboard", Icons.Default.Dashboard, "nav_dashboard"))
            }
            add(NavDestinationItem(AppRoute.Attendance, "Attendance", Icons.Default.HowToReg, "nav_attendance"))
            add(NavDestinationItem(AppRoute.Members, "Members", Icons.Default.Groups, "nav_members"))
            add(NavDestinationItem(AppRoute.Leads, "Leads", Icons.Default.PersonAdd, "nav_leads"))
            add(NavDestinationItem(AppRoute.Packages, "Packages", Icons.Default.Sell, "nav_packages"))
            add(NavDestinationItem(AppRoute.ClassScheduling, "Timetable", Icons.Default.Schedule, "nav_timetable"))
            add(NavDestinationItem(AppRoute.Classes, "Classes", Icons.Default.FitnessCenter, "nav_classes"))
            if (activeRole == UserRole.ADMIN) {
                add(NavDestinationItem(AppRoute.Settings, "Settings", Icons.Default.Settings, "nav_settings"))
            }
        }
    }

    val memberDestinations = remember {
        listOf(
            NavDestinationItem(AppRoute.MemberPortal, "Sanctuary", Icons.Default.Spa, "nav_member_portal"),
            NavDestinationItem(AppRoute.BreathingStudio, "Breathing", Icons.Default.Air, "nav_breathing_studio")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BookTrialCream)) {
        val isMember = activeRole == UserRole.MEMBER
        val useRail = maxWidth >= 600.dp
        val isCompactBottomBar = !useRail
        val activeRailDestinations = if (isMember) memberDestinations else staffDestinations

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
                if (isCompactBottomBar) {
                    Column {
                        HorizontalDivider(color = BookTrialBorder)
                        NavigationBar(containerColor = BookTrialCardSurface) {
                            if (isMember) {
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
                            } else {
                                val primaryTabs = staffDestinations.take(4)
                                primaryTabs.forEach { item ->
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
                                NavigationBarItem(
                                    selected = showMoreSheet,
                                    onClick = { showMoreSheet = true },
                                    icon = { Icon(Icons.Default.Menu, contentDescription = "More destinations") },
                                    label = { Text("More") },
                                    colors = navBarColors,
                                    modifier = Modifier.testTag("nav_more")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(
                        containerColor = BookTrialCardSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        activeRailDestinations.forEach { item ->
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
                        if (!isMember) {
                            NavigationRailItem(
                                selected = false,
                                onClick = onLogout,
                                icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out", tint = BookTrialError) },
                                label = { Text("Logout", color = BookTrialError) },
                                colors = railColors,
                                modifier = Modifier.testTag("rail_logout_button")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 960.dp)) {
                        StudioNavHost(
                            vmKey = vmKey,
                            navController = navController,
                            startDestination = startDestination,
                            role = activeRole,
                            signedInEmail = currentUserEmail,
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

    if (showMoreSheet) {
        val overflowDestinations = staffDestinations.drop(4)
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = BookTrialCardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Studio Sections", style = MaterialTheme.typography.titleLarge, color = BookTrialInk)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(overflowDestinations) { item ->
                        val selected = currentDest?.hasRoute(item.route::class) == true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) BookTrialClaySoft else BookTrialInputSurface)
                                .clickable {
                                    showMoreSheet = false
                                    navigateTopLevel(navController, item.route)
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("more_${item.testTag}")
                        ) {
                            Icon(item.icon, contentDescription = item.label, tint = if (selected) BookTrialClayDark else BookTrialInk)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) BookTrialClayDark else BookTrialInk
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BookTrialBorder)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StatusDangerBg)
                        .clickable {
                            showMoreSheet = false
                            onLogout()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("more_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out", tint = BookTrialError)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Log Out",
                        style = MaterialTheme.typography.titleMedium,
                        color = BookTrialError
                    )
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
private fun StudioNavHost(
    vmKey: String,
    navController: NavHostController,
    startDestination: AppRoute,
    role: UserRole,
    signedInEmail: String,
    verifiedMemberId: String?,
    factory: StudioViewModelFactory,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    val isAdmin = role == UserRole.ADMIN

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<AppRoute.Dashboard> {
            val vm: DashboardViewModel = viewModel(key = vmKey, factory = factory)
            DashboardScreen(viewModel = vm)
        }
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
        composable<AppRoute.Attendance> {
            val vm: AttendanceViewModel = viewModel(key = vmKey, factory = factory)
            AttendanceScreen(viewModel = vm, snackbarHostState = snackbarHostState, canDelete = isAdmin)
        }
        composable<AppRoute.Members> {
            val vm: MembershipViewModel = viewModel(key = vmKey, factory = factory)
            MembershipScreen(viewModel = vm, snackbarHostState = snackbarHostState, canModify = isAdmin)
        }
        composable<AppRoute.Leads> {
            val vm: LeadsViewModel = viewModel(key = vmKey, factory = factory)
            LeadsScreen(viewModel = vm, snackbarHostState = snackbarHostState)
        }
        composable<AppRoute.Packages> {
            val vm: PackagesViewModel = viewModel(key = vmKey, factory = factory)
            PackagesScreen(viewModel = vm, snackbarHostState = snackbarHostState, canModify = isAdmin)
        }
        composable<AppRoute.ClassScheduling> {
            val vm: ClassesViewModel = viewModel(key = vmKey, factory = factory)
            ClassSchedulingScreen(viewModel = vm, snackbarHostState = snackbarHostState, canModify = isAdmin)
        }
        composable<AppRoute.Classes> {
            val vm: ClassesViewModel = viewModel(key = vmKey, factory = factory)
            ClassesScreen(viewModel = vm, snackbarHostState = snackbarHostState, canModify = isAdmin)
        }
        composable<AppRoute.Settings> {
            val vm: SettingsViewModel = viewModel(key = vmKey, factory = factory)
            SettingsScreen(
                viewModel = vm,
                snackbarHostState = snackbarHostState,
                signedInEmail = signedInEmail,
                onLogout = onLogout
            )
        }
    }
}
