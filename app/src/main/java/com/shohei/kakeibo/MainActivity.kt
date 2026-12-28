package com.shohei.kakeibo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shohei.kakeibo.ui.KakeiboApp
import com.shohei.kakeibo.ui.theme.KakeiboTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KakeiboTheme {
                KakeiboApp()
            }
        }
    }
}
