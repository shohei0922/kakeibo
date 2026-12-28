package com.shohei.kakeibo.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.shohei.kakeibo.data.entity.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    // カテゴリ管理画面用:非表示も含めて全件
    @Query("SELECT * FROM categories ORDER BY sortOrder")
    fun observeAll(): Flow<List<Category>>

    // 登録画面用:表示中のカテゴリだけ
    @Query("SELECT * FROM categories WHERE isHidden = 0 ORDER BY sortOrder")
    fun observeVisible(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): Category?

    // 重複チェック用
    @Query("SELECT COUNT(*) FROM categories WHERE name = :name")
    suspend fun countByName(name: String): Int

    // 追加時のsortOrder決定用(0件なら-1)
    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories")
    suspend fun maxSortOrder(): Int

    @Insert
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)

    // 並び替え後にまとめて保存
    @Update
    suspend fun updateAll(categories: List<Category>)
}
