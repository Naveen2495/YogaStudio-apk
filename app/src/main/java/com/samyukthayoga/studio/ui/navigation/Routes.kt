package com.samyukthayoga.studio.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Login : AppRoute
    @Serializable data object MemberPortal : AppRoute
    @Serializable data object BreathingStudio : AppRoute
}
