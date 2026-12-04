package com.example.ui.server

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.ServerConfigRepository
import com.example.data.ServerUrlValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServerConfigUiState(
    val serverUrlInput: String = DEFAULT_SERVER_URL,
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val readyToNavigateUrl: String? = null,
)

class ServerConfigViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ServerConfigRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(ServerConfigUiState())
    val uiState: StateFlow<ServerConfigUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.savedServerUrl.first()
            _uiState.update { it.copy(serverUrlInput = saved) }
        }
    }

    fun onUrlInputChange(newValue: String) {
        _uiState.update {
            it.copy(
                serverUrlInput = newValue,
                errorMessage = null,
            )
        }
    }

    fun clearInput() {
        _uiState.update {
            it.copy(
                serverUrlInput = "",
                errorMessage = null,
            )
        }
    }

    fun applyDefaultIp() {
        _uiState.update {
            it.copy(
                serverUrlInput = DEFAULT_SERVER_URL,
                errorMessage = null,
            )
        }
    }

    fun connectToServer() {
        val currentInput = _uiState.value.serverUrlInput
        if (_uiState.value.isConnecting) return

        val normalized = ServerUrlValidator.normalize(currentInput).getOrElse { error ->
            _uiState.update {
                it.copy(
                    isConnecting = false,
                    errorMessage = error.message ?: "সঠিক সার্ভার IP বা URL দিন।",
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true, errorMessage = null) }
            repository.saveServerUrl(normalized)
            _uiState.update {
                it.copy(
                    serverUrlInput = normalized,
                    isConnecting = false,
                    errorMessage = null,
                    readyToNavigateUrl = normalized,
                )
            }
        }
    }

    fun consumeConnectedNavigation() {
        _uiState.update { it.copy(readyToNavigateUrl = null) }
    }
}
