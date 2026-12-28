package com.shohei.kakeibo.data

import com.shohei.kakeibo.data.dao.CategoryDao
import com.shohei.kakeibo.data.entity.Category
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class CategoryNameResult { OK, INVALID_LENGTH, DUPLICATED }

const val MAX_CATEGORY_NAME_LENGTH = 20

class CategoryRepository(private val dao: CategoryDao) {

    // 変更は1つずつ順番に行う。ボタンを連打しても、常に最新の状態をもとに変更できる
    private val mutex = Mutex()

    fun observeAll() = dao.observeAll()
    fun observeVisible() = dao.observeVisible()

    suspend fun add(name: String): CategoryNameResult = mutex.withLock {
        val trimmed = name.trim()
        val result = validate(trimmed)
        if (result == CategoryNameResult.OK) {
            dao.insert(Category(name = trimmed, sortOrder = dao.maxSortOrder() + 1))
        }
        result
    }

    suspend fun rename(id: Long, newName: String): CategoryNameResult = mutex.withLock {
        val category = dao.getById(id) ?: return CategoryNameResult.OK
        val trimmed = newName.trim()
        if (trimmed == category.name) return CategoryNameResult.OK
        val result = validate(trimmed)
        if (result == CategoryNameResult.OK) dao.update(category.copy(name = trimmed))
        result
    }

    // 表示中の最後の1つは非表示にしない(支出を登録できなくなるため)
    suspend fun setHidden(id: Long, hidden: Boolean) = mutex.withLock {
        val all = dao.observeAll().first()
        val category = all.find { it.id == id } ?: return
        val isLastVisible = !category.isHidden && all.count { !it.isHidden } == 1
        if (hidden && isLastVisible) return
        dao.update(category.copy(isHidden = hidden))
    }

    // 1つ上(offset = -1)か1つ下(offset = 1)と入れ替えて、全件の並び順を保存する
    suspend fun move(id: Long, offset: Int) = mutex.withLock {
        val all = dao.observeAll().first().toMutableList()
        val from = all.indexOfFirst { it.id == id }
        val to = from + offset
        if (from == -1 || to !in all.indices) return
        all.add(to, all.removeAt(from))
        dao.updateAll(all.mapIndexed { index, c -> c.copy(sortOrder = index) })
    }

    private suspend fun validate(name: String) = when {
        name.length !in 1..MAX_CATEGORY_NAME_LENGTH -> CategoryNameResult.INVALID_LENGTH
        dao.countByName(name) > 0 -> CategoryNameResult.DUPLICATED
        else -> CategoryNameResult.OK
    }
}
