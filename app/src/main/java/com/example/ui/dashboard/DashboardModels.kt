package com.example.ui.dashboard

import androidx.compose.ui.graphics.vector.ImageVector

enum class DashboardTab(val route: String) {
    OVERVIEW("overview"),
    MODULES("modules"),
    APPROVALS("approvals"),
    REPORTS("reports"),
}

enum class ModuleCategory(val label: String) {
    ALL("All"),
    OPERATIONS("Operations"),
    FINANCE("Finance"),
    PEOPLE("People"),
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DECLINED("Declined"),
}

enum class ReportPeriod(val label: String) {
    SIX_MONTHS("6M"),
    YTD("YTD"),
    ONE_YEAR("1Y"),
}

data class KpiMetric(
    val id: String,
    val title: String,
    val value: String,
    val delta: String,
    val isPositive: Boolean,
    val subtitle: String,
    val icon: ImageVector,
)

data class ErpModule(
    val id: String,
    val name: String,
    val code: String,
    val category: ModuleCategory,
    val summary: String,
    val activeCountLabel: String,
    val healthNote: String,
    val icon: ImageVector,
    val quickStats: List<Pair<String, String>>,
)

data class ApprovalItem(
    val id: String,
    val refCode: String,
    val title: String,
    val requester: String,
    val department: String,
    val amount: String,
    val submittedAgo: String,
    val status: ApprovalStatus,
)

data class ActivityLogItem(
    val id: String,
    val title: String,
    val detail: String,
    val timestamp: String,
    val tag: String,
)

data class MonthlyCashflowPoint(
    val month: String,
    val revenueLakhs: Float,
    val expenseLakhs: Float,
)

data class DashboardUiState(
    val selectedTab: DashboardTab = DashboardTab.OVERVIEW,
    val searchQuery: String = "",
    val selectedCategory: ModuleCategory = ModuleCategory.ALL,
    val selectedApprovalFilter: ApprovalStatus? = ApprovalStatus.PENDING,
    val selectedPeriod: ReportPeriod = ReportPeriod.SIX_MONTHS,
    val inspectedModule: ErpModule? = null,
    val kpis: List<KpiMetric> = emptyList(),
    val modules: List<ErpModule> = emptyList(),
    val approvals: List<ApprovalItem> = emptyList(),
    val recentActivity: List<ActivityLogItem> = emptyList(),
    val cashflowSeries: List<MonthlyCashflowPoint> = emptyList(),
) {
    val pendingApprovalCount: Int
        get() = approvals.count { it.status == ApprovalStatus.PENDING }

    val filteredModules: List<ErpModule>
        get() = modules.filter { module ->
            val matchesCategory = selectedCategory == ModuleCategory.ALL || module.category == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                module.name.contains(q, ignoreCase = true) ||
                module.code.contains(q, ignoreCase = true) ||
                module.summary.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }

    val filteredApprovals: List<ApprovalItem>
        get() = approvals.filter { item ->
            val matchesStatus = selectedApprovalFilter == null || item.status == selectedApprovalFilter
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.refCode.contains(q, ignoreCase = true) ||
                item.requester.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
}
