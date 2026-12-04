package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCyanBright
import com.example.ui.theme.StatusSuccess
import kotlinx.coroutines.launch

private data class NavDestination(
    val tab: DashboardTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val dashboardDestinations = listOf(
    NavDestination(
        tab = DashboardTab.OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Rounded.SpaceDashboard,
        unselectedIcon = Icons.Outlined.SpaceDashboard,
    ),
    NavDestination(
        tab = DashboardTab.MODULES,
        labelRes = R.string.nav_modules,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
    ),
    NavDestination(
        tab = DashboardTab.APPROVALS,
        labelRes = R.string.nav_approvals,
        selectedIcon = Icons.AutoMirrored.Rounded.FactCheck,
        unselectedIcon = Icons.AutoMirrored.Outlined.FactCheck,
    ),
    NavDestination(
        tab = DashboardTab.REPORTS,
        labelRes = R.string.nav_reports,
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
    ),
)

@Composable
fun DashboardScreen(
    companyName: String,
    locationName: String,
    username: String,
    onOpenWebPortal: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = uiState.selectedTab != DashboardTab.OVERVIEW) {
        viewModel.selectTab(DashboardTab.OVERVIEW)
    }

    val handleApproval: (ApprovalItem, ApprovalStatus) -> Unit = { item, status ->
        viewModel.updateApprovalStatus(item.id, status)
        coroutineScope.launch {
            snackbarHostState.showSnackbar("${item.refCode} marked ${status.label}")
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                DashboardTopBar(
                    companyName = companyName,
                    locationName = locationName,
                    username = username,
                    onOpenWebPortal = onOpenWebPortal,
                    onLogout = onLogout,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.testTag("dashboard_bottom_nav"),
                    ) {
                        dashboardDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                modifier = Modifier.testTag("nav_tab_${dest.tab.route}"),
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        pendingCount = uiState.pendingApprovalCount,
                                    )
                                },
                                label = { Text(stringResource(id = dest.labelRes)) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .testTag("dashboard_nav_rail"),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        dashboardDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                modifier = Modifier.testTag("nav_rail_${dest.tab.route}"),
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        pendingCount = uiState.pendingApprovalCount,
                                    )
                                },
                                label = { Text(stringResource(id = dest.labelRes)) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        label = "dashboard_tab_transition",
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
                    ) { tab ->
                        when (tab) {
                            DashboardTab.OVERVIEW -> OverviewTabContent(
                                uiState = uiState,
                                isWide = useNavRail,
                                onOpenApprovals = { viewModel.selectTab(DashboardTab.APPROVALS) },
                                onOpenModules = { viewModel.selectTab(DashboardTab.MODULES) },
                                onInspectModule = { viewModel.inspectModule(it) },
                                onApprovalAction = handleApproval,
                            )

                            DashboardTab.MODULES -> ModulesTabContent(
                                uiState = uiState,
                                isWide = useNavRail,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onInspectModule = viewModel::inspectModule,
                            )

                            DashboardTab.APPROVALS -> ApprovalsTabContent(
                                uiState = uiState,
                                onFilterSelect = viewModel::selectApprovalFilter,
                                onApprovalAction = handleApproval,
                            )

                            DashboardTab.REPORTS -> ReportsTabContent(
                                uiState = uiState,
                                onSelectPeriod = viewModel::selectReportPeriod,
                            )
                        }
                    }
                }
            }
        }
    }

    uiState.inspectedModule?.let { selectedModule ->
        ModuleDetailSheet(
            module = selectedModule,
            onDismiss = { viewModel.inspectModule(null) },
        )
    }
}

@Composable
private fun NavTabIcon(
    dest: NavDestination,
    selected: Boolean,
    pendingCount: Int,
) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    val label = stringResource(id = dest.labelRes)
    if (dest.tab == DashboardTab.APPROVALS && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(pendingCount.toString()) }
            },
        ) {
            Icon(imageVector = iconVector, contentDescription = label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = label)
    }
}

@Composable
private fun OverviewTabContent(
    uiState: DashboardUiState,
    isWide: Boolean,
    onOpenApprovals: () -> Unit,
    onOpenModules: () -> Unit,
    onInspectModule: (ErpModule) -> Unit,
    onApprovalAction: (ApprovalItem, ApprovalStatus) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("overview_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ExecutiveSummaryBanner(
                pendingApprovals = uiState.pendingApprovalCount,
                onViewApprovals = onOpenApprovals,
            )
        }

        item {
            SectionHeader(
                title = stringResource(id = R.string.section_kpi),
                actionLabel = "Reports",
                onAction = null,
            )
        }

        item {
            val kpiColumns = if (isWide) 4 else 2
            val rows = uiState.kpis.chunked(kpiColumns)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { kpi ->
                            KpiCard(
                                metric = kpi,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(kpiColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(id = R.string.section_modules),
                actionLabel = "See All",
                onAction = onOpenModules,
            )
        }

        items(uiState.modules.take(3), key = { it.id }) { module ->
            ErpModuleCard(
                module = module,
                onClick = { onInspectModule(module) },
            )
        }

        val pendingList = uiState.approvals.filter { it.status == ApprovalStatus.PENDING }
        if (pendingList.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(id = R.string.section_pending_approvals),
                    actionLabel = "Queue (${pendingList.size})",
                    onAction = onOpenApprovals,
                )
            }

            item {
                val topApproval = pendingList.first()
                ApprovalCard(
                    item = topApproval,
                    onApprove = { onApprovalAction(topApproval, ApprovalStatus.APPROVED) },
                    onDecline = { onApprovalAction(topApproval, ApprovalStatus.DECLINED) },
                )
            }
        }

        item {
            SectionHeader(
                title = stringResource(id = R.string.section_recent_activity),
                actionLabel = null,
                onAction = null,
            )
        }

        items(uiState.recentActivity, key = { it.id }) { activity ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activity.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = activity.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activity.timestamp,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulesTabContent(
    uiState: DashboardUiState,
    isWide: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ModuleCategory) -> Unit,
    onInspectModule: (ErpModule) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("modules_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(id = R.string.search_modules_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modules_search_field"),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ModuleCategory.entries) { category ->
                    FilterChip(
                        selected = uiState.selectedCategory == category,
                        onClick = { onCategorySelect(category) },
                        label = { Text(category.label) },
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}"),
                    )
                }
            }
        }

        val modules = uiState.filteredModules
        if (modules.isEmpty()) {
            item {
                EmptyStateCard(
                    title = stringResource(id = R.string.empty_search_title),
                    subtitle = stringResource(id = R.string.empty_search_subtitle),
                )
            }
        } else if (isWide) {
            items(modules.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { module ->
                        ErpModuleCard(
                            module = module,
                            onClick = { onInspectModule(module) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(modules, key = { it.id }) { module ->
                ErpModuleCard(
                    module = module,
                    onClick = { onInspectModule(module) },
                )
            }
        }
    }
}

@Composable
private fun ApprovalsTabContent(
    uiState: DashboardUiState,
    onFilterSelect: (ApprovalStatus?) -> Unit,
    onApprovalAction: (ApprovalItem, ApprovalStatus) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("approvals_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedApprovalFilter == ApprovalStatus.PENDING,
                        onClick = { onFilterSelect(ApprovalStatus.PENDING) },
                        label = { Text("Pending (${uiState.pendingApprovalCount})") },
                        modifier = Modifier.testTag("approval_filter_pending"),
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedApprovalFilter == ApprovalStatus.APPROVED,
                        onClick = { onFilterSelect(ApprovalStatus.APPROVED) },
                        label = { Text("Approved") },
                        modifier = Modifier.testTag("approval_filter_approved"),
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedApprovalFilter == null,
                        onClick = { onFilterSelect(null) },
                        label = { Text("All (${uiState.approvals.size})") },
                        modifier = Modifier.testTag("approval_filter_all"),
                    )
                }
            }
        }

        val items = uiState.filteredApprovals
        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No approvals in this view",
                    subtitle = "Switch filters above to view approved or archived items.",
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                ApprovalCard(
                    item = item,
                    onApprove = { onApprovalAction(item, ApprovalStatus.APPROVED) },
                    onDecline = { onApprovalAction(item, ApprovalStatus.DECLINED) },
                )
            }
        }
    }
}

@Composable
private fun ReportsTabContent(
    uiState: DashboardUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("reports_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Financial Performance",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("period_chip_${period.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        item {
            CashflowBarChartCard(series = uiState.cashflowSeries)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Department Budget Utilization",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    DepartmentBudgetRow("Operations & Supply Chain", 0.78f, "৳ 18.2L / ৳ 23.4L")
                    DepartmentBudgetRow("Sales & Distribution", 0.64f, "৳ 9.6L / ৳ 15.0L")
                    DepartmentBudgetRow("IT & Cloud Security", 0.52f, "৳ 4.1L / ৳ 7.8L")
                    DepartmentBudgetRow("People & Payroll", 0.91f, "৳ 14.5L / ৳ 16.0L")
                }
            }
        }
    }
}

@Composable
private fun DepartmentBudgetRow(
    name: String,
    progress: Float,
    allocation: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = allocation,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = if (progress > 0.85f) StatusSuccess else OnerCyanBright,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
