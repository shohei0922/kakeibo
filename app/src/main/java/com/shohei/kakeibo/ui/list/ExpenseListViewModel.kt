package com.shohei.kakeibo.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shohei.kakeibo.KakeiboApplication
import com.shohei.kakeibo.data.ExpenseRepository
import com.shohei.kakeibo.data.dao.ExpenseWithCategoryName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

data class ExpenseListUiState(
    val yearMonth: YearMonth,
    val monthTotal: Long = 0,
    val days: List<DaySection> = emptyList(),
    val isLoading: Boolean = true,
)

data class DaySection(val date: LocalDate, val dayTotal: Long, val items: List<ExpenseItem>)

data class ExpenseItem(val id: Long, val categoryName: String, val memo: String, val amount: Long)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseListViewModel(
    repository: ExpenseRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {

    val uiState: StateFlow<ExpenseListUiState> = selectedMonth
        .flatMapLatest { month ->
            repository.observeMonth(month).map { toUiState(month, it) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ExpenseListUiState(selectedMonth.value),
        )

    fun onPreviousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun onNextMonth() = selectedMonth.update { it.plusMonths(1) }

    private fun toUiState(month: YearMonth, rows: List<ExpenseWithCategoryName>) =
        ExpenseListUiState(
            yearMonth = month,
            monthTotal = rows.sumOf { it.expense.amount },
            days = rows.groupBy { it.expense.date }.map { (date, list) ->
                DaySection(
                    date = date,
                    dayTotal = list.sumOf { it.expense.amount },
                    items = list.map {
                        ExpenseItem(it.expense.id, it.categoryName, it.expense.memo, it.expense.amount)
                    },
                )
            },
            isLoading = false,
        )

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as KakeiboApplication
                ExpenseListViewModel(app.expenseRepository, app.selectedMonth)
            }
        }
    }
}
