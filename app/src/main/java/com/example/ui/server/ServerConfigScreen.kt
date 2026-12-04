package com.example.ui.server

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCrimson
import com.example.ui.theme.OnerCyanBright

private val HeaderTopBlue = Color(0xFFE9F1FA)
private val HeaderBottomBlue = Color(0xFFF3F7FC)
private val ServerPrimaryBlue = Color(0xFF0C417A)
private val ServerIconBg = Color(0xFFEEF3F9)
private val SyncCardBg = Color(0xFFF8FAFC)
private val SyncCardBorder = Color(0xFFE2E8F0)

@Composable
fun ServerConfigScreen(
    onReplayLoading: () -> Unit,
    onConnectedToServer: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServerConfigViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(uiState.readyToNavigateUrl) {
        val targetUrl = uiState.readyToNavigateUrl ?: return@LaunchedEffect
        viewModel.consumeConnectedNavigation()
        onConnectedToServer(targetUrl)
    }

    val triggerConnect = {
        keyboardController?.hide()
        viewModel.connectToServer()
    }

    Column(
        modifier = modifier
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

                    Spacer(modifier = Modifier.height(24.dp))

                    // Server URL / IP Address Label + Field
                    Text(
                        text = stringResource(id = R.string.server_url_label),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color(0xFF334155),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )

                    OutlinedTextField(
                        value = uiState.serverUrlInput,
                        onValueChange = viewModel::onUrlInputChange,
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
                                text = "http://103.132.155.21:8081/",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = Color(0xFF94A3B8),
                                ),
                            )
                        },
                        trailingIcon = {
                            if (uiState.serverUrlInput.isNotEmpty() && !uiState.isConnecting) {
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
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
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
                            .testTag("server_ip_input"),
                    )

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

                    // Inline connection error card when unreachable or invalid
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
                                        val fallbackUrl = com.example.data.ServerUrlValidator
                                            .normalize(uiState.serverUrlInput)
                                            .getOrDefault(com.example.data.DEFAULT_SERVER_URL)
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
}
