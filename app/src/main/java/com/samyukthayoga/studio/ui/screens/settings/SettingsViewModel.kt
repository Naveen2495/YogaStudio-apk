package com.samyukthayoga.studio.ui.screens.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: StudioSettingsEntity = StudioSettingsEntity(),
    val memberCount: Int = 0,
    val leadCount: Int = 0,
    val packageCount: Int = 0,
    val errorMessage: String? = null
)

class SettingsViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeSettings(currentUserId),
        repository.observeMembers(currentUserId),
        repository.observeLeads(currentUserId).catch { err ->
            if (err.unwrapFirestoreException() == null && err is CancellationException) throw err
            Log.w("SettingsVM", "Leads stream error", err)
            emit(emptyList())
        },
        repository.observePackages(currentUserId)
    ) { settings, members, leads, pkgs ->
        SettingsUiState(
            settings = settings,
            memberCount = members.size,
            leadCount = leads.size,
            packageCount = pkgs.size
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("SettingsVM", "Error observing settings", rootError)
        emit(SettingsUiState(errorMessage = rootError.message ?: "Failed to load settings"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun saveSettings(updated: StudioSettingsEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                repository.saveSettings(updated)
                onSaved()
            }
        }
    }

    fun switchRole(role: UserRole, onSwitched: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                repository.switchWorkspaceRole(role)
                onSwitched()
            }
        }
    }

    companion object {
        val CURRENCIES = listOf("INR", "USD", "EUR", "GBP")
    }
}
