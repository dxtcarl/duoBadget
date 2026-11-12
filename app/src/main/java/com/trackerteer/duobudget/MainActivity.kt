package com.trackerteer.duobudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trackerteer.duobudget.ui.AppScreen
import com.trackerteer.duobudget.ui.BudgetScreen
import com.trackerteer.duobudget.ui.BudgetViewModel
import com.trackerteer.duobudget.ui.ReceiptsScreen
import com.trackerteer.duobudget.ui.ShoppingScreen
import com.trackerteer.duobudget.ui.theme.DuoBudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DuoBudgetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: BudgetViewModel = viewModel()
                    DuoBudgetApp(viewModel)
                }
            }
        }
    }
}

/** Switches between the money dashboard and the shopping list. */
@Composable
private fun DuoBudgetApp(viewModel: BudgetViewModel) {
    val screen by viewModel.screen.collectAsState()
    when (screen) {
        AppScreen.BUDGET -> BudgetScreen(viewModel, onNavigate = viewModel::navigateTo)
        AppScreen.SHOPPING -> ShoppingScreen(viewModel, onNavigate = viewModel::navigateTo)
        AppScreen.HISTORY -> ReceiptsScreen(viewModel, onNavigate = viewModel::navigateTo)
    }
}
