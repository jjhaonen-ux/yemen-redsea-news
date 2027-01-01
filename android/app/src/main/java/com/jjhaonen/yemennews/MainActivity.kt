package com.jjhaonen.yemennews

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jjhaonen.yemennews.ui.AppTheme
import com.jjhaonen.yemennews.ui.HomeScreen
import com.jjhaonen.yemennews.ui.HomeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as App).repository
        setContent {
            AppTheme {
                HomeScreen(viewModel { HomeViewModel(repository) })
            }
        }
    }
}
