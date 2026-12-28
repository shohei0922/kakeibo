package com.shohei.kakeibo.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shohei.kakeibo.KakeiboApplication
import com.shohei.kakeibo.data.CategoryRepository
import com.shohei.kakeibo.data.ExpenseRepository
import com.shohei.kakeibo.data.entity.Category
import com.shohei.kakeibo.data.entity.Expense
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EditResult { SAVED, DELETED, NOT_FOUND }

data class ExpenseEditUiState(
    val isNew: Boolean,
    val amountText: String = "",
    val selectedCategoryId: Long? = null,
    val date: LocalDate,
    val memo: String = "",
    val categories: List<Category> = emptyList(),
    val amountError: String? = null,
    val memoError: String? = null,
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false,
    val hasChanges: Boolean = false,
    val result: EditResult? = null,   // nullでなくなったら画面を閉じる
) {
    val canSave: Boolean
        get() = amountText.isNotBlank() && selectedCategoryId != null && !isProcessing
}

class ExpenseEditViewModel(
    private val expenseId: Long?,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ExpenseEditUiState(isNew = expenseId == null, date = LocalDate.now())
    )
    val uiState: StateFlow<ExpenseEditUiState> = _uiState.asStateFlow()

    // 編集前の支出(新規登録ならnull)
    private var original: Expense? = null

    // 画面を開いた時点の内容。「入力を変えたか」の判定に使う
    private var initialState = _uiState.value

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        if (expenseId != null) {
            val expense = expenseRepository.getById(expenseId)
            if (expense == null) {
                _uiState.update { it.copy(result = EditResult.NOT_FOUND) }
                return
            }
            original = expense
            _uiState.update {
                it.copy(
                    amountText = expense.amount.toString(),
                    selectedCategoryId = expense.categoryId,
                    date = expense.date,
                    memo = expense.memo,
                )
            }
            initialState = _uiState.value
        }
        categoryRepository.observeAll().collect { all ->
            // 非表示のカテゴリは出さない。ただし編集中の支出がもともと使っているものは残す
            val choices = all.filter { !it.isHidden || it.id == original?.categoryId }
            edit { state ->
                state.copy(
                    categories = choices,
                    // 選んでいたカテゴリが管理画面で非表示にされたら、選び直してもらう
                    selectedCategoryId = state.selectedCategoryId?.takeIf { id -> choices.any { it.id == id } },
                    isLoading = false,
                )
            }
        }
    }

    fun onAmountChange(text: String) =
        edit { it.copy(amountText = normalizeAmountText(text), amountError = null) }

    fun onCategorySelect(id: Long) = edit { it.copy(selectedCategoryId = id) }

    fun onDateChange(date: LocalDate) = edit { it.copy(date = date) }

    fun onMemoChange(memo: String) = edit { it.copy(memo = memo, memoError = null) }

    fun onSave() {
        val state = _uiState.value
        val categoryId = state.selectedCategoryId
        if (!state.canSave || categoryId == null) return

        val amountError = validateAmount(state.amountText)
        val memoError = validateMemo(state.memo)
        if (amountError != null || memoError != null) {
            _uiState.update { it.copy(amountError = amountError, memoError = memoError) }
            return
        }

        val amount = state.amountText.toLong()
        val memo = state.memo.trim()
        process(EditResult.SAVED) {
            val before = original
            if (before == null) {
                expenseRepository.add(
                    Expense(amount = amount, categoryId = categoryId, date = state.date, memo = memo)
                )
            } else {
                expenseRepository.update(
                    before.copy(amount = amount, categoryId = categoryId, date = state.date, memo = memo)
                )
            }
        }
    }

    fun onDelete() {
        val expense = original ?: return
        process(EditResult.DELETED) { expenseRepository.delete(expense) }
    }

    // 保存・削除の共通処理。連打しても1回しか実行しない
    private fun process(result: EditResult, block: suspend () -> Unit) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            block()
            _uiState.update { it.copy(result = result) }
        }
    }

    private fun edit(change: (ExpenseEditUiState) -> ExpenseEditUiState) = _uiState.update {
        val next = change(it)
        next.copy(
            hasChanges = next.amountText != initialState.amountText ||
                next.selectedCategoryId != initialState.selectedCategoryId ||
                next.date != initialState.date ||
                next.memo != initialState.memo,
        )
    }

    companion object {
        fun factory(expenseId: Long?) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as KakeiboApplication
                ExpenseEditViewModel(expenseId, app.expenseRepository, app.categoryRepository)
            }
        }
    }
}
