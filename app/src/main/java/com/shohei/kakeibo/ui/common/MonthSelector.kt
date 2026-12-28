package com.shohei.kakeibo.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.shohei.kakeibo.R
import java.time.YearMonth

// 「◀ 2026年9月 ▶」。一覧画面と集計画面で使う
@Composable
fun MonthSelector(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = "前の月")
        }
        Text(formatMonth(month), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onNext) {
            Icon(painterResource(R.drawable.ic_arrow_right), contentDescription = "次の月")
        }
    }
}
