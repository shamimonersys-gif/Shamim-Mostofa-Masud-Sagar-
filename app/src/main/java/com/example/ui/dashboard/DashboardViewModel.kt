package com.example.ui.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun selectTab(tab: DashboardTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: ModuleCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectApprovalFilter(status: ApprovalStatus?) {
        _uiState.update { it.copy(selectedApprovalFilter = status) }
    }

    fun selectReportPeriod(period: ReportPeriod) {
        val series = when (period) {
            ReportPeriod.SIX_MONTHS -> sixMonthCashflow()
            ReportPeriod.YTD -> ytdCashflow()
            ReportPeriod.ONE_YEAR -> yearlyCashflow()
        }
        _uiState.update { it.copy(selectedPeriod = period, cashflowSeries = series) }
    }

    fun inspectModule(module: ErpModule?) {
        _uiState.update { it.copy(inspectedModule = module) }
    }

    fun updateApprovalStatus(approvalId: String, newStatus: ApprovalStatus) {
        _uiState.update { state ->
            val target = state.approvals.firstOrNull { it.id == approvalId }
            val updatedApprovals = state.approvals.map { item ->
                if (item.id == approvalId) item.copy(status = newStatus) else item
            }
            val newActivity = if (target != null) {
                listOf(
                    ActivityLogItem(
                        id = "act_${System.currentTimeMillis()}",
                        title = "${target.refCode} ${newStatus.label}",
                        detail = "${target.title} • ${target.amount}",
                        timestamp = "Just now",
                        tag = newStatus.label,
                    )
                ) + state.recentActivity
            } else {
                state.recentActivity
            }
            state.copy(
                approvals = updatedApprovals,
                recentActivity = newActivity,
            )
        }
    }

    private fun createInitialState(): DashboardUiState {
        return DashboardUiState(
            kpis = listOf(
                KpiMetric(
                    id = "kpi_rev",
                    title = "Monthly Revenue",
                    value = "৳ 48.6L",
                    delta = "+12.4%",
                    isPositive = true,
                    subtitle = "vs last month",
                    icon = Icons.Rounded.TrendingUp,
                ),
                KpiMetric(
                    id = "kpi_orders",
                    title = "Active Orders",
                    value = "312",
                    delta = "18 due today",
                    isPositive = true,
                    subtitle = "98.1% SLA on-time",
                    icon = Icons.Rounded.ShoppingCartCheckout,
                ),
                KpiMetric(
                    id = "kpi_stock",
                    title = "Inventory Health",
                    value = "96.4%",
                    delta = "4 low SKUs",
                    isPositive = false,
                    subtitle = "3 warehouses",
                    icon = Icons.Rounded.Inventory2,
                ),
                KpiMetric(
                    id = "kpi_ar",
                    title = "Receivables Due",
                    value = "৳ 9.2L",
                    delta = "-6.8%",
                    isPositive = true,
                    subtitle = "6 open invoices",
                    icon = Icons.Rounded.ReceiptLong,
                ),
            ),
            modules = listOf(
                ErpModule(
                    id = "mod_fin",
                    name = "Finance & General Ledger",
                    code = "FIN-GL",
                    category = ModuleCategory.FINANCE,
                    summary = "Ledgers, multi-currency reconciliation, and automated VAT journals.",
                    activeCountLabel = "142 journals today",
                    healthNote = "Books balanced",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    quickStats = listOf(
                        "Cash in Bank" to "৳ 1.24Cr",
                        "Payables (7d)" to "৳ 6.4L",
                        "Tax Compliance" to "100% Filed",
                    ),
                ),
                ErpModule(
                    id = "mod_inv",
                    name = "Inventory & Warehouse",
                    code = "WMS-02",
                    category = ModuleCategory.OPERATIONS,
                    summary = "Batch tracking, bin replenishment, and multi-depot stock transfers.",
                    activeCountLabel = "1,840 active SKUs",
                    healthNote = "4 reorder alerts",
                    icon = Icons.Rounded.Inventory2,
                    quickStats = listOf(
                        "Total Valuation" to "৳ 84.2L",
                        "Inbound GRNs" to "19 today",
                        "Stock Accuracy" to "99.3%",
                    ),
                ),
                ErpModule(
                    id = "mod_sales",
                    name = "Sales & Distribution",
                    code = "SLS-CRM",
                    category = ModuleCategory.FINANCE,
                    summary = "B2B quotations, dealer credit limits, and dispatch invoicing.",
                    activeCountLabel = "64 quotes open",
                    healthNote = "+14% conversion",
                    icon = Icons.Rounded.Handshake,
                    quickStats = listOf(
                        "Pipeline Value" to "৳ 37.5L",
                        "Dispatched Today" to "28 orders",
                        "Top Territory" to "Dhaka North",
                    ),
                ),
                ErpModule(
                    id = "mod_proc",
                    name = "Procurement & Vendors",
                    code = "PRC-PO",
                    category = ModuleCategory.OPERATIONS,
                    summary = "RFQs, vendor scorecards, purchase orders, and 3-way invoice match.",
                    activeCountLabel = "11 POs awaiting",
                    healthNote = "Avg lead 3.2d",
                    icon = Icons.Rounded.ShoppingCartCheckout,
                    quickStats = listOf(
                        "Approved Vendors" to "86 active",
                        "Open PO Value" to "৳ 15.8L",
                        "On-Time Delivery" to "94.7%",
                    ),
                ),
                ErpModule(
                    id = "mod_mfg",
                    name = "Production & BOM",
                    code = "MFG-MRP",
                    category = ModuleCategory.OPERATIONS,
                    summary = "Work orders, bill of materials, and shop-floor shift efficiency.",
                    activeCountLabel = "9 lines running",
                    healthNote = "91% OEE",
                    icon = Icons.Rounded.Factory,
                    quickStats = listOf(
                        "Active Batches" to "24 runs",
                        "Yield Rate" to "98.2%",
                        "Planned Output" to "4,200 units",
                    ),
                ),
                ErpModule(
                    id = "mod_hr",
                    name = "HR & Payroll",
                    code = "HRM-PAY",
                    category = ModuleCategory.PEOPLE,
                    summary = "Biometric attendance sync, leave workflows, and automated payslips.",
                    activeCountLabel = "248 staff active",
                    healthNote = "97% present",
                    icon = Icons.Rounded.Badge,
                    quickStats = listOf(
                        "On Leave Today" to "7 employees",
                        "Payroll Cycle" to "Ready (25th)",
                        "Open Roles" to "4 positions",
                    ),
                ),
            ),
            approvals = listOf(
                ApprovalItem(
                    id = "apr_1",
                    refCode = "PO-2026-0842",
                    title = "Raw Packaging Polymer Restock",
                    requester = "Tanvir Ahmed",
                    department = "Procurement",
                    amount = "৳ 3,45,000",
                    submittedAgo = "18m ago",
                    status = ApprovalStatus.PENDING,
                ),
                ApprovalItem(
                    id = "apr_2",
                    refCode = "EXP-2026-119",
                    title = "Chattogram Depot Fleet Maintenance",
                    requester = "Nusrat Jahan",
                    department = "Logistics",
                    amount = "৳ 62,500",
                    submittedAgo = "1h ago",
                    status = ApprovalStatus.PENDING,
                ),
                ApprovalItem(
                    id = "apr_3",
                    refCode = "DISC-2026-047",
                    title = "Enterprise Dealer Tier-A Rebate",
                    requester = "Rafiqul Islam",
                    department = "Sales",
                    amount = "৳ 1,20,000",
                    submittedAgo = "3h ago",
                    status = ApprovalStatus.PENDING,
                ),
                ApprovalItem(
                    id = "apr_4",
                    refCode = "PO-2026-0835",
                    title = "Cloud Backup Hardware Renewal",
                    requester = "Farhan Kabir",
                    department = "IT Infrastructure",
                    amount = "৳ 2,10,000",
                    submittedAgo = "Yesterday",
                    status = ApprovalStatus.APPROVED,
                ),
            ),
            recentActivity = listOf(
                ActivityLogItem(
                    id = "act_1",
                    title = "INV-2026-4410 Settled",
                    detail = "Apex Distribution • ৳ 4,85,000 via Bank EFT",
                    timestamp = "12m ago",
                    tag = "Finance",
                ),
                ActivityLogItem(
                    id = "act_2",
                    title = "GRN-9921 Verified",
                    detail = "Gazipur Warehouse • 420 cartons received",
                    timestamp = "44m ago",
                    tag = "Warehouse",
                ),
                ActivityLogItem(
                    id = "act_3",
                    title = "Payroll Pre-Check Passed",
                    detail = "248 active employee timesheets locked",
                    timestamp = "2h ago",
                    tag = "HR & Pay",
                ),
            ),
            cashflowSeries = sixMonthCashflow(),
        )
    }

    private fun sixMonthCashflow(): List<MonthlyCashflowPoint> = listOf(
        MonthlyCashflowPoint("Jul", 36.4f, 24.1f),
        MonthlyCashflowPoint("Aug", 39.2f, 25.8f),
        MonthlyCashflowPoint("Sep", 41.8f, 26.4f),
        MonthlyCashflowPoint("Oct", 44.5f, 28.0f),
        MonthlyCashflowPoint("Nov", 43.2f, 27.3f),
        MonthlyCashflowPoint("Dec", 48.6f, 29.5f),
    )

    private fun ytdCashflow(): List<MonthlyCashflowPoint> = listOf(
        MonthlyCashflowPoint("Q1", 104.0f, 71.5f),
        MonthlyCashflowPoint("Q2", 112.6f, 76.2f),
        MonthlyCashflowPoint("Q3", 117.4f, 76.3f),
        MonthlyCashflowPoint("Q4", 136.3f, 84.8f),
    )

    private fun yearlyCashflow(): List<MonthlyCashflowPoint> = listOf(
        MonthlyCashflowPoint("2022", 340f, 245f),
        MonthlyCashflowPoint("2023", 395f, 272f),
        MonthlyCashflowPoint("2024", 448f, 298f),
        MonthlyCashflowPoint("2025", 492f, 316f),
        MonthlyCashflowPoint("2026", 542f, 338f),
    )
}
