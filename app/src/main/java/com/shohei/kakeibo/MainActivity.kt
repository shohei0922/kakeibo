package com.shohei.kakeibo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shohei.kakeibo.ui.list.ExpenseListScreen
import com.shohei.kakeibo.ui.theme.KakeiboTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KakeiboTheme {
                // TODO: 登録・編集画面とカテゴリ管理画面を作ったら、画面遷移に置き換える
                ExpenseListScreen(
                    onAddClick = ::showNotReady,
                    onExpenseClick = { showNotReady() },
                    onCategorySettingsClick = ::showNotReady,
                )
            }
        }
    }

    private fun showNotReady() {
        Toast.makeText(this, "この画面は準備中です", Toast.LENGTH_SHORT).show()
    }
}
