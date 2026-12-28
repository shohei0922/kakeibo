package com.shohei.kakeibo.data

import com.shohei.kakeibo.data.dao.ExpenseDao
import com.shohei.kakeibo.data.entity.Expense
import java.time.YearMonth

class ExpenseRepository(private val dao: ExpenseDao) {

    fun observeMonth(month: YearMonth) =
        dao.observeInRange(month.atDay(1), month.atEndOfMonth())

    fun observeCategoryTotals(month: YearMonth) =
        dao.observeCategoryTotals(month.atDay(1), month.atEndOfMonth())

    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun add(expense: Expense) = dao.insert(expense)
    suspend fun update(expense: Expense) = dao.update(expense)
    suspend fun delete(expense: Expense) = dao.delete(expense)
}
