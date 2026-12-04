package com.example.ui.server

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.R
import com.example.data.OnerServerApiClient
import com.example.data.ServerAuthSuccess
import com.example.data.ServerCompany
import com.example.data.ServerLocation
import com.example.ui.theme.OnerCrimson
import kotlinx.coroutines.launch

private val NativeCardBg = Color(0xFFF8FAFC)
private val NativeBorder = Color(0xFFCBD5E1)
private val NativeInputFill = Color(0xFFE8F0FE)
private val NativeAmber = Color(0xFFE5A93B)
private val NativeNavy = Color(0xFF0C417A)

@Composable
fun NativeServerLoginPanel(
    serverUrl: String,
    statusBanner: String?,
    onAuthenticated: (ServerAuthSuccess) -> Unit,
    onRetryWebView: () -> Unit,
    modifier: Modifier = Modifier,
    externalReloadNonce: Int = 0,
) {
    val apiClient = remember { OnerServerApiClient() }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var serviceBasePath by remember(serverUrl) { mutableStateOf<String?>(null) }
    var isLoadingMetadata by remember(serverUrl) { mutableStateOf(true) }
    var metadataError by remember(serverUrl) { mutableStateOf<String?>(null) }

    var companies by remember { mutableStateOf<List<ServerCompany>>(emptyList()) }
    var selectedCompany by remember { mutableStateOf<ServerCompany?>(null) }

    var locations by remember { mutableStateOf<List<ServerLocation>>(emptyList()) }
    var selectedLocation by remember { mutableStateOf<ServerLocation?>(null) }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableStateOf(0) }

    LaunchedEffect(serverUrl, reloadNonce, externalReloadNonce) {
        isLoadingMetadata = true
        metadataError = null
        val discovered = apiClient.discoverServiceBasePath(serverUrl)
        val baseApi = discovered.getOrElse { err ->
            isLoadingMetadata = false
            metadataError = err.localizedMessage ?: "সার্ভারের সাথে সংযুক্ত হওয়া যায়নি।"
            return@LaunchedEffect
        }
        serviceBasePath = baseApi

        val companyRes = apiClient.fetchCompanies(baseApi)
        val companyList = companyRes.getOrElse { err ->
            isLoadingMetadata = false
            metadataError = err.localizedMessage ?: "কোম্পানি তালিকা লোড হয়নি।"
            return@LaunchedEffect
        }
        companies = companyList
        val initialCompany = companyList.firstOrNull()
        selectedCompany = initialCompany

        if (initialCompany != null) {
            val locList = apiClient.fetchLocations(baseApi, initialCompany.companyId)
                .getOrDefault(emptyList())
            locations = locList
            selectedLocation = locList.firstOrNull { it.isSelected } ?: locList.firstOrNull()
        }
        isLoadingMetadata = false
    }

    val performLogin: () -> Unit = {
        keyboardController?.hide()
        val apiBase = serviceBasePath
        when {
            apiBase == null -> {
                loginError = "সার্ভার কানেকশন পাওয়া যায়নি। Reload করুন।"
            }
            username.isBlank() -> {
                loginError = "অনুগ্রহ করে Username লিখুন।"
            }
            password.isEmpty() -> {
                loginError = "অনুগ্রহ করে Password লিখুন।"
            }
            else -> {
                isSubmitting = true
                loginError = null
                coroutineScope.launch {
                    val result = apiClient.login(
                        webBaseUrl = serverUrl,
                        serviceBasePath = apiBase,
                        company = selectedCompany,
                        location = selectedLocation,
                        username = username,
                        password = password,
                    )
                    isSubmitting = false
                    result.onSuccess { auth ->
                        onAuthenticated(auth)
                    }.onFailure { err ->
                        loginError = err.message ?: "লগইন সফল হয়নি।"
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag("native_server_login_panel"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.oner_erp_logo),
            contentDescription = stringResource(id = R.string.loading_logo_cd),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .widthIn(max = 240.dp)
                .height(60.dp),
        )

        if (!statusBanner.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodySmall.copy(color = NativeNavy),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRetryWebView) {
                        Text("WebView", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = NativeCardBg,
            border = BorderStroke(1.dp, NativeBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = NativeBorder)
                    Text(
                        text = stringResource(id = R.string.login_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1E293B),
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = NativeBorder)
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isLoadingMetadata) {
                    CircularProgressIndicator(
                        color = NativeNavy,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "সার্ভার থেকে কোম্পানি ও লোকেশন লোড হচ্ছে…",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                } else if (metadataError != null) {
                    Text(
                        text = metadataError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(color = OnerCrimson),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { reloadNonce++ },
                        colors = ButtonDefaults.buttonColors(containerColor = NativeNavy),
                    ) {
                        Text("আবার চেষ্টা করুন")
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    if (companies.size == 1) {
                        Surface(
                            color = Color(0xFFEEF3F9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        ) {
                            Text(
                                text = companies.first().name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = NativeNavy,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    } else if (companies.size > 1) {
                        NativeFormRow(label = stringResource(id = R.string.login_company_label)) {
                            NativeDropdownBox(
                                selectedText = selectedCompany?.name ?: "Select Company",
                                options = companies.map { it.name },
                                onSelectIndex = { idx ->
                                    val chosen = companies[idx]
                                    selectedCompany = chosen
                                    loginError = null
                                    val apiBase = serviceBasePath ?: return@NativeDropdownBox
                                    coroutineScope.launch {
                                        val locs = apiClient.fetchLocations(apiBase, chosen.companyId)
                                            .getOrDefault(emptyList())
                                        locations = locs
                                        selectedLocation = locs.firstOrNull { it.isSelected } ?: locs.firstOrNull()
                                    }
                                },
                                enabled = !isSubmitting,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (locations.isNotEmpty()) {
                        NativeFormRow(label = stringResource(id = R.string.login_location_label)) {
                            NativeDropdownBox(
                                selectedText = selectedLocation?.name ?: "Select Location",
                                options = locations.map { it.name },
                                onSelectIndex = { idx ->
                                    selectedLocation = locations[idx]
                                    loginError = null
                                },
                                enabled = !isSubmitting,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    NativeFormRow(label = stringResource(id = R.string.login_username_label)) {
                        NativeCompactInput(
                            value = username,
                            onValueChange = {
                                username = it
                                loginError = null
                            },
                            placeholder = "Username",
                            enabled = !isSubmitting,
                            isPassword = false,
                            passwordVisible = true,
                            onTogglePassword = null,
                            imeAction = ImeAction.Next,
                            onDone = {},
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    NativeFormRow(label = stringResource(id = R.string.login_password_label)) {
                        NativeCompactInput(
                            value = password,
                            onValueChange = {
                                password = it
                                loginError = null
                            },
                            placeholder = "Password",
                            enabled = !isSubmitting,
                            isPassword = true,
                            passwordVisible = passwordVisible,
                            onTogglePassword = { passwordVisible = !passwordVisible },
                            imeAction = ImeAction.Done,
                            onDone = performLogin,
                        )
                    }

                    AnimatedVisibility(visible = loginError != null) {
                        Text(
                            text = loginError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = OnerCrimson,
                                fontWeight = FontWeight.Medium,
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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
                                onClick = performLogin,
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NativeBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF1E293B),
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = NativeNavy,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(id = R.string.login_button), maxLines = 1)
                                }
                            }

                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    username = ""
                                    password = ""
                                    loginError = null
                                },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NativeAmber,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.login_cancel_button), maxLines = 1)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = NativeBorder)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(id = R.string.brand_suite_name),
                    style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFF1E293B)),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(id = R.string.copyright_spaced),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF475569),
                        fontSize = 11.5.sp,
                    ),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NativeFormRow(
    label: String,
    content: @Composable () -> Unit,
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
            content()
        }
    }
}

@Composable
private fun NativeDropdownBox(
    selectedText: String,
    options: List<String>,
    onSelectIndex: (Int) -> Unit,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, NativeBorder),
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
                    text = selectedText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF1E293B)),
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
            options.forEachIndexed { idx, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelectIndex(idx)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun NativeCompactInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    isPassword: Boolean,
    passwordVisible: Boolean,
    onTogglePassword: (() -> Unit)?,
    imeAction: ImeAction,
    onDone: () -> Unit,
) {
    Surface(
        color = NativeInputFill,
        border = BorderStroke(1.dp, NativeBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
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
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF94A3B8)),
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
                    cursorBrush = SolidColor(NativeNavy),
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
