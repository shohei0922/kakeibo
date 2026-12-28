package com.shohei.kakeibo.ui.common

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter = DateTimeFormatter.ofPattern("M月d日(E)", Locale.JAPAN)
private val dateInputFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.JAPAN)
private val monthFormatter = DateTimeFormatter.ofPattern("yyyy年M月", Locale.JAPAN)

// 例:¥1,234
fun formatYen(amount: Long): String =
    "¥" + NumberFormat.getIntegerInstance(Locale.JAPAN).format(amount)

// 0.365 -> 36.5%(小数第2位を四捨五入)
fun formatPercent(ratio: Double): String = String.format(Locale.JAPAN, "%.1f%%", ratio * 100)

// 例:9月25日(金)
fun formatDay(date: LocalDate): String = date.format(dayFormatter)

// 例:2026年9月
fun formatMonth(month: YearMonth): String = month.format(monthFormatter)

// 例:2026/09/25
fun formatDateInput(date: LocalDate): String = date.format(dateInputFormatter)
