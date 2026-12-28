package com.shohei.kakeibo.ui.summary

import com.shohei.kakeibo.data.dao.CategoryTotal
import com.shohei.kakeibo.ui.common.formatPercent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class SummaryCalculationTest {

    private val month = YearMonth.of(2026, 9)

    @Test
    fun 合計と件数と割合を計算する() {
        val state = toSummaryUiState(
            month,
            listOf(CategoryTotal(1, "食費", 750, 3), CategoryTotal(3, "交通費", 250, 1)),
        )
        assertEquals(1_000, state.monthTotal)
        assertEquals(4, state.count)
        assertEquals(listOf(0.75, 0.25), state.rows.map { it.ratio })
    }

    @Test
    fun 支出がない月は0円で行もない() {
        val state = toSummaryUiState(month, emptyList())
        assertEquals(0, state.monthTotal)
        assertEquals(0, state.count)
        assertTrue(state.rows.isEmpty())
    }

    @Test
    fun 割合は小数第1位まで四捨五入する() {
        assertEquals("33.3%", formatPercent(1.0 / 3))
        assertEquals("66.7%", formatPercent(2.0 / 3))
        assertEquals("6.3%", formatPercent(1.0 / 16))   // 6.25%
        assertEquals("100.0%", formatPercent(1.0))
    }
}
