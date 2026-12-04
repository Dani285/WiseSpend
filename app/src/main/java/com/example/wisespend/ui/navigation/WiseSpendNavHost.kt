package com.example.wisespend.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.ui.ViewModelFactory
import com.example.wisespend.ui.budgets.BudgetsScreen
import com.example.wisespend.ui.budgets.BudgetsViewModel
import com.example.wisespend.ui.dashboard.DashboardScreen
import com.example.wisespend.ui.dashboard.DashboardViewModel
import com.example.wisespend.ui.goals.GoalsScreen
import com.example.wisespend.ui.goals.GoalsViewModel
import com.example.wisespend.ui.theme.TealPrimary
import com.example.wisespend.ui.transactions.AddEditTransactionScreen
import com.example.wisespend.ui.transactions.AddEditTransactionViewModel
import com.example.wisespend.ui.transactions.TransactionsScreen
import com.example.wisespend.ui.transactions.TransactionsViewModel

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.DASHBOARD, "Home", Icons.Outlined.Home),
    TabItem(Routes.TRANSACTIONS, "Activity", Icons.AutoMirrored.Outlined.ReceiptLong),
    TabItem(Routes.BUDGETS, "Budgets", Icons.Outlined.AccountBalanceWallet),
    TabItem(Routes.GOALS, "Goals", Icons.Outlined.Savings)
)

@Composable
fun WiseSpendNavHost(repository: ExpenseRepository) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showChrome = currentRoute in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showChrome) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showChrome && currentRoute != Routes.BUDGETS && currentRoute != Routes.GOALS) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.ADD_TRANSACTION) },
                    containerColor = TealPrimary
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Add transaction",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable(Routes.DASHBOARD) {
                val vm: DashboardViewModel = viewModel(factory = ViewModelFactory(repository))
                DashboardScreen(
                    viewModel = vm,
                    onOpenTransaction = { id -> navController.navigate(Routes.editTransaction(id)) },
                    onSeeAll = {
                        navController.navigate(Routes.TRANSACTIONS) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.TRANSACTIONS) {
                val vm: TransactionsViewModel = viewModel(factory = ViewModelFactory(repository))
                TransactionsScreen(
                    viewModel = vm,
                    onOpenTransaction = { id -> navController.navigate(Routes.editTransaction(id)) }
                )
            }
            composable(Routes.BUDGETS) {
                val vm: BudgetsViewModel = viewModel(factory = ViewModelFactory(repository))
                BudgetsScreen(viewModel = vm)
            }
            composable(Routes.GOALS) {
                val vm: GoalsViewModel = viewModel(factory = ViewModelFactory(repository))
                GoalsScreen(viewModel = vm)
            }
            composable(Routes.ADD_TRANSACTION) {
                val vm: AddEditTransactionViewModel = viewModel(factory = ViewModelFactory(repository, 0L))
                AddEditTransactionScreen(
                    viewModel = vm,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.EDIT_TRANSACTION,
                arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("transactionId") ?: 0L
                val vm: AddEditTransactionViewModel = viewModel(
                    factory = ViewModelFactory(repository, id)
                )
                AddEditTransactionScreen(
                    viewModel = vm,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
