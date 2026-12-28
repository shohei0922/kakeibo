package com.shohei.kakeibo

import android.app.Application
import com.shohei.kakeibo.data.AppDatabase
import com.shohei.kakeibo.data.CategoryRepository
import com.shohei.kakeibo.data.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.YearMonth

class KakeiboApplication : Application() {
    private val database by lazy { AppDatabase.getInstance(this) }
    val expenseRepository by lazy { ExpenseRepository(database.expenseDao()) }
    val categoryRepository by lazy { CategoryRepository(database.categoryDao()) }

    // 一覧画面と集計画面で共有する「選択中の月」
    val selectedMonth = MutableStateFlow(YearMonth.now())
}
