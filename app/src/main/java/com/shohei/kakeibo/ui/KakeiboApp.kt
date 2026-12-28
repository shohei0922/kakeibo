package com.shohei.kakeibo.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shohei.kakeibo.R
import com.shohei.kakeibo.ui.category.CategoryListScreen
import com.shohei.kakeibo.ui.edit.EditResult
import com.shohei.kakeibo.ui.edit.ExpenseEditScreen
import com.shohei.kakeibo.ui.list.ExpenseListScreen
import com.shohei.kakeibo.ui.summary.SummaryScreen
import kotlinx.coroutines.launch

private object Routes {
    const val LIST = "list"
    const val SUMMARY = "summary"
    const val CATEGORIES = "categories"
    const val EDIT = "edit?expenseId={expenseId}"

    fun edit(expenseId: Long? = null) = if (expenseId == null) "edit" else "edit?expenseId=$expenseId"
}

private const val NO_ID = -1L

// 画面の切り替えをまとめる場所
@Composable
fun KakeiboApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val openCategories = { navController.navigate(Routes.CATEGORIES) { launchSingleTop = true } }

    NavHost(navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            ExpenseListScreen(
                snackbarHostState = snackbarHostState,
                bottomBar = { MainNavigationBar(navController, current = Routes.LIST) },
                // launchSingleTop:連打しても同じ画面を重ねて開かない
                onAddClick = { navController.navigate(Routes.edit()) { launchSingleTop = true } },
                onExpenseClick = { id -> navController.navigate(Routes.edit(id)) { launchSingleTop = true } },
                onCategorySettingsClick = openCategories,
            )
        }
        composable(Routes.SUMMARY) {
            SummaryScreen(
                bottomBar = { MainNavigationBar(navController, current = Routes.SUMMARY) },
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument("expenseId") {
                    type = NavType.LongType
                    defaultValue = NO_ID
                },
            ),
        ) { entry ->
            // 編集画面だけを閉じる。連打しても一覧まで閉じることはない
            val closeEdit = { navController.popBackStack(Routes.EDIT, inclusive = true) }
            ExpenseEditScreen(
                expenseId = entry.arguments?.getLong("expenseId")?.takeIf { it != NO_ID },
                onBack = { closeEdit() },
                onFinished = { result ->
                    if (closeEdit()) {
                        scope.launch { snackbarHostState.showSnackbar(result.message()) }
                    }
                },
                onEditCategoriesClick = openCategories,
            )
        }
        composable(Routes.CATEGORIES) {
            CategoryListScreen(
                onBack = { navController.popBackStack(Routes.CATEGORIES, inclusive = true) },
            )
        }
    }
}

// 画面下の「一覧/集計」。一覧を土台にして、集計はその上に1枚だけ重ねる
@Composable
private fun MainNavigationBar(navController: NavController, current: String) {
    NavigationBar {
        NavigationBarItem(
            selected = current == Routes.LIST,
            onClick = { navController.popBackStack(Routes.LIST, inclusive = false) },
            icon = { Icon(painterResource(R.drawable.ic_list), contentDescription = null) },
            label = { Text("一覧") },
        )
        NavigationBarItem(
            selected = current == Routes.SUMMARY,
            onClick = {
                navController.navigate(Routes.SUMMARY) {
                    popUpTo(Routes.LIST)
                    launchSingleTop = true
                }
            },
            icon = { Icon(painterResource(R.drawable.ic_chart), contentDescription = null) },
            label = { Text("集計") },
        )
    }
}

private fun EditResult.message() = when (this) {
    EditResult.SAVED -> "保存しました"
    EditResult.DELETED -> "削除しました"
    EditResult.NOT_FOUND -> "支出が見つかりませんでした"
}
