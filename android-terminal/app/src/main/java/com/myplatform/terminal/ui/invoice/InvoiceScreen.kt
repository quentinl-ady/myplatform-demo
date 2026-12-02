package com.myplatform.terminal.ui.invoice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.model.Dates
import com.myplatform.terminal.model.InvoiceViews
import com.myplatform.terminal.model.Money
import com.myplatform.terminal.model.Tone
import com.myplatform.terminal.ui.components.DetailRow
import com.myplatform.terminal.ui.components.LoadingPanel
import com.myplatform.terminal.ui.components.MessagePanel
import com.myplatform.terminal.ui.components.SectionTitle
import com.myplatform.terminal.ui.components.StatusBadge
import com.myplatform.terminal.ui.theme.TerminalColors

@Composable
fun InvoiceScreen(viewModel: InvoiceViewModel, onBack: () -> Unit, onBackToList: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val operation = state.operation) {
        is OperationState.Waiting -> {
            // The terminal is handling the card: leaving wouldn't stop it.
            BackHandler { }
            WaitingScreen(operation, state.invoice)
        }
        is OperationState.Done -> {
            BackHandler(onBack = viewModel::closeResult)
            ResultScreen(
                done = operation,
                onTryAgain = viewModel::tryAgain,
                onViewInvoice = viewModel::closeResult,
                onBackToList = onBackToList,
            )
        }
        else -> InvoiceDetail(state, viewModel, onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceDetail(state: InvoiceUiState, viewModel: InvoiceViewModel, onBack: () -> Unit) {
    val invoice = state.invoice
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(invoice?.number ?: "Invoice") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load, enabled = !state.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
        bottomBar = { if (invoice != null) Actions(invoice, viewModel) },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when {
                invoice == null && state.loading -> LoadingPanel("Loading the invoice…")
                invoice == null -> MessagePanel(
                    icon = Icons.Filled.Warning,
                    title = "Couldn't load the invoice",
                    message = state.error,
                    tone = Tone.WARNING,
                ) {
                    Button(onClick = viewModel::load) { Text("Try again") }
                }
                else -> InvoiceContent(invoice, state.error)
            }
        }
    }

    if (state.operation == OperationState.ConfirmRefund && invoice != null) {
        val amount = Money.format(InvoiceViews.refundableAmount(invoice), invoice.currency)
        AlertDialog(
            onDismissRequest = viewModel::dismissRefund,
            icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
            title = { Text("Refund $amount?") },
            text = {
                Text("${invoice.customer.displayName.ifBlank { "The customer" }} gets $amount back on the card they " +
                    "paid with. This can't be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmRefund,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Refund $amount") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissRefund) { Text("Cancel") } },
        )
    }
}

@Composable
private fun InvoiceContent(invoice: Invoice, error: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (error != null) {
            val (content, container) = TerminalColors.of(Tone.WARNING)
            Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.medium) {
                Text(error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                invoice.customer.displayName.ifBlank { invoice.number },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                Money.format(InvoiceViews.amount(invoice), invoice.currency),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(InvoiceViews.badge(invoice))
                Text(
                    InvoiceViews.dueText(invoice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (invoice.status == "OVERDUE") TerminalColors.of(Tone.DANGER).first
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        DetailCard {
            DetailRow("Invoice", invoice.number)
            invoice.customer.email?.takeIf { it.isNotBlank() }?.let { DetailRow("Email", it) }
            Dates.formatDate(invoice.issueDate).takeIf { it.isNotEmpty() }?.let { DetailRow("Issue date", it) }
            if (InvoiceViews.isOpen(invoice)) {
                Dates.formatDate(invoice.dueDate).takeIf { it.isNotEmpty() }?.let { DetailRow("Due date", it) }
            }
            InvoiceViews.paymentText(invoice)?.let { DetailRow("Payment", it.removePrefix("Paid ")) }
            invoice.pspReference?.takeIf { it.isNotBlank() }?.let { DetailRow("PSP reference", it) }
        }

        InvoiceViews.refundBadge(invoice)?.let { badge -> RefundCard(invoice, badge) }

        if (invoice.lines.isNotEmpty()) {
            DetailCard {
                SectionTitle("Lines", modifier = Modifier.padding(bottom = 4.dp))
                invoice.lines.forEach { line ->
                    Row(modifier = Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.description, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${line.quantity} × ${Money.format(line.unitPrice, invoice.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(Money.format(line.netAmount, invoice.currency), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                DetailRow("Subtotal", Money.format(invoice.subtotal, invoice.currency))
                DetailRow("Tax", Money.format(invoice.taxTotal, invoice.currency))
                DetailRow("Total", Money.format(invoice.total, invoice.currency))
            }
        }

        invoice.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            DetailCard {
                SectionTitle("Notes", modifier = Modifier.padding(bottom = 4.dp))
                Text(notes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RefundCard(invoice: Invoice, badge: com.myplatform.terminal.model.Badge) {
    val refund = invoice.refund
    DetailCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Refund")
            StatusBadge(badge)
        }
        Text(
            InvoiceViews.refundText(invoice),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
        if (refund != null) {
            Dates.formatDateTime(refund.requestedAt).takeIf { it.isNotEmpty() }?.let { DetailRow("Requested", it) }
            refund.terminalId?.takeIf { it.isNotBlank() }?.let { DetailRow("Terminal", it) }
            Dates.formatDateTime(refund.refundedAt).takeIf { it.isNotEmpty() }?.let { DetailRow("Refunded", it) }
            if (refund.status == "FAILED") {
                refund.failureReason?.takeIf { it.isNotBlank() }?.let {
                    DetailRow("Reason", it, valueColor = TerminalColors.of(Tone.DANGER).first)
                }
            }
            refund.pspReference?.takeIf { it.isNotBlank() }?.let { DetailRow("PSP reference", it) }
        }
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { content() }
    }
}

@Composable
private fun Actions(invoice: Invoice, viewModel: InvoiceViewModel) {
    val reason = InvoiceViews.blockedReason(invoice)
    if (!invoice.terminalPayable && !invoice.refundable && reason == null) return
    Surface(tonalElevation = 0.dp, shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (invoice.terminalPayable) {
                Button(
                    onClick = viewModel::collect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) {
                    Text(
                        "Collect ${Money.format(invoice.amountDue, invoice.currency)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (invoice.refundable) {
                OutlinedButton(
                    onClick = viewModel::askRefund,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(
                        "Refund ${Money.format(InvoiceViews.refundableAmount(invoice), invoice.currency)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (reason != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
