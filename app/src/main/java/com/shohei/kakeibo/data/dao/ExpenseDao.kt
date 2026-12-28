package com.shohei.kakeibo.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.shohei.kakeibo.data.entity.Expense
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ExpenseDao {

    // 一覧画面用:期間内の支出を、カテゴリ名つきで新しい順に取得
    @Query(
        """
        SELECT e.*, c.name AS categoryName
        FROM expenses AS e
        INNER JOIN categories AS c ON e.categoryId = c.id
        WHERE e.date BETWEEN :start AND :end
        ORDER BY e.date DESC, e.createdAt DESC
        """
    )
    fun observeInRange(start: LocalDate, end: LocalDate): Flow<List<ExpenseWithCategoryName>>

    // 集計画面用:期間内のカテゴリ別の合計と件数を、金額の大きい順に取得
    @Query(
        """
        SELECT c.id AS categoryId, c.name AS categoryName, SUM(e.amount) AS total,
               COUNT(*) AS count
        FROM expenses AS e
        INNER JOIN categories AS c ON e.categoryId = c.id
        WHERE e.date BETWEEN :start AND :end
        GROUP BY c.id
        ORDER BY total DESC, c.sortOrder ASC
        """
    )
    fun observeCategoryTotals(start: LocalDate, end: LocalDate): Flow<List<CategoryTotal>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): Expense?

    @Insert
    suspend fun insert(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)
}

// JOINの結果を受け取るクラス
data class ExpenseWithCategoryName(
    @Embedded val expense: Expense,
    val categoryName: String,
)

data class CategoryTotal(
    val categoryId: Long,
    val categoryName: String,
    val total: Long,
    val count: Int,
)
