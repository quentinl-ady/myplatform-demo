package com.myplatform.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.myplatform.terminal.ui.invoice.InvoiceScreen
import com.myplatform.terminal.ui.invoice.InvoiceViewModel
import com.myplatform.terminal.ui.invoices.InvoicesScreen
import com.myplatform.terminal.ui.invoices.InvoicesViewModel
import com.myplatform.terminal.ui.settings.SettingsScreen
import com.myplatform.terminal.ui.settings.SettingsViewModel
import com.myplatform.terminal.ui.start.StartScreen
import com.myplatform.terminal.ui.start.StartViewModel
import com.myplatform.terminal.ui.theme.TerminalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as TerminalApplication
        setContent {
            TerminalTheme {
                TerminalNavHost(app)
            }
        }
    }
}

private object Routes {
    const val START = "start"
    const val INVOICES = "invoices"
    const val INVOICE_ID = "invoiceId"
    const val INVOICE = "invoice/{$INVOICE_ID}"
    const val SETTINGS = "settings"

    fun invoice(id: Long) = "invoice/$id"
}

@Composable
private fun TerminalNavHost(app: TerminalApplication) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.START) {
        composable(Routes.START) { entry ->
            StartScreen(
                viewModel = viewModel { StartViewModel(app.repository, app.session, app.settings) },
                onReady = {
                    navController.navigate(Routes.INVOICES) { popUpTo(Routes.START) { inclusive = true } }
                },
                onSettings = { entry.ifResumed { navController.navigate(Routes.SETTINGS) } },
            )
        }
        composable(Routes.INVOICES) { entry ->
            InvoicesScreen(
                viewModel = viewModel { InvoicesViewModel(app.repository, app.session) },
                onOpen = { id -> entry.ifResumed { navController.navigate(Routes.invoice(id)) } },
                onSettings = { entry.ifResumed { navController.navigate(Routes.SETTINGS) } },
            )
        }
        composable(
            Routes.INVOICE,
            arguments = listOf(navArgument(Routes.INVOICE_ID) { type = NavType.LongType }),
        ) { entry ->
            val invoiceId = entry.arguments?.getLong(Routes.INVOICE_ID) ?: 0L
            InvoiceScreen(
                viewModel = viewModel { InvoiceViewModel(app.repository, app.session, invoiceId) },
                onBack = { entry.ifResumed { navController.popBackStack() } },
                onBackToList = { entry.ifResumed { navController.backToInvoices() } },
            )
        }
        composable(Routes.SETTINGS) { entry ->
            SettingsScreen(
                viewModel = viewModel { SettingsViewModel(app.settings, app.session) },
                version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                onBack = { entry.ifResumed { navController.popBackStack() } },
                // The terminal is identified again, with the new settings.
                onSaved = {
                    navController.navigate(Routes.START) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }
    }
}

/** Ignores the taps on a screen that is already leaving, e.g. a double tap on Back. */
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

private fun NavHostController.backToInvoices() {
    if (!popBackStack(Routes.INVOICES, inclusive = false)) {
        navigate(Routes.INVOICES) { popUpTo(graph.id) { inclusive = true } }
    }
}
