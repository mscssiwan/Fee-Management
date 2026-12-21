package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.AppDatabase
import com.example.data.FeeLedgerRepository
import com.example.ui.FeeLedgerApp
import com.example.ui.FeeLedgerViewModel
import com.example.ui.FeeLedgerViewModelFactory
import com.example.ui.theme.FeeLedgerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FeeLedgerViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        FeeLedgerViewModelFactory(FeeLedgerRepository(db.feeLedgerDao()))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FeeLedgerTheme {
                FeeLedgerApp(viewModel = viewModel)
            }
        }
    }
}
