package com.shohei.kakeibo.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shohei.kakeibo.ui.common.MonthSelector
import com.shohei.kakeibo.ui.common.formatPercent
import com.shohei.kakeibo.ui.common.formatYen
import com.shohei.kakeibo.ui.theme.KakeiboTheme
import java.time.YearMonth

// ViewModelとつなぐ入口
@Composable
fun SummaryScreen(
    bottomBar: @Composable () -> Unit,
    viewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SummaryContent(
        uiState = uiState,
        bottomBar = bottomBar,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SummaryContent(
    uiState: SummaryUiState,
    bottomBar: @Composable () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("集計") }) },
        bottomBar = bottomBar,
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            MonthSelector(uiState.yearMonth, onPreviousMonth, onNextMonth)
            TotalCard(uiState.monthTotal, uiState.count)
            when {
                uiState.isLoading -> Unit
                uiState.rows.isEmpty() -> EmptyMessage()
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(uiState.rows, key = { it.categoryId }) { CategoryRow(it) }
                }
            }
        }
    }
}

@Composable
private fun TotalCard(total: Long, count: Int) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("月の合計", style = MaterialTheme.typography.labelLarge)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatYen(total),
                    modifier = Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text("${count}件", modifier = Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun CategoryRow(row: CategorySummary) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                row.categoryName,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatYen(row.total))
            Text(
                formatPercent(row.ratio),
                modifier = Modifier.widthIn(min = 56.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // 割合は上の文字で読み上げるので、横棒は読み上げの対象から外す
        LinearProgressIndicator(
            progress = { row.ratio.toFloat() },
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun EmptyMessage() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            "この月の支出はまだありません",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SummaryPreview() {
    KakeiboTheme(dynamicColor = false) {
        SummaryContent(
            uiState = SummaryUiState(
                yearMonth = YearMonth.of(2026, 9),
                monthTotal = 95_300,
                count = 12,
                rows = listOf(
                    CategorySummary(1, "食費", 45_000, 0.472),
                    CategorySummary(4, "住居・光熱費", 38_000, 0.399),
                    CategorySummary(3, "交通費", 12_300, 0.129),
                ),
                isLoading = false,
            ),
            bottomBar = {}, onPreviousMonth = {}, onNextMonth = {},
        )
    }
}
