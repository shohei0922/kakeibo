package com.shohei.kakeibo.data

import com.shohei.kakeibo.data.dao.CategoryDao
import com.shohei.kakeibo.data.entity.Category

enum class CategoryNameResult { OK, INVALID_LENGTH, DUPLICATED }

class CategoryRepository(private val dao: CategoryDao) {

    fun observeAll() = dao.observeAll()
    fun observeVisible() = dao.observeVisible()

    suspend fun add(name: String): CategoryNameResult {
        val trimmed = name.trim()
        val result = validate(trimmed)
        if (result == CategoryNameResult.OK) {
            dao.insert(Category(name = trimmed, sortOrder = dao.maxSortOrder() + 1))
        }
        return result
    }

    suspend fun rename(category: Category, newName: String): CategoryNameResult {
        val trimmed = newName.trim()
        if (trimmed == category.name) return CategoryNameResult.OK
        val result = validate(trimmed)
        if (result == CategoryNameResult.OK) dao.update(category.copy(name = trimmed))
        return result
    }

    suspend fun setHidden(category: Category, hidden: Boolean) =
        dao.update(category.copy(isHidden = hidden))

    suspend fun saveOrder(categories: List<Category>) =
        dao.updateAll(categories.mapIndexed { index, c -> c.copy(sortOrder = index) })

    private suspend fun validate(name: String) = when {
        name.length !in 1..20 -> CategoryNameResult.INVALID_LENGTH
        dao.countByName(name) > 0 -> CategoryNameResult.DUPLICATED
        else -> CategoryNameResult.OK
    }
}
