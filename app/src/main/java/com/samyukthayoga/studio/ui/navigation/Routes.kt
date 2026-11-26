package com.samyukthayoga.studio.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Login : AppRoute
    @Serializable data object Dashboard : AppRoute
    @Serializable data object MemberPortal : AppRoute
    @Serializable data object BreathingStudio : AppRoute
    @Serializable data object Attendance : AppRoute
    @Serializable data object Members : AppRoute
    @Serializable data object Leads : AppRoute
    @Serializable data object Packages : AppRoute
    @Serializable data object ClassScheduling : AppRoute
    @Serializable data object Classes : AppRoute
    @Serializable data object Settings : AppRoute
}
