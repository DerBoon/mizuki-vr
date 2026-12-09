package com.r3ap3redit.anisurgex.screens.update

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.data.services.UpdateService
import com.r3ap3redit.anisurgex.platform.*
import com.r3ap3redit.anisurgex.data.services.hasNewerVersion
import com.r3ap3redit.anisurgex.data.services.selectedUpdateFile

data class UpdateState(
    val currentVersion: String = AppVersion,
    val newVersion: String = "",
    val changelog: List<String> = emptyList(),
    val isUpdateAvailable: Boolean? = null, // null = checking, true = yes, false = no
    val downloadUrl: String? = null,
    val artifact: UpdateArtifact? = null,
    val isCritical: Boolean = false,
    val isRequired: Boolean = false,
)

class UpdateViewModel(private val updateService: UpdateService) : ViewModel() {
    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val updater = createAppUpdater()

    override fun onCleared() {
        updater.dispose()
        super.onCleared()
    }

    init {
        checkUpdate()
    }

    private fun checkUpdate() = viewModelScope.launch {
        val response = updateService.checkUpdate()

        if (response == null || response.success == false) {
            _state.value = _state.value.copy(isUpdateAvailable = false)
            return@launch
        }

        val remoteVersion = response.latestVersion ?: response.version ?: ""
        val isAvailable = response.hasNewerVersion(AppVersion)
        val releaseNotes = response.changelog
            ?: response.message
            ?: response.releaseNotes
                ?.lines()
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
            ?: emptyList()

        _state.value = _state.value.copy(
            newVersion = remoteVersion,
            changelog = releaseNotes,
            isUpdateAvailable = isAvailable,
            downloadUrl = response.downloadUrl,
            artifact = response.downloadUrl?.let { url ->
                val file = response.selectedUpdateFile(UpdateFileKey)
                UpdateArtifact(url, file?.size, file?.sha256, remoteVersion)
            },
            isCritical = response.critical == true || response.required == true,
            isRequired = response.required == true,
        )
    }
}
