package com.example.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.ServerConfigRepository
import com.example.data.ServerConnector
import com.example.data.ServerProbeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginSessionInfo(
    val serverUrl: String,
    val company: String,
    val location: String,
    val username: String,
    val isLiveServer: Boolean,
)

data class LoginUiState(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val isLiveConnection: Boolean = true,
    val companies: List<String> = listOf(
        "Oner Systems Limited",
        "Oner Manufacturing Ltd.",
        "Oner Trading Corp.",
    ),
    val locations: List<String> = listOf(
        "Head Office",
        "Dhaka North Depot",
        "Chattogram Branch",
        "Gazipur Factory",
    ),
    val selectedCompany: String = "Oner Systems Limited",
    val selectedLocation: String = "Head Office",
    val username: String = "OnerUser",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val authenticatedSession: LoginSessionInfo? = null,
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ServerConfigRepository(application.applicationContext)
    private val connector = ServerConnector()

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedPrefs = repository.savedLoginPrefs.first()
            _uiState.update { state ->
                state.copy(
                    selectedCompany = savedPrefs.company.takeIf { it in state.companies } ?: state.companies.first(),
                    selectedLocation = savedPrefs.location.takeIf { it in state.locations } ?: state.locations.first(),
                    username = savedPrefs.username,
                )
            }
        }
    }

    fun initializeServerContext(serverUrl: String, isLiveConnection: Boolean) {
        _uiState.update {
            it.copy(
                serverUrl = serverUrl,
                isLiveConnection = isLiveConnection,
            )
        }
    }

    fun selectCompany(company: String) {
        _uiState.update { it.copy(selectedCompany = company, errorMessage = null) }
    }

    fun selectLocation(location: String) {
        _uiState.update { it.copy(selectedLocation = location, errorMessage = null) }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun resetForm() {
        _uiState.update {
            it.copy(
                username = "",
                password = "",
                errorMessage = null,
                isSubmitting = false,
            )
        }
    }

    fun submitLogin() {
        val snapshot = _uiState.value
        if (snapshot.isSubmitting) return

        val trimmedUser = snapshot.username.trim()
        if (trimmedUser.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "অনুগ্রহ করে Username দিন।") }
            return
        }
        if (snapshot.password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "অনুগ্রহ করে Password দিন।") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            val liveReachable = if (snapshot.isLiveConnection) {
                when (connector.connect(snapshot.serverUrl)) {
                    is ServerProbeResult.Connected -> true
                    is ServerProbeResult.Failed -> false
                }
            } else {
                false
            }

            if (snapshot.isLiveConnection && !liveReachable) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = "সার্ভার (${snapshot.serverUrl}) এখন রেসপন্স করছে না। IP পরিবর্তন করুন অথবা সংযোগ পরীক্ষা করুন।",
                    )
                }
                return@launch
            }

            repository.saveLoginSession(
                company = snapshot.selectedCompany,
                location = snapshot.selectedLocation,
                username = trimmedUser,
            )

            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    errorMessage = null,
                    authenticatedSession = LoginSessionInfo(
                        serverUrl = snapshot.serverUrl,
                        company = snapshot.selectedCompany,
                        location = snapshot.selectedLocation,
                        username = trimmedUser,
                        isLiveServer = liveReachable,
                    ),
                )
            }
        }
    }

    fun consumeAuthenticatedSession() {
        _uiState.update { it.copy(authenticatedSession = null) }
    }
}
