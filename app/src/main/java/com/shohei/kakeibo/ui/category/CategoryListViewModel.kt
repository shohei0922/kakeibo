package com.shohei.kakeibo.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shohei.kakeibo.KakeiboApplication
import com.shohei.kakeibo.data.CategoryNameResult
import com.shohei.kakeibo.data.CategoryRepository
import com.shohei.kakeibo.data.MAX_CATEGORY_NAME_LENGTH
import com.shohei.kakeibo.data.entity.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryListUiState(
    val categories: List<Category> = emptyList(),
    val dialog: CategoryDialog? = null,
) {
    // 表示中が1つだけなら、それを非表示にはできない
    fun canToggle(category: Category) = category.isHidden || categories.count { !it.isHidden } > 1
}

// 入力中の名前は画面側で持つので、ここには開いたときの名前とエラーだけを置く
sealed interface CategoryDialog {
    val error: String?

    data class Add(override val error: String? = null) : CategoryDialog
    data class Rename(
        val id: Long,
        val currentName: String,
        override val error: String? = null,
    ) : CategoryDialog
}

class CategoryListViewModel(private val repository: CategoryRepository) : ViewModel() {

    private val dialog = MutableStateFlow<CategoryDialog?>(null)

    val uiState: StateFlow<CategoryListUiState> =
        combine(repository.observeAll(), dialog, ::CategoryListUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryListUiState())

    fun onAddClick() { dialog.value = CategoryDialog.Add() }

    fun onCategoryClick(category: Category) {
        dialog.value = CategoryDialog.Rename(category.id, category.name)
    }

    fun onDialogDismiss() { dialog.value = null }

    fun onNameChange() = setError(null)

    fun onDialogConfirm(name: String) {
        val target = dialog.value ?: return
        viewModelScope.launch {
            val result = when (target) {
                is CategoryDialog.Add -> repository.add(name)
                is CategoryDialog.Rename -> repository.rename(target.id, name)
            }
            when (result) {
                CategoryNameResult.OK -> dialog.value = null
                CategoryNameResult.INVALID_LENGTH -> setError("1〜${MAX_CATEGORY_NAME_LENGTH}文字で入力してください")
                CategoryNameResult.DUPLICATED -> setError("同じ名前のカテゴリがあります")
            }
        }
    }

    fun onVisibleChange(category: Category, visible: Boolean) {
        viewModelScope.launch { repository.setHidden(category.id, hidden = !visible) }
    }

    fun onMoveUp(category: Category) = move(category, -1)
    fun onMoveDown(category: Category) = move(category, 1)

    private fun move(category: Category, offset: Int) {
        viewModelScope.launch { repository.move(category.id, offset) }
    }

    private fun setError(error: String?) = dialog.update {
        when (it) {
            is CategoryDialog.Add -> it.copy(error = error)
            is CategoryDialog.Rename -> it.copy(error = error)
            null -> null
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as KakeiboApplication
                CategoryListViewModel(app.categoryRepository)
            }
        }
    }
}
