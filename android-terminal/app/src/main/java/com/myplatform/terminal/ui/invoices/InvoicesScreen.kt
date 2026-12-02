package com.myplatform.terminal.ui.invoices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.data.TerminalContext
import com.myplatform.terminal.model.InvoiceFilter
import com.myplatform.terminal.model.InvoiceViews
import com.myplatform.terminal.model.Money
import com.myplatform.terminal.model.Tone
import com.myplatform.terminal.ui.components.LoadingPanel
import com.myplatform.terminal.ui.components.MessagePanel
import com.myplatform.terminal.ui.components.StatusBadge
import com.myplatform.terminal.ui.theme.TerminalColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesScreen(viewModel: InvoicesViewModel, onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Back from an invoice, or from the payment app: the list shows what changed.
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Title(state.context) },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            TabRow(selectedTabIndex = state.filter.ordinal) {
                InvoiceFilter.entries.forEach { filter ->
                    val count = state.count(filter)
                    Tab(
                        selected = state.filter == filter,
                        onClick = { viewModel.select(filter) },
                        text = {
                            Text(
                                if (filter == InvoiceFilter.TO_COLLECT && count > 0) "${filter.label} ($count)" else filter.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            when {
                !state.loaded && state.loading -> LoadingPanel("Loading the invoices…")
                !state.loaded && state.error != null -> MessagePanel(
                    icon = Icons.Filled.Warning,
                    title = "Couldn't load the invoices",
                    message = state.error,
                    tone = Tone.WARNING,
                ) {
                    Button(onClick = viewModel::refresh) { Text("Try again") }
                }
                else -> PullToRefreshBox(
                    isRefreshing = state.loading,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    InvoiceList(state, onOpen = onOpen, onRetry = viewModel::refresh)
                }
            }
        }
    }
}

@Composable
private fun Title(context: TerminalContext?) {
    Column {
        Text(
            context?.companyName?.takeIf { it.isNotBlank() } ?: "Invoices",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val store = listOfNotNull(
            context?.storeReference?.takeIf { it.isNotBlank() },
            context?.storeCity?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (store.isNotEmpty()) {
            Text(
                store,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InvoiceList(state: InvoicesUiState, onOpen: (Long) -> Unit, onRetry: () -> Unit) {
    val invoices = state.visible
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.error?.let { error ->
            item(key = "error") { RefreshError(error, onRetry) }
        }
        if (invoices.isEmpty()) {
            item(key = "empty") {
                when (state.filter) {
                    InvoiceFilter.TO_COLLECT -> MessagePanel(
                        Icons.Filled.CheckCircle, "Nothing to collect", "Invoices sent to customers show here.",
                        tone = Tone.SUCCESS,
                    )
                    InvoiceFilter.PAID -> MessagePanel(Icons.Filled.CheckCircle, "No paid invoices yet", null)
                    InvoiceFilter.ALL -> MessagePanel(Icons.Filled.CheckCircle, "No invoices", null)
                }
            }
        }
        items(invoices, key = { it.id }) { invoice ->
            InvoiceRow(invoice, onClick = { onOpen(invoice.id) })
        }
    }
}

@Composable
private fun RefreshError(message: String, onRetry: () -> Unit) {
    val (content, container) = TerminalColors.of(Tone.WARNING)
    Card(colors = CardDefaults.cardColors(containerColor = container, contentColor = content)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Try again", color = content) }
        }
    }
}

@Composable
private fun InvoiceRow(invoice: Invoice, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    invoice.customer.displayName.ifBlank { invoice.number },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    Money.format(InvoiceViews.amount(invoice), invoice.currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    listOf(invoice.number, InvoiceViews.dueText(invoice)).filter { it.isNotEmpty() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (invoice.status == "OVERDUE") TerminalColors.of(Tone.DANGER).first
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusBadge(InvoiceViews.badge(invoice))
            }
        }
    }
}
