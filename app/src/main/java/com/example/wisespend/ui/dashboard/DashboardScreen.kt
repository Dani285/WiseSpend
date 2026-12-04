package com.example.wisespend.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wisespend.ui.components.BalanceHeroCard
import com.example.wisespend.ui.components.CategoryDonutChart
import com.example.wisespend.ui.components.IncomeExpenseBarChart
import com.example.wisespend.ui.components.SectionHeader
import com.example.wisespend.ui.components.TransactionRow
import com.example.wisespend.ui.theme.TealPrimary
import androidx.compose.foundation.layout.Row

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenTransaction: (Long) -> Unit,
    onSeeAll: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val periodLabel = when (state.period) {
        PeriodFilter.THIS_MONTH -> "This month overview"
        PeriodFilter.ALL -> "All-time overview"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                BalanceHeroCard(
                    balance = state.summary.balance,
                    income = state.summary.income,
                    expense = state.summary.expense,
                    periodLabel = periodLabel
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PeriodChip("This month", state.period == PeriodFilter.THIS_MONTH) {
                    viewModel.setPeriod(PeriodFilter.THIS_MONTH)
                }
                PeriodChip("All time", state.period == PeriodFilter.ALL) {
                    viewModel.setPeriod(PeriodFilter.ALL)
                }
            }
        }
        item { CategoryDonutChart(items = state.categorySpend) }
        item { IncomeExpenseBarChart(trends = state.trends) }
        item {
            SectionHeader(title = "Recent activity", action = "See all", onAction = onSeeAll)
        }
        if (state.recent.isEmpty()) {
            item {
                Text(
                    "No transactions yet. Tap + to add one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.recent, key = { it.transaction.transactionId }) { item ->
                TransactionRow(
                    item = item,
                    onClick = { onOpenTransaction(item.transaction.transactionId) }
                )
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun PeriodChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TealPrimary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}
