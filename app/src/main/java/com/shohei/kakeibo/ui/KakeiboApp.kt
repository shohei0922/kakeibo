package com.shohei.kakeibo.ui

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shohei.kakeibo.ui.edit.EditResult
import com.shohei.kakeibo.ui.edit.ExpenseEditScreen
import com.shohei.kakeibo.ui.list.ExpenseListScreen
import kotlinx.coroutines.launch

private object Routes {
    const val LIST = "list"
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
    val context = LocalContext.current

    // TODO: カテゴリ管理画面を作ったら、画面遷移に置き換える
    val showNotReady = { Toast.makeText(context, "この画面は準備中です", Toast.LENGTH_SHORT).show() }

    NavHost(navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            ExpenseListScreen(
                snackbarHostState = snackbarHostState,
                // launchSingleTop:連打しても同じ画面を重ねて開かない
                onAddClick = { navController.navigate(Routes.edit()) { launchSingleTop = true } },
                onExpenseClick = { id -> navController.navigate(Routes.edit(id)) { launchSingleTop = true } },
                onCategorySettingsClick = showNotReady,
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
                onEditCategoriesClick = showNotReady,
            )
        }
    }
}

private fun EditResult.message() = when (this) {
    EditResult.SAVED -> "保存しました"
    EditResult.DELETED -> "削除しました"
    EditResult.NOT_FOUND -> "支出が見つかりませんでした"
}
