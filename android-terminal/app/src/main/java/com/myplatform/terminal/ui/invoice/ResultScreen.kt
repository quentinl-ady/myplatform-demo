package com.myplatform.terminal.ui.invoice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.model.Money
import com.myplatform.terminal.model.Operation
import com.myplatform.terminal.model.ResultKind
import com.myplatform.terminal.model.Tone
import com.myplatform.terminal.ui.components.DetailRow
import com.myplatform.terminal.ui.theme.TerminalColors
import kotlinx.coroutines.delay

/** After this, the customer is probably entering their PIN, or the terminal needs attention. */
private const val SLOW_SECONDS = 45L

@Composable
fun WaitingScreen(waiting: OperationState.Waiting, invoice: Invoice?) {
    var elapsed by remember(waiting.startedAt) { mutableLongStateOf(0L) }
    LaunchedEffect(waiting.startedAt) {
        while (true) {
            elapsed = (System.currentTimeMillis() - waiting.startedAt).coerceAtLeast(0) / 1000
            delay(1_000)
        }
    }
    val refund = waiting.operation == Operation.REFUND
    val amount = Money.format(waiting.amount, invoice?.currency)
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(56.dp))
            Text(
                if (refund) "Refunding $amount" else "Collecting $amount",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            invoice?.let {
                Text(
                    "${it.number} · ${it.customer.displayName}",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                if (refund) "The terminal sends the refund to the card the customer paid with."
                else "The customer follows the instructions on the payment screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
            Text("$elapsed s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (elapsed >= SLOW_SECONDS) {
                Text(
                    if (refund) "Taking longer than usual. Check the payment screen."
                    else "Taking longer than usual: the customer may be entering their PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TerminalColors.of(Tone.WARNING).first,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
fun ResultScreen(
    done: OperationState.Done,
    onTryAgain: () -> Unit,
    onViewInvoice: () -> Unit,
    onBackToList: () -> Unit,
) {
    val view = done.view
    val tone = when (view.kind) {
        ResultKind.SUCCESS -> Tone.SUCCESS
        ResultKind.FAILURE -> Tone.DANGER
        ResultKind.CANCELLED -> Tone.NEUTRAL
        ResultKind.ERROR, ResultKind.UNKNOWN -> Tone.WARNING
    }
    val icon = when (view.kind) {
        ResultKind.SUCCESS -> Icons.Filled.CheckCircle
        ResultKind.FAILURE -> Icons.Filled.Close
        ResultKind.CANCELLED -> Icons.Filled.Info
        ResultKind.ERROR, ResultKind.UNKNOWN -> Icons.Filled.Warning
    }
    val (color, _) = TerminalColors.of(tone)
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(72.dp))
            Text(
                view.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(
                view.message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
            view.warning?.let { warning ->
                val (content, container) = TerminalColors.of(Tone.WARNING)
                Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.medium) {
                    Text(warning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
            if (view.card != null || view.pspReference != null) {
                Column(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                    view.card?.let { DetailRow("Card", it) }
                    view.pspReference?.let { DetailRow("PSP reference", it) }
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    view.kind == ResultKind.SUCCESS -> {
                        Button(onClick = onBackToList, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("Back to invoices", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(onClick = onViewInvoice, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("View invoice")
                        }
                    }
                    view.retry -> {
                        Button(onClick = onTryAgain, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("Try again", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(onClick = onViewInvoice, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Close")
                        }
                    }
                    else -> Button(onClick = onViewInvoice, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Check the invoice", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
