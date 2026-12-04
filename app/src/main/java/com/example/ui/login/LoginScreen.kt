package com.example.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCrimson

private val LoginHeaderTop = Color(0xFFE9F1FA)
private val LoginHeaderBottom = Color(0xFFF3F7FC)
private val LoginCardBg = Color(0xFFF8FAFC)
private val LoginBorder = Color(0xFFCBD5E1)
private val LoginInputFill = Color(0xFFE8F0FE)
private val LoginAmberCancel = Color(0xFFE5A93B)
private val LoginNavyAccent = Color(0xFF0C417A)
private val StatusLiveDot = Color(0xFF10B981)
private val StatusOfflineDot = Color(0xFFF59E0B)

@Composable
fun LoginScreen(
    serverUrl: String,
    isLiveConnection: Boolean,
    onChangeServerIp: () -> Unit,
    onLoginSuccess: (LoginSessionInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(serverUrl, isLiveConnection) {
        viewModel.initializeServerContext(serverUrl, isLiveConnection)
    }

    LaunchedEffect(uiState.authenticatedSession) {
        val session = uiState.authenticatedSession ?: return@LaunchedEffect
        viewModel.consumeAuthenticatedSession()
        onLoginSuccess(session)
    }

    val handleSubmit = {
        keyboardController?.hide()
        viewModel.submitLogin()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LoginHeaderTop, LoginHeaderBottom),
                ),
            )
            .statusBarsPadding()
            .imePadding()
            .testTag("login_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header with Server IP status pill and Oner ERP Suite Logo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                onClick = onChangeServerIp,
                color = Color.White,
                shape = RoundedCornerShape(50),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("login_change_ip_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (uiState.isLiveConnection) StatusLiveDot else StatusOfflineDot),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.serverUrl,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMono,
                            color = Color(0xFF1E293B),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoginBorder,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(id = R.string.server_change_ip),
                        tint = LoginNavyAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(id = R.string.server_change_ip_bn),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = LoginNavyAccent,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Image(
                painter = painterResource(id = R.drawable.oner_erp_logo),
                contentDescription = stringResource(id = R.string.loading_logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .height(66.dp)
                    .testTag("login_header_logo"),
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        // White Rounded Container matching the Server & Login page family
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
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Framed Login Form Card matching the screenshot
                Surface(
                    color = LoginCardBg,
                    border = BorderStroke(1.dp, LoginBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .testTag("login_form_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // "—— Login ——" Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = LoginBorder,
                            )
                            Text(
                                text = stringResource(id = R.string.login_title),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1E293B),
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = LoginBorder,
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Company * Dropdown Row
                        LoginFormRow(label = stringResource(id = R.string.login_company_label)) {
                            ErpDropdownBox(
                                selectedValue = uiState.selectedCompany,
                                options = uiState.companies,
                                onSelect = viewModel::selectCompany,
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.testTag("login_company_dropdown"),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Location * Dropdown Row
                        LoginFormRow(label = stringResource(id = R.string.login_location_label)) {
                            ErpDropdownBox(
                                selectedValue = uiState.selectedLocation,
                                options = uiState.locations,
                                onSelect = viewModel::selectLocation,
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.testTag("login_location_dropdown"),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Username * Input Row
                        LoginFormRow(label = stringResource(id = R.string.login_username_label)) {
                            ErpCompactTextField(
                                value = uiState.username,
                                onValueChange = viewModel::onUsernameChange,
                                placeholder = "OnerUser",
                                enabled = !uiState.isSubmitting,
                                isPassword = false,
                                passwordVisible = true,
                                onTogglePassword = null,
                                imeAction = ImeAction.Next,
                                onDone = {},
                                modifier = Modifier.testTag("login_username_input"),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Password * Input Row
                        LoginFormRow(label = stringResource(id = R.string.login_password_label)) {
                            ErpCompactTextField(
                                value = uiState.password,
                                onValueChange = viewModel::onPasswordChange,
                                placeholder = "••••",
                                enabled = !uiState.isSubmitting,
                                isPassword = true,
                                passwordVisible = uiState.isPasswordVisible,
                                onTogglePassword = viewModel::togglePasswordVisibility,
                                imeAction = ImeAction.Done,
                                onDone = handleSubmit,
                                modifier = Modifier.testTag("login_password_input"),
                            )
                        }

                        AnimatedVisibility(visible = uiState.errorMessage != null) {
                            Text(
                                text = uiState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = OnerCrimson,
                                    fontWeight = FontWeight.Medium,
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .testTag("login_error_text"),
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Login + Cancel Buttons aligned cleanly under the field column
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(modifier = Modifier.weight(0.32f))
                            Row(
                                modifier = Modifier.weight(0.68f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = handleSubmit,
                                    enabled = !uiState.isSubmitting,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, LoginBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF1E293B),
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("login_submit_button"),
                                ) {
                                    if (uiState.isSubmitting) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = LoginNavyAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(id = R.string.login_button),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        keyboardController?.hide()
                                        viewModel.resetForm()
                                    },
                                    enabled = !uiState.isSubmitting,
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LoginAmberCancel,
                                        contentColor = Color.White,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("login_cancel_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(id = R.string.login_cancel_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        HorizontalDivider(color = LoginBorder)

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(id = R.string.brand_suite_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF1E293B),
                            ),
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(id = R.string.copyright_spaced),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF475569),
                                fontSize = 11.5.sp,
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("login_copyright_text"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginFormRow(
    label: String,
    fieldContent: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                fontSize = 13.sp,
            ),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(0.32f)
                .padding(end = 10.dp),
        )
        Box(modifier = Modifier.weight(0.68f)) {
            fieldContent()
        }
    }
}

@Composable
private fun ErpDropdownBox(
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, LoginBorder),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(enabled = enabled) { expanded = true },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedValue,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFF1E293B),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color(0xFF334155),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ErpCompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    isPassword: Boolean,
    passwordVisible: Boolean,
    onTogglePassword: (() -> Unit)?,
    imeAction: ImeAction,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = LoginInputFill,
        border = BorderStroke(1.dp, LoginBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (isPassword) 2.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFF94A3B8),
                        ),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFF0F172A),
                        fontSize = 14.sp,
                    ),
                    cursorBrush = SolidColor(LoginNavyAccent),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onDone() },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (isPassword && onTogglePassword != null) {
                IconButton(
                    onClick = onTogglePassword,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(
                            id = if (passwordVisible) R.string.login_hide_password else R.string.login_show_password,
                        ),
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
