package com.shohei.kakeibo.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shohei.kakeibo.R
import com.shohei.kakeibo.data.entity.Category
import com.shohei.kakeibo.ui.common.formatDateInput
import com.shohei.kakeibo.ui.theme.KakeiboTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ViewModelとつなぐ入口。expenseIdがnullなら新規登録
@Composable
fun ExpenseEditScreen(
    expenseId: Long?,
    onBack: () -> Unit,
    onFinished: (EditResult) -> Unit,
    onEditCategoriesClick: () -> Unit,
    viewModel: ExpenseEditViewModel = viewModel(factory = ExpenseEditViewModel.factory(expenseId)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(uiState.result) {
        uiState.result?.let {
            // 一覧に戻ったとき、完了メッセージがキーボードに隠れないようにする
            keyboard?.hide()
            onFinished(it)
        }
    }

    ExpenseEditContent(
        uiState = uiState,
        onAmountChange = viewModel::onAmountChange,
        onCategorySelect = viewModel::onCategorySelect,
        onDateChange = viewModel::onDateChange,
        onMemoChange = viewModel::onMemoChange,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        onBack = onBack,
        onEditCategoriesClick = onEditCategoriesClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditContent(
    uiState: ExpenseEditUiState,
    onAmountChange: (String) -> Unit,
    onCategorySelect: (Long) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onMemoChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onEditCategoriesClick: () -> Unit,
) {
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // 端末の戻る操作でも、入力があれば破棄してよいか確認する
    BackHandler(enabled = uiState.hasChanges) { showDiscardDialog = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isNew) "支出を追加" else "支出を編集") },
                navigationIcon = {
                    IconButton(onClick = { if (uiState.hasChanges) showDiscardDialog = true else onBack() }) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "戻る")
                    }
                },
                actions = {
                    if (!uiState.isNew) {
                        IconButton(onClick = { showDeleteDialog = true }, enabled = !uiState.isLoading) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = "削除")
                        }
                    }
                },
            )
        },
        bottomBar = {
            Button(
                onClick = onSave,
                enabled = uiState.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()   // キーボードが出たら、その上に動かす
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("保存")
            }
        },
    ) { innerPadding ->
        // 読み込みが終わってから入力欄を出す(入力欄は最初の値を1回だけ受け取るため)
        if (!uiState.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AmountField(uiState.amountText, uiState.amountError, onAmountChange)
                CategoryField(
                    uiState.categories, uiState.selectedCategoryId, onCategorySelect, onEditCategoriesClick,
                )
                DateField(uiState.date, onDateChange)
                MemoField(uiState.memo, uiState.memoError, onMemoChange)
            }
        }
    }

    if (showDiscardDialog) {
        ConfirmDialog(
            message = "入力内容を破棄しますか?",
            confirmLabel = "破棄",
            onConfirm = { showDiscardDialog = false; onBack() },
            onDismiss = { showDiscardDialog = false },
        )
    }
    if (showDeleteDialog) {
        ConfirmDialog(
            message = "この支出を削除しますか?",
            confirmLabel = "削除",
            onConfirm = { showDeleteDialog = false; onDelete() },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

// 入力中の文字は画面側でも持つ。ViewModel経由だけにすると反映が一瞬遅れ、日本語の変換中に文字が乱れることがある
@Composable
private fun AmountField(initialText: String, error: String?, onChange: (String) -> Unit) {
    // カーソルを末尾に置いて始める
    var field by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    val focusRequester = remember { FocusRequester() }
    var focusedOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!focusedOnce) {
            focusRequester.requestFocus()
            focusedOnce = true
        }
    }
    OutlinedTextField(
        value = field,
        onValueChange = {
            val normalized = normalizeAmountText(it.text)
            // 数字以外を取り除いたときは、カーソル位置もその分だけ手前にずらす
            field = if (normalized == it.text) {
                it
            } else {
                TextFieldValue(normalized, TextRange(normalizeAmountText(it.text.take(it.selection.end)).length))
            }
            onChange(normalized)
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        label = { Text("金額") },
        prefix = { Text("¥") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryField(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onEditClick: () -> Unit,
) {
    Column {
        FieldLabel("カテゴリ")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == selectedId,
                    onClick = { onSelect(category.id) },
                    label = { Text(category.name) },
                )
            }
            AssistChip(onClick = onEditClick, label = { Text("編集") })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(date: LocalDate, onChange: (LocalDate) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    Column {
        FieldLabel("日付")
        OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text(formatDateInput(date))
        }
    }
    if (showPicker) {
        // DatePickerは日付をUTCの0時で扱うので、変換もUTCでそろえる
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("キャンセル") }
            },
        ) {
            DatePicker(state = pickerState, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
    }
}

@Composable
private fun MemoField(initialText: String, error: String?, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(initialText) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onChange(it)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("メモ(任意)") },
        isError = error != null || text.length > MAX_MEMO_LENGTH,
        supportingText = {
            val counter = "${text.length}/$MAX_MEMO_LENGTH"
            Text(if (error == null) counter else "$error($counter)")
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        singleLine = true,
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ConfirmDialog(
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Preview(showBackground = true)
@Composable
private fun ExpenseEditPreview() {
    KakeiboTheme(dynamicColor = false) {
        ExpenseEditContent(
            uiState = ExpenseEditUiState(
                isNew = false,
                amountText = "980",
                selectedCategoryId = 1,
                date = LocalDate.of(2026, 9, 25),
                memo = "ランチ",
                categories = listOf("食費", "日用品", "交通費", "住居・光熱費", "その他")
                    .mapIndexed { i, name -> Category(id = i + 1L, name = name, sortOrder = i) },
                isLoading = false,
            ),
            onAmountChange = {}, onCategorySelect = {}, onDateChange = {}, onMemoChange = {},
            onSave = {}, onDelete = {}, onBack = {}, onEditCategoriesClick = {},
        )
    }
}
