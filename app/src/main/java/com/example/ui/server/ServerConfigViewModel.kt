package com.example.ui.server

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.PRESET_SERVERS
import com.example.data.ServerConfigRepository
import com.example.data.ServerUrlValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServerChipItem(
    val label: String,
    val url: String,
    val isSaved: Boolean,
    val isPreset: Boolean,
)

data class ServerConfigUiState(
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val readyToNavigateUrl: String? = null,
    val showSuggestions: Boolean = false,
    val serverChips: List<ServerChipItem> = PRESET_SERVERS.map {
        ServerChipItem(label = it.label, url = it.url, isSaved = false, isPreset = true)
    },
)

object ServerSearchHelper {
    fun filterChips(chips: List<ServerChipItem>, rawQuery: String): List<ServerChipItem> {
        val tokens = rawQuery
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return chips

        return chips.filter { chip ->
            val strippedUrl = chip.url
                .removePrefix("http://")
                .removePrefix("https://")
            val haystack = "${chip.url} $strippedUrl ${chip.label}"
            tokens.all { token -> haystack.contains(token, ignoreCase = true) }
        }
    }

    fun isSameServerUrl(a: String, b: String): Boolean {
        val normA = ServerUrlValidator.normalize(a).getOrNull()?.trimEnd('/') ?: a.trim().trimEnd('/')
        val normB = ServerUrlValidator.normalize(b).getOrNull()?.trimEnd('/') ?: b.trim().trimEnd('/')
        return normA.equals(normB, ignoreCase = true)
    }
}

class ServerConfigViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ServerConfigRepository(application.applicationContext)

    // Synchronous Compose snapshot state prevents cursor jumps, dropped keys, and broken copy/paste
    var serverUrlField by mutableStateOf(
        TextFieldValue(
            text = DEFAULT_SERVER_URL,
            selection = TextRange(DEFAULT_SERVER_URL.length),
        ),
    )
        private set

    private var hasUserEdited = false

    private val _uiState = MutableStateFlow(ServerConfigUiState())
    val uiState: StateFlow<ServerConfigUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.savedServerUrl.first()
            if (!hasUserEdited && saved.isNotBlank()) {
                serverUrlField = TextFieldValue(
                    text = saved,
                    selection = TextRange(saved.length),
                )
            }
        }
        viewModelScope.launch {
            repository.savedIpHistory.collect { history ->
                val presetMap = PRESET_SERVERS.associateBy { it.url.trimEnd('/').lowercase() }
                val savedChips = history.map { url ->
                    val normalizedKey = url.trimEnd('/').lowercase()
                    val presetMatch = presetMap[normalizedKey]
                    ServerChipItem(
                        label = presetMatch?.label ?: "Saved IP",
                        url = url,
                        isSaved = true,
                        isPreset = presetMatch != null,
                    )
                }
                val savedKeys = savedChips.map { it.url.trimEnd('/').lowercase() }.toSet()
                val remainingPresets = PRESET_SERVERS
                    .filterNot { it.url.trimEnd('/').lowercase() in savedKeys }
                    .map {
                        ServerChipItem(
                            label = it.label,
                            url = it.url,
                            isSaved = false,
                            isPreset = true,
                        )
                    }

                _uiState.update { it.copy(serverChips = savedChips + remainingPresets) }
            }
        }
    }

    fun onUrlFieldChange(newValue: TextFieldValue) {
        val previousText = serverUrlField.text
        hasUserEdited = true
        val sanitized = ServerClipboardUtils.sanitizeFieldChange(newValue)
        serverUrlField = sanitized
        val textChanged = sanitized.text != previousText
        _uiState.update { state ->
            state.copy(
                errorMessage = if (textChanged) null else state.errorMessage,
                showSuggestions = if (textChanged) true else state.showSuggestions,
            )
        }
    }

    fun clearInput() {
        hasUserEdited = true
        serverUrlField = TextFieldValue("")
        _uiState.update { it.copy(errorMessage = null, showSuggestions = true) }
    }

    fun applyDefaultIp() {
        hasUserEdited = true
        serverUrlField = TextFieldValue(
            text = DEFAULT_SERVER_URL,
            selection = TextRange(DEFAULT_SERVER_URL.length),
        )
        _uiState.update { it.copy(errorMessage = null, showSuggestions = false) }
    }

    fun selectPresetServer(url: String) {
        hasUserEdited = true
        serverUrlField = TextFieldValue(
            text = url,
            selection = TextRange(url.length),
        )
        _uiState.update { it.copy(errorMessage = null, showSuggestions = false) }
    }

    fun toggleSuggestions(show: Boolean? = null) {
        _uiState.update { state ->
            state.copy(showSuggestions = show ?: !state.showSuggestions)
        }
    }

    fun removeSavedServer(url: String) {
        viewModelScope.launch {
            repository.removeSavedIp(url)
        }
    }

    fun saveCurrentIp(onResult: (Result<String>) -> Unit) {
        val currentInput = serverUrlField.text
        val normalized = ServerUrlValidator.normalize(currentInput).getOrElse { error ->
            _uiState.update {
                it.copy(errorMessage = error.message ?: "সঠিক সার্ভার IP বা URL দিন।")
            }
            onResult(Result.failure(error))
            return
        }

        hasUserEdited = true
        viewModelScope.launch {
            repository.saveServerUrl(normalized)
            serverUrlField = TextFieldValue(
                text = normalized,
                selection = TextRange(normalized.length),
            )
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    showSuggestions = false,
                )
            }
            onResult(Result.success(normalized))
        }
    }

    fun pasteUrl(pastedText: String) {
        val cleaned = ServerClipboardUtils.sanitizeSingleLine(pastedText)
        if (cleaned.isEmpty()) return
        hasUserEdited = true
        serverUrlField = TextFieldValue(
            text = cleaned,
            selection = TextRange(cleaned.length),
        )
        _uiState.update { it.copy(errorMessage = null, showSuggestions = true) }
    }

    fun pasteAtSelection(pastedText: String) {
        val updated = ServerClipboardUtils.insertAtSelection(serverUrlField, pastedText)
        if (updated == serverUrlField) return
        hasUserEdited = true
        serverUrlField = updated
        _uiState.update { it.copy(errorMessage = null, showSuggestions = true) }
    }

    fun connectToServer() {
        val currentInput = serverUrlField.text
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
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    errorMessage = null,
                    showSuggestions = false,
                )
            }
            repository.saveServerUrl(normalized)
            serverUrlField = TextFieldValue(
                text = normalized,
                selection = TextRange(normalized.length),
            )
            _uiState.update {
                it.copy(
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
