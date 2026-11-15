package com.samyukthayoga.studio.ui.screens.packages

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PackagesUiState(
    val packages: List<PackageEntity> = emptyList(),
    val currencyCode: String = "INR",
    val errorMessage: String? = null
)

class PackagesViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    val uiState: StateFlow<PackagesUiState> = combine(
        repository.observePackages(currentUserId),
        repository.observeSettings(currentUserId)
    ) { pkgs, settings ->
        PackagesUiState(packages = pkgs, currencyCode = settings.currency)
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("PackagesVM", "Error observing packages", rootError)
        emit(PackagesUiState(errorMessage = rootError.message ?: "Failed to load packages"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PackagesUiState())

    fun savePackage(pkg: PackageEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                repository.savePackage(pkg)
                onSaved()
            }
        }
    }

    fun deletePackage(id: String) {
        viewModelScope.launch {
            runCatching { repository.deletePackage(id) }
        }
    }

    companion object {
        val PACKAGE_TYPES = listOf("Monthly Package", "Quarterly Package", "Annual Package", "Class Pack", "Drop in session")
    }
}
