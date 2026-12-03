package com.veto.pathoaviaires

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.veto.pathoaviaires.ui.MainAppScreen
import com.veto.pathoaviaires.ui.PathoAviairesTheme
import com.veto.pathoaviaires.ui.PathoViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PathoAviairesTheme {
                val vm: PathoViewModel = viewModel()
                MainAppScreen(viewModel = vm)
            }
        }
    }
}
