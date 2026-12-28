package com.shohei.kakeibo.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shohei.kakeibo.KakeiboApplication
import com.shohei.kakeibo.data.ExpenseRepository
import com.shohei.kakeibo.data.dao.CategoryTotal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class SummaryUiState(
    val yearMonth: YearMonth,
    val monthTotal: Long = 0,
    val count: Int = 0,
    val rows: List<CategorySummary> = emptyList(),
    val isLoading: Boolean = true,
)

data class CategorySummary(
    val categoryId: Long,
    val categoryName: String,
    val total: Long,
    val ratio: Double,   // 0.0〜1.0
)

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    repository: ExpenseRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {

    val uiState: StateFlow<SummaryUiState> = selectedMonth
        .flatMapLatest { month ->
            repository.observeCategoryTotals(month).map { toSummaryUiState(month, it) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SummaryUiState(selectedMonth.value),
        )

    fun onPreviousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun onNextMonth() = selectedMonth.update { it.plusMonths(1) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as KakeiboApplication
                SummaryViewModel(app.expenseRepository, app.selectedMonth)
            }
        }
    }
}

// 並び順(金額の大きい順)はDAOのクエリで決まっているので、ここでは合計と割合だけを計算する
fun toSummaryUiState(month: YearMonth, totals: List<CategoryTotal>): SummaryUiState {
    val monthTotal = totals.sumOf { it.total }
    return SummaryUiState(
        yearMonth = month,
        monthTotal = monthTotal,
        count = totals.sumOf { it.count },
        rows = totals.map {
            CategorySummary(it.categoryId, it.categoryName, it.total, it.total.toDouble() / monthTotal)
        },
        isLoading = false,
    )
}
