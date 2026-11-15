package com.samyukthayoga.studio.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.samyukthayoga.studio.data.repository.StudioRepository

class StudioViewModelFactory(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val ctorWithUser = runCatching {
            modelClass.getConstructor(StudioRepository::class.java, String::class.java)
        }.getOrNull()
        if (ctorWithUser != null) {
            return ctorWithUser.newInstance(repository, currentUserId)
        }
        return modelClass.getConstructor(StudioRepository::class.java).newInstance(repository)
    }
}
