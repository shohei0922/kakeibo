package com.shohei.kakeibo.ui.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseInputTest {

    @Test
    fun 数字以外を取り除き全角は半角にする() {
        assertEquals("1234", normalizeAmountText("¥1,234円"))
        assertEquals("980", normalizeAmountText("980"))
        assertEquals("", normalizeAmountText("abc-."))
    }

    @Test
    fun 金額は1から9999999まで() {
        assertNull(validateAmount("1"))
        assertNull(validateAmount("9999999"))
        assertNotNull(validateAmount(""))
        assertNotNull(validateAmount("0"))
        assertNotNull(validateAmount("10000000"))
        assertNotNull(validateAmount("99999999999999999999999"))
    }

    @Test
    fun メモは100文字まで() {
        assertNull(validateMemo(""))
        assertNull(validateMemo("あ".repeat(100)))
        assertNotNull(validateMemo("あ".repeat(101)))
    }
}
