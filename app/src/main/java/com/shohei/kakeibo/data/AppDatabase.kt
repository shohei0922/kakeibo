package com.shohei.kakeibo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shohei.kakeibo.data.dao.CategoryDao
import com.shohei.kakeibo.data.dao.ExpenseDao
import com.shohei.kakeibo.data.entity.Category
import com.shohei.kakeibo.data.entity.Expense

@Database(
    entities = [Expense::class, Category::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        private val DEFAULT_CATEGORIES = listOf(
            "食費", "日用品", "交通費", "住居・光熱費",
            "通信費", "娯楽", "医療", "その他",
        )

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kakeibo.db",
                )
                    .addCallback(seedCallback)
                    .build()
                    .also { instance = it }
            }

        // DBが初めて作られたときに1回だけ呼ばれる
        private val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DEFAULT_CATEGORIES.forEachIndexed { index, name ->
                    db.execSQL(
                        "INSERT INTO categories (name, sortOrder, isHidden, isDefault) VALUES (?, ?, 0, 1)",
                        arrayOf<Any>(name, index),
                    )
                }
            }
        }
    }
}
