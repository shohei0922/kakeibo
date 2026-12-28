package com.shohei.kakeibo.ui.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shohei.kakeibo.R
import com.shohei.kakeibo.data.MAX_CATEGORY_NAME_LENGTH
import com.shohei.kakeibo.data.entity.Category
import com.shohei.kakeibo.ui.theme.KakeiboTheme

// ViewModelとつなぐ入口
@Composable
fun CategoryListScreen(
    onBack: () -> Unit,
    viewModel: CategoryListViewModel = viewModel(factory = CategoryListViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CategoryListContent(
        uiState = uiState,
        onBack = onBack,
        onAddClick = viewModel::onAddClick,
        onCategoryClick = viewModel::onCategoryClick,
        onVisibleChange = viewModel::onVisibleChange,
        onMoveUp = viewModel::onMoveUp,
        onMoveDown = viewModel::onMoveDown,
    )
    uiState.dialog?.let { dialog ->
        CategoryNameDialog(
            dialog = dialog,
            onNameChange = viewModel::onNameChange,
            onConfirm = viewModel::onDialogConfirm,
            onDismiss = viewModel::onDialogDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryListContent(
    uiState: CategoryListUiState,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onCategoryClick: (Category) -> Unit,
    onVisibleChange: (Category, Boolean) -> Unit,
    onMoveUp: (Category) -> Unit,
    onMoveDown: (Category) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("カテゴリ管理") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "戻る")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "カテゴリを追加")
            }
        },
    ) { innerPadding ->
        // 下の余白は、最後の行が+ボタンに隠れないようにするため
        LazyColumn(
            Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            itemsIndexed(uiState.categories, key = { _, category -> category.id }) { index, category ->
                CategoryRow(
                    category = category,
                    isFirst = index == 0,
                    isLast = index == uiState.categories.lastIndex,
                    canToggle = uiState.canToggle(category),
                    onClick = { onCategoryClick(category) },
                    onVisibleChange = { onVisibleChange(category, it) },
                    onMoveUp = { onMoveUp(category) },
                    onMoveDown = { onMoveDown(category) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    isFirst: Boolean,
    isLast: Boolean,
    canToggle: Boolean,
    onClick: () -> Unit,
    onVisibleChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMoveUp, enabled = !isFirst) {
            Icon(painterResource(R.drawable.ic_arrow_up), contentDescription = "${category.name}を上へ")
        }
        IconButton(onClick = onMoveDown, enabled = !isLast) {
            Icon(painterResource(R.drawable.ic_arrow_down), contentDescription = "${category.name}を下へ")
        }
        Text(
            category.name,
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "名前を変更", onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 20.dp),
            // 非表示のカテゴリはグレーにする
            color = if (category.isHidden) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Switch(
            checked = !category.isHidden,
            onCheckedChange = onVisibleChange,
            enabled = canToggle,
            modifier = Modifier.semantics { contentDescription = "${category.name}を表示" },
        )
    }
    HorizontalDivider()
}

@Composable
private fun CategoryNameDialog(
    dialog: CategoryDialog,
    onNameChange: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialName = (dialog as? CategoryDialog.Rename)?.currentName.orEmpty()
    // カーソルを末尾に置いて始める。画面を回転しても入力を残す
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialName, TextRange(initialName.length)))
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (dialog is CategoryDialog.Add) "カテゴリを追加" else "名前を変更") },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = {
                    if (it.text != field.text) onNameChange()
                    field = it
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                label = { Text("カテゴリ名") },
                isError = dialog.error != null || field.text.trim().length > MAX_CATEGORY_NAME_LENGTH,
                supportingText = {
                    Text(dialog.error ?: "${field.text.trim().length}/$MAX_CATEGORY_NAME_LENGTH")
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConfirm(field.text) }),
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(field.text) }, enabled = field.text.isNotBlank()) {
                Text(if (dialog is CategoryDialog.Add) "追加" else "変更")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Preview(showBackground = true)
@Composable
private fun CategoryListPreview() {
    KakeiboTheme(dynamicColor = false) {
        CategoryListContent(
            uiState = CategoryListUiState(
                categories = listOf("食費", "日用品", "交通費", "住居・光熱費").mapIndexed { i, name ->
                    Category(id = i + 1L, name = name, sortOrder = i, isHidden = i == 2)
                },
            ),
            onBack = {}, onAddClick = {}, onCategoryClick = {},
            onVisibleChange = { _, _ -> }, onMoveUp = {}, onMoveDown = {},
        )
    }
}
