package com.shohei.kakeibo.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shohei.kakeibo.R
import com.shohei.kakeibo.ui.common.MonthSelector
import com.shohei.kakeibo.ui.common.formatDay
import com.shohei.kakeibo.ui.common.formatYen
import com.shohei.kakeibo.ui.theme.KakeiboTheme
import java.time.LocalDate
import java.time.YearMonth

private const val LARGE_FONT_SCALE = 1.3f

// ViewModelとつなぐ入口
@Composable
fun ExpenseListScreen(
    snackbarHostState: SnackbarHostState,
    bottomBar: @Composable () -> Unit,
    onAddClick: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onCategorySettingsClick: () -> Unit,
    viewModel: ExpenseListViewModel = viewModel(factory = ExpenseListViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExpenseListContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        bottomBar = bottomBar,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onAddClick = onAddClick,
        onExpenseClick = onExpenseClick,
        onCategorySettingsClick = onCategorySettingsClick,
    )
}

// 表示だけを担当する(ViewModelを知らないのでプレビューできる)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseListContent(
    uiState: ExpenseListUiState,
    snackbarHostState: SnackbarHostState,
    bottomBar: @Composable () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddClick: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onCategorySettingsClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("家計簿") },
                actions = {
                    IconButton(onClick = onCategorySettingsClick) {
                        Icon(painterResource(R.drawable.ic_settings), contentDescription = "カテゴリ管理")
                    }
                },
            )
        },
        bottomBar = bottomBar,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "支出を追加")
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            MonthSelector(uiState.yearMonth, onPreviousMonth, onNextMonth)
            MonthTotalCard(uiState.monthTotal)
            when {
                uiState.isLoading -> Unit
                uiState.days.isEmpty() -> EmptyMessage()
                else -> ExpenseList(uiState.days, onExpenseClick)
            }
        }
    }
}

@Composable
private fun MonthTotalCard(total: Long) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("今月の支出", style = MaterialTheme.typography.labelLarge)
            Text(formatYen(total), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun EmptyMessage() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            "この月の支出はまだありません。\n+ボタンから追加できます",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExpenseList(days: List<DaySection>, onExpenseClick: (Long) -> Unit) {
    // 下の余白は、最後の行が+ボタンに隠れないようにするため
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        days.forEach { day ->
            item(key = "day-${day.date}") { DayHeader(day) }
            items(day.items, key = { it.id }) { expense ->
                ExpenseRow(expense, onClick = { onExpenseClick(expense.id) })
            }
        }
    }
}

@Composable
private fun DayHeader(day: DaySection) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                formatDay(day.date),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                formatYen(day.dayTotal),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun ExpenseRow(expense: ExpenseItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 文字サイズが大きい設定では横に並べると入りきらないので、メモを下の段に置く
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            Column(Modifier.weight(1f)) {
                CategoryName(expense.categoryName)
                if (expense.memo.isNotEmpty()) Memo(expense.memo)
            }
        } else {
            CategoryName(expense.categoryName, Modifier.weight(1f))
            if (expense.memo.isNotEmpty()) Memo(expense.memo, Modifier.weight(1.5f))
        }
        Text(formatYen(expense.amount))
    }
}

@Composable
private fun CategoryName(name: String, modifier: Modifier = Modifier) {
    Text(name, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Memo(memo: String, modifier: Modifier = Modifier) {
    Text(
        memo,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Preview(showBackground = true)
@Composable
private fun ExpenseListPreview() {
    KakeiboTheme(dynamicColor = false) {
        ExpenseListContent(
            uiState = ExpenseListUiState(
                yearMonth = YearMonth.of(2026, 9),
                monthTotal = 4_460,
                days = listOf(
                    DaySection(
                        LocalDate.of(2026, 9, 25), 1_460,
                        listOf(
                            ExpenseItem(1, "食費", "ランチ", 980),
                            ExpenseItem(2, "交通費", "", 480),
                        ),
                    ),
                    DaySection(
                        LocalDate.of(2026, 9, 24), 3_000,
                        listOf(ExpenseItem(3, "娯楽", "映画とポップコーン", 3_000)),
                    ),
                ),
                isLoading = false,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            bottomBar = {},
            onPreviousMonth = {}, onNextMonth = {}, onAddClick = {},
            onExpenseClick = {}, onCategorySettingsClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseListEmptyPreview() {
    KakeiboTheme(dynamicColor = false) {
        ExpenseListContent(
            uiState = ExpenseListUiState(YearMonth.of(2026, 9), isLoading = false),
            snackbarHostState = remember { SnackbarHostState() },
            bottomBar = {},
            onPreviousMonth = {}, onNextMonth = {}, onAddClick = {},
            onExpenseClick = {}, onCategorySettingsClick = {},
        )
    }
}
