package com.shohei.kakeibo.ui.edit

const val MAX_AMOUNT = 9_999_999L
const val MAX_MEMO_LENGTH = 100

// 数字以外を取り除き、全角数字は半角にそろえる
fun normalizeAmountText(input: String): String =
    input.mapNotNull { it.digitToIntOrNull() }.joinToString("")

// 問題がなければnull、あればエラー文を返す
fun validateAmount(text: String): String? {
    val amount = text.toLongOrNull()
    return if (amount == null || amount !in 1..MAX_AMOUNT) {
        "1〜9,999,999の整数で入力してください"
    } else {
        null
    }
}

fun validateMemo(memo: String): String? =
    if (memo.length > MAX_MEMO_LENGTH) "${MAX_MEMO_LENGTH}文字以内で入力してください" else null
