package com.example

import com.example.ui.dashboard.ApprovalStatus
import com.example.ui.dashboard.DashboardTab
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.ModuleCategory
import com.example.ui.dashboard.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardViewModelTest {

    @Test
    fun `approving pending item updates count and activity log`() {
        val viewModel = DashboardViewModel()
        val initialPending = viewModel.uiState.value.pendingApprovalCount
        assertTrue(initialPending > 0)

        val firstPending = viewModel.uiState.value.approvals.first { it.status == ApprovalStatus.PENDING }
        viewModel.updateApprovalStatus(firstPending.id, ApprovalStatus.APPROVED)

        val updatedState = viewModel.uiState.value
        assertEquals(initialPending - 1, updatedState.pendingApprovalCount)
        assertTrue(updatedState.recentActivity.first().title.contains(firstPending.refCode))
    }

    @Test
    fun `filtering modules by category and search query works`() {
        val viewModel = DashboardViewModel()
        viewModel.selectTab(DashboardTab.MODULES)
        viewModel.selectCategory(ModuleCategory.FINANCE)
        viewModel.updateSearchQuery("Sales")

        val results = viewModel.uiState.value.filteredModules
        assertEquals(1, results.size)
        assertEquals("mod_sales", results.first().id)
    }

    @Test
    fun `switching report period updates cashflow series`() {
        val viewModel = DashboardViewModel()
        viewModel.selectReportPeriod(ReportPeriod.YTD)
        assertEquals(4, viewModel.uiState.value.cashflowSeries.size)
        assertEquals("Q1", viewModel.uiState.value.cashflowSeries.first().month)
    }
}
