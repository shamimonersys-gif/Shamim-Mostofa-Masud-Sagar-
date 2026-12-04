package com.example.ui.server

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.ServerUrlValidator
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCrimson
import com.example.ui.theme.OnerCyanBright
import kotlinx.coroutines.launch

private val HeaderTopBlue = Color(0xFFE9F1FA)
private val HeaderBottomBlue = Color(0xFFF3F7FC)
private val ServerPrimaryBlue = Color(0xFF0C417A)
private val ServerIconBg = Color(0xFFEEF3F9)
private val SyncCardBg = Color(0xFFF8FAFC)
private val SyncCardBorder = Color(0xFFE2E8F0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerConfigScreen(
    onReplayLoading: () -> Unit,
    onConnectedToServer: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServerConfigViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val urlField = viewModel.serverUrlField
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val robustClipboardManager = remember(context) {
        RobustComposeClipboardManager(context.applicationContext)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val ipFieldFocusRequester = remember { FocusRequester() }

    val filteredSuggestions by remember(uiState.serverChips, urlField.text) {
        derivedStateOf {
            ServerSearchHelper.filterChips(uiState.serverChips, urlField.text)
        }
    }

    val isCurrentUrlSaved by remember(uiState.serverChips, urlField.text) {
        derivedStateOf {
            uiState.serverChips.any { chip ->
                chip.isSaved && ServerSearchHelper.isSameServerUrl(chip.url, urlField.text)
            }
        }
    }

    val unsavedValidPreview by remember(urlField.text, isCurrentUrlSaved) {
        derivedStateOf {
            if (isCurrentUrlSaved || urlField.text.isBlank()) {
                null
            } else {
                ServerUrlValidator.normalize(urlField.text).getOrNull()
            }
        }
    }

    val showClipboardNotice: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val handleSaveCurrentIp = {
        keyboardController?.hide()
        viewModel.saveCurrentIp { result ->
            result.onSuccess { savedUrl ->
                showClipboardNotice("IP সেভ করা হয়েছে: ${savedUrl.removePrefix("http://").trimEnd('/')}")
            }.onFailure { err ->
                showClipboardNotice(err.message ?: "সঠিক IP দিন")
            }
        }
    }

    val handlePasteFromButton = {
        val pasted = ServerClipboardUtils.readClipboardText(context)
            ?: robustClipboardManager.getText()?.text
        if (!pasted.isNullOrBlank()) {
            viewModel.pasteUrl(pasted)
            runCatching { ipFieldFocusRequester.requestFocus() }
            showClipboardNotice("IP পেস্ট করা হয়েছে")
        } else {
            showClipboardNotice("ক্লিপবোর্ডে কোনো টেক্সট পাওয়া যায়নি")
        }
    }

    val handleCopyToClipboard = {
        if (urlField.text.isNotEmpty()) {
            val copied = ServerClipboardUtils.writeClipboardText(context, urlField.text)
            if (copied) {
                showClipboardNotice("IP ঠিকানা কপি করা হয়েছে")
            }
        }
    }

    LaunchedEffect(uiState.readyToNavigateUrl) {
        val targetUrl = uiState.readyToNavigateUrl ?: return@LaunchedEffect
        viewModel.consumeConnectedNavigation()
        onConnectedToServer(targetUrl)
    }

    val triggerConnect = {
        keyboardController?.hide()
        viewModel.connectToServer()
    }

    CompositionLocalProvider(LocalClipboardManager provides robustClipboardManager) {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(HeaderTopBlue, HeaderBottomBlue),
                        ),
                    )
                    .statusBarsPadding()
                    .imePadding()
                    .testTag("server_config_screen"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
        // Top Header with Replay Loading pill and Oner ERP Suite Logo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = onReplayLoading,
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("replay_loading_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = stringResource(id = R.string.server_replay_loading),
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.server_replay_loading),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF1E293B),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Image(
                painter = painterResource(id = R.drawable.oner_erp_logo),
                contentDescription = stringResource(id = R.string.loading_logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .height(68.dp)
                    .testTag("server_header_logo"),
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Main White Rounded Card Sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            shadowElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Server icon badge
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ServerIconBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dns,
                            contentDescription = stringResource(id = R.string.server_icon_cd),
                            tint = ServerPrimaryBlue,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(id = R.string.server_config_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                        ),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(id = R.string.server_config_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFF475569),
                        ),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Server URL / IP Address Label + Save/Paste/Copy Quick Actions
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.server_url_label),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color(0xFF334155),
                            ),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = handleSaveCurrentIp,
                                color = if (isCurrentUrlSaved) Color(0xFFECFDF5) else Color(0xFFE0F2FE),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("save_ip_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentUrlSaved) {
                                            Icons.Rounded.BookmarkAdded
                                        } else {
                                            Icons.Rounded.BookmarkAdd
                                        },
                                        contentDescription = "Save IP",
                                        tint = if (isCurrentUrlSaved) Color(0xFF047857) else ServerPrimaryBlue,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isCurrentUrlSaved) "Saved" else "সেভ",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isCurrentUrlSaved) Color(0xFF047857) else ServerPrimaryBlue,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }

                            Surface(
                                onClick = handlePasteFromButton,
                                color = ServerIconBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("paste_ip_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = "Paste IP",
                                        tint = ServerPrimaryBlue,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Paste",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = ServerPrimaryBlue,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }

                            Surface(
                                onClick = handleCopyToClipboard,
                                color = ServerIconBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("copy_ip_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy IP",
                                        tint = ServerPrimaryBlue,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Copy",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = ServerPrimaryBlue,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = urlField,
                        onValueChange = viewModel::onUrlFieldChange,
                        singleLine = true,
                        enabled = !uiState.isConnecting,
                        isError = uiState.errorMessage != null,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMono,
                            color = Color(0xFF0F172A),
                            fontSize = 15.sp,
                        ),
                        placeholder = {
                            Text(
                                text = "IP বা পোর্ট লিখে সার্চ করুন…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFF94A3B8),
                                ),
                            )
                        },
                        leadingIcon = {
                            IconButton(
                                onClick = { viewModel.toggleSuggestions() },
                                enabled = !uiState.isConnecting,
                                modifier = Modifier.testTag("toggle_ip_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search saved IPs",
                                    tint = if (uiState.showSuggestions) ServerPrimaryBlue else Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        trailingIcon = {
                            if (!uiState.isConnecting) {
                                if (urlField.text.isNotEmpty()) {
                                    IconButton(
                                        onClick = viewModel::clearInput,
                                        modifier = Modifier.testTag("clear_ip_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(id = R.string.server_clear_cd),
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = handlePasteFromButton,
                                        modifier = Modifier.testTag("inline_paste_ip_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentPaste,
                                            contentDescription = "Paste IP",
                                            tint = ServerPrimaryBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { triggerConnect() },
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ServerPrimaryBlue,
                            unfocusedBorderColor = Color(0xFF94A3B8),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            cursorColor = ServerPrimaryBlue,
                            errorBorderColor = OnerCrimson,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(ipFieldFocusRequester)
                            .onPreviewKeyEvent { keyEvent ->
                                val isPasteShortcut = keyEvent.type == KeyEventType.KeyDown &&
                                    (keyEvent.key == Key.Paste ||
                                        ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) &&
                                            keyEvent.key == Key.V))
                                if (isPasteShortcut) {
                                    val pasted = ServerClipboardUtils.readClipboardText(context)
                                        ?: robustClipboardManager.getText()?.text
                                    if (!pasted.isNullOrBlank()) {
                                        viewModel.pasteAtSelection(pasted)
                                        true
                                    } else {
                                        false
                                    }
                                } else {
                                    false
                                }
                            }
                            .testTag("server_ip_input"),
                    )

                    // Live Search & Save Autocomplete Suggestions Dropdown
                    AnimatedVisibility(
                        visible = uiState.showSuggestions &&
                            (filteredSuggestions.isNotEmpty() || unsavedValidPreview != null),
                    ) {
                        ServerSearchSuggestionsCard(
                            query = urlField.text,
                            suggestions = filteredSuggestions,
                            unsavedValidPreview = unsavedValidPreview,
                            onSaveTypedIp = handleSaveCurrentIp,
                            onSelectSuggestion = { selectedUrl ->
                                keyboardController?.hide()
                                viewModel.selectPresetServer(selectedUrl)
                            },
                            onRemoveSaved = viewModel::removeSavedServer,
                            onClose = { viewModel.toggleSuggestions(false) },
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Example + Default IP helper row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.server_example_hint),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF64748B),
                                fontSize = 11.5.sp,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(id = R.string.server_set_default),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = ServerPrimaryBlue,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !uiState.isConnecting) {
                                    viewModel.applyDefaultIp()
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("default_ip_button"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick-select Saved & Preset Server IP Chips
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_servers_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(uiState.serverChips, key = { it.url }) { chip ->
                            val isSelected = urlField.text.trim().trimEnd('/') ==
                                chip.url.trimEnd('/')
                            Surface(
                                onClick = { viewModel.selectPresetServer(chip.url) },
                                enabled = !uiState.isConnecting,
                                color = if (isSelected) ServerPrimaryBlue else ServerIconBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ServerPrimaryBlue else SyncCardBorder,
                                ),
                                modifier = Modifier.testTag("preset_server_${chip.url}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 12.dp,
                                        end = if (chip.isSaved && !chip.isPreset) 6.dp else 12.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (chip.isSaved) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) OnerCyanBright else Color(0xFF10B981),
                                                        ),
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = chip.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else Color(0xFF0F172A),
                                                ),
                                            )
                                        }
                                        Text(
                                            text = chip.url.removePrefix("http://").trimEnd('/'),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMono,
                                                fontSize = 10.sp,
                                                color = if (isSelected) {
                                                    Color.White.copy(alpha = 0.85f)
                                                } else {
                                                    Color(0xFF64748B)
                                                },
                                            ),
                                        )
                                    }

                                    if (chip.isSaved && !chip.isPreset) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove saved IP",
                                            tint = if (isSelected) {
                                                Color.White.copy(alpha = 0.85f)
                                            } else {
                                                Color(0xFF64748B)
                                            },
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { viewModel.removeSavedServer(chip.url) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Inline connection error card when invalid
                    AnimatedVisibility(visible = uiState.errorMessage != null) {
                        Surface(
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .testTag("server_error_banner"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = OnerCrimson,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = uiState.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFF991B1B),
                                        ),
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val fallbackUrl = ServerUrlValidator
                                            .normalize(urlField.text)
                                            .getOrDefault(DEFAULT_SERVER_URL)
                                        onConnectedToServer(fallbackUrl)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("open_webview_anyway_button"),
                                ) {
                                    Text(
                                        text = "তবুও এই IP ওপেন করুন",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = ServerPrimaryBlue,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // CONNECT & CONTINUE Button
                    Button(
                        onClick = triggerConnect,
                        enabled = !uiState.isConnecting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ServerPrimaryBlue,
                            contentColor = Color.White,
                            disabledContainerColor = ServerPrimaryBlue.copy(alpha = 0.72f),
                            disabledContentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("connect_continue_button"),
                    ) {
                        if (uiState.isConnecting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(id = R.string.server_connecting),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                            )
                        } else {
                            Text(
                                text = stringResource(id = R.string.server_connect_continue),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Web Sync Info Card
                    Surface(
                        color = SyncCardBg,
                        border = BorderStroke(1.dp, SyncCardBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_sync_info_card"),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(OnerCyanBright),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.server_web_sync_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(id = R.string.server_web_sync_body),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF475569),
                                    lineHeight = 19.sp,
                                ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(id = R.string.copyright_short),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF94A3B8),
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("server_copyright_text"),
                )
            }
        }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun ServerSearchSuggestionsCard(
    query: String,
    suggestions: List<ServerChipItem>,
    unsavedValidPreview: String?,
    onSaveTypedIp: () -> Unit,
    onSelectSuggestion: (String) -> Unit,
    onRemoveSaved: (String) -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ServerPrimaryBlue.copy(alpha = 0.25f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("server_suggestions_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ServerIconBg.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (query.isBlank()) {
                        "সংরক্ষিত ও সার্ভার IP (${suggestions.size})"
                    } else {
                        "সার্চ ফলাফল (${suggestions.size})"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ServerPrimaryBlue,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close suggestions",
                    tint = Color(0xFF64748B),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onClose),
                )
            }

            if (unsavedValidPreview != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSaveTypedIp)
                        .background(Color(0xFFF0F9FF))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("suggestion_save_typed_ip"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = ServerPrimaryBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "এই IP-টি ভবিষ্যতের জন্য সেভ করুন",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ServerPrimaryBlue,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = unsavedValidPreview,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMono,
                                color = Color(0xFF0F172A),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (suggestions.isNotEmpty()) {
                    HorizontalDivider(color = SyncCardBorder)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                suggestions.forEachIndexed { index, chip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSuggestion(chip.url) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("suggestion_item_${chip.url}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (chip.isSaved) Color(0xFF10B981) else OnerCyanBright,
                                ),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = highlightServerMatch(chip.url, query),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    color = Color(0xFF0F172A),
                                    fontSize = 13.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = chip.label + if (chip.isSaved) " • সংরক্ষিত" else "",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (chip.isSaved && !chip.isPreset) {
                            IconButton(
                                onClick = { onRemoveSaved(chip.url) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove saved IP",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    if (index < suggestions.lastIndex) {
                        HorizontalDivider(color = SyncCardBorder.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

private fun highlightServerMatch(fullText: String, rawQuery: String): AnnotatedString {
    val tokens = rawQuery
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return AnnotatedString(fullText)

    return buildAnnotatedString {
        append(fullText)
        tokens.forEach { token ->
            var startIndex = 0
            while (startIndex < fullText.length) {
                val matchIndex = fullText.indexOf(token, startIndex = startIndex, ignoreCase = true)
                if (matchIndex < 0) break
                addStyle(
                    style = SpanStyle(
                        color = ServerPrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        background = ServerIconBg,
                    ),
                    start = matchIndex,
                    end = matchIndex + token.length,
                )
                startIndex = matchIndex + token.length
            }
        }
    }
}
