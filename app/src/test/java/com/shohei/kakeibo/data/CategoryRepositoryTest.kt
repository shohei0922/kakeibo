package com.shohei.kakeibo.data

import com.shohei.kakeibo.data.dao.CategoryDao
import com.shohei.kakeibo.data.entity.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryRepositoryTest {

    private val dao = FakeCategoryDao(
        Category(id = 1, name = "食費", sortOrder = 0),
        Category(id = 2, name = "日用品", sortOrder = 1),
        Category(id = 3, name = "交通費", sortOrder = 2, isHidden = true),
    )
    private val repository = CategoryRepository(dao)

    private fun names() = dao.sorted().map { it.name }

    @Test
    fun 追加すると前後の空白を除いて末尾に入る() = runBlocking {
        assertEquals(CategoryNameResult.OK, repository.add("  ペット "))
        assertEquals(listOf("食費", "日用品", "交通費", "ペット"), names())
    }

    @Test
    fun 名前は1文字から20文字まで() = runBlocking {
        assertEquals(CategoryNameResult.INVALID_LENGTH, repository.add("   "))
        assertEquals(CategoryNameResult.INVALID_LENGTH, repository.add("あ".repeat(21)))
        assertEquals(CategoryNameResult.OK, repository.add("あ".repeat(20)))
    }

    @Test
    fun 非表示も含めて同じ名前は使えない() = runBlocking {
        assertEquals(CategoryNameResult.DUPLICATED, repository.add("交通費"))
        assertEquals(CategoryNameResult.DUPLICATED, repository.rename(1, "日用品"))
        assertEquals(CategoryNameResult.OK, repository.rename(1, "食費"))   // 変更なしはそのまま通す
        assertEquals(listOf("食費", "日用品", "交通費"), names())
    }

    @Test
    fun 上下に並び替える() = runBlocking {
        repository.move(3, -1)
        assertEquals(listOf("食費", "交通費", "日用品"), names())
        repository.move(1, 1)
        assertEquals(listOf("交通費", "食費", "日用品"), names())
        assertEquals(listOf(0, 1, 2), dao.sorted().map { it.sortOrder })
    }

    @Test
    fun 端からさらに外へは動かない() = runBlocking {
        repository.move(1, -1)
        repository.move(3, 1)
        assertEquals(listOf("食費", "日用品", "交通費"), names())
    }

    @Test
    fun 表示中の最後の1つは非表示にできない() = runBlocking {
        repository.setHidden(1, true)
        repository.setHidden(2, true)
        assertEquals(listOf("日用品"), dao.sorted().filter { !it.isHidden }.map { it.name })
        repository.setHidden(3, false)
        repository.setHidden(2, true)
        assertEquals(listOf("交通費"), dao.sorted().filter { !it.isHidden }.map { it.name })
    }
}

private class FakeCategoryDao(vararg initial: Category) : CategoryDao {
    private val rows = MutableStateFlow(initial.toList())

    fun sorted() = rows.value.sortedBy { it.sortOrder }

    override fun observeAll() = rows.map { list -> list.sortedBy { it.sortOrder } }
    override fun observeVisible() = observeAll().map { list -> list.filter { !it.isHidden } }
    override suspend fun getById(id: Long) = rows.value.find { it.id == id }
    override suspend fun countByName(name: String) = rows.value.count { it.name == name }
    override suspend fun maxSortOrder() = rows.value.maxOfOrNull { it.sortOrder } ?: -1

    override suspend fun insert(category: Category): Long {
        val id = (rows.value.maxOfOrNull { it.id } ?: 0) + 1
        rows.value += category.copy(id = id)
        return id
    }

    override suspend fun update(category: Category) = updateAll(listOf(category))

    override suspend fun updateAll(categories: List<Category>) {
        val changed = categories.associateBy { it.id }
        rows.value = rows.value.map { changed[it.id] ?: it }
    }
}
