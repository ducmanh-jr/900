package com.englishlearning.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.englishlearning.app.ui.MainScreen
import com.englishlearning.app.ui.theme.FluentOneDriveTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FluentOneDriveTheme {
                MainScreen()
            }
        }
    }
}
