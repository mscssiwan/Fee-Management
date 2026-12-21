package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.AppDatabase
import com.example.data.FeeLedgerRepository
import com.example.data.InAppUpdateHelper
import com.example.ui.FeeLedgerApp
import com.example.ui.FeeLedgerViewModel
import com.example.ui.FeeLedgerViewModelFactory
import com.example.ui.theme.FeeLedgerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FeeLedgerViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        FeeLedgerViewModelFactory(FeeLedgerRepository(db.feeLedgerDao()))
    }

    private var flexibleUpdateReady by mutableStateOf(false)

    private val playUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) {
            // User postponed an optional update; safe to continue using the app.
        }
    }

    private lateinit var inAppUpdateHelper: InAppUpdateHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        inAppUpdateHelper = InAppUpdateHelper(
            activity = this,
            updateLauncher = playUpdateLauncher,
            onFlexibleUpdateReady = { flexibleUpdateReady = true }
        )
        inAppUpdateHelper.registerListener()
        inAppUpdateHelper.checkForUpdate()

        setContent {
            FeeLedgerTheme {
                FeeLedgerApp(
                    viewModel = viewModel,
                    isPlayUpdateDownloaded = flexibleUpdateReady,
                    onRestartForPlayUpdate = { inAppUpdateHelper.completeFlexibleUpdate() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateHelper.isInitialized) {
            inAppUpdateHelper.checkForUpdate()
        }
    }

    override fun onDestroy() {
        if (::inAppUpdateHelper.isInitialized) {
            inAppUpdateHelper.unregisterListener()
        }
        super.onDestroy()
    }
}
