package com.example.wisespend.ui.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wisespend.data.entity.CategoryEntity
import com.example.wisespend.ui.components.EmptyState
import com.example.wisespend.ui.components.ProgressBarRow
import com.example.wisespend.ui.components.parseHexColor
import com.example.wisespend.ui.theme.ExpenseRed
import com.example.wisespend.ui.theme.TealPrimary
import com.example.wisespend.util.DateFormatters
import com.example.wisespend.util.MoneyFormat

@Composable
fun BudgetsScreen(viewModel: BudgetsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }, containerColor = TealPrimary) {
                Icon(Icons.Outlined.Add, contentDescription = "Add budget", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Text("Budgets", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { viewModel.shiftMonth(-1) }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    DateFormatters.monthYear(state.month, state.year),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = { viewModel.shiftMonth(1) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
                }
            }

            if (state.budgets.isEmpty()) {
                EmptyState("No budgets for this month. Tap + to create one.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.budgets, key = { it.budget.budgetId }) { item ->
                        val progress = if (item.budget.limitAmount == 0L) 0f
                        else item.spent.toFloat() / item.budget.limitAmount.toFloat()
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                ProgressBarRow(
                                    label = item.categoryName,
                                    progress = progress,
                                    trailing = "${MoneyFormat.format(item.spent)} / ${MoneyFormat.format(item.budget.limitAmount)}",
                                    color = if (progress > 1f) ExpenseRed else parseHexColor(item.categoryColor, TealPrimary),
                                    iconName = item.categoryIcon
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { viewModel.deleteBudget(item.budget.budgetId) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = ExpenseRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddBudgetDialog(
            categories = state.categories,
            onDismiss = { showDialog = false },
            onSave = { categoryId, limit ->
                viewModel.saveBudget(categoryId, limit)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBudgetDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, Long) -> Unit
) {
    var selected by remember { mutableStateOf(categories.firstOrNull()) }
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Category", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selected?.categoryId == category.categoryId,
                            onClick = { selected = category },
                            label = { Text(category.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealPrimary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit) },
                    label = { Text("Limit amount") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cat = selected ?: return@TextButton
                    val limit = amount.toLongOrNull() ?: return@TextButton
                    if (limit > 0) onSave(cat.categoryId, limit)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
