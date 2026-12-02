package com.myplatform.terminal.ui.invoice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.data.InvoiceRepository
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.model.InvoiceViews
import com.myplatform.terminal.model.Money
import com.myplatform.terminal.model.Operation
import com.myplatform.terminal.model.ResultView
import com.myplatform.terminal.model.ResultViews
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface OperationState {
    data object Idle : OperationState

    /** The refund waits for the confirmation of the user. */
    data object ConfirmRefund : OperationState

    /** The terminal handles the payment or the refund: the backend answers once it's done. */
    data class Waiting(val operation: Operation, val amount: Long, val startedAt: Long) : OperationState

    /** @param stale the backend didn't send the invoice back: it's reloaded when the result closes */
    data class Done(val operation: Operation, val view: ResultView, val stale: Boolean) : OperationState
}

data class InvoiceUiState(
    val invoice: Invoice? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val operation: OperationState = OperationState.Idle,
)

class InvoiceViewModel(
    private val repository: InvoiceRepository,
    private val session: TerminalSession,
    private val invoiceId: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceUiState())
    val state: StateFlow<InvoiceUiState> = _state.asStateFlow()
    private var loadJob: Job? = null
    private var operationJob: Job? = null

    init {
        load()
    }

    fun load() {
        if (loadJob?.isActive == true || operationJob?.isActive == true) return
        val terminalId = session.terminalId()
        if (terminalId == null) {
            _state.update { it.copy(error = "The terminal ID is missing. Set it in Settings.") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val invoice = repository.invoice(terminalId, invoiceId)
                _state.update { it.copy(invoice = invoice, loading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun collect() {
        val current = _state.value
        val invoice = current.invoice ?: return
        if (current.operation != OperationState.Idle || !invoice.terminalPayable) return
        start(Operation.PAYMENT, invoice, invoice.amountDue)
    }

    fun askRefund() {
        val current = _state.value
        val invoice = current.invoice ?: return
        if (current.operation != OperationState.Idle || !invoice.refundable) return
        _state.update { it.copy(operation = OperationState.ConfirmRefund) }
    }

    fun dismissRefund() {
        if (_state.value.operation == OperationState.ConfirmRefund) {
            _state.update { it.copy(operation = OperationState.Idle) }
        }
    }

    fun confirmRefund() {
        val current = _state.value
        val invoice = current.invoice ?: return
        if (current.operation != OperationState.ConfirmRefund) return
        start(Operation.REFUND, invoice, InvoiceViews.refundableAmount(invoice))
    }

    /** Back to the invoice from the result. */
    fun closeResult() {
        val done = _state.value.operation as? OperationState.Done ?: return
        _state.update { it.copy(operation = OperationState.Idle) }
        if (done.stale) load()
    }

    /** Sends the same operation again, when nothing was charged or refunded. */
    fun tryAgain() {
        val done = _state.value.operation as? OperationState.Done ?: return
        if (!done.view.retry) return
        _state.update { it.copy(operation = OperationState.Idle) }
        when (done.operation) {
            Operation.PAYMENT -> collect()
            Operation.REFUND -> askRefund()
        }
    }

    private fun start(operation: Operation, invoice: Invoice, amount: Long) {
        val terminalId = session.terminalId() ?: return
        loadJob?.cancel()
        _state.update {
            it.copy(loading = false, error = null, operation = OperationState.Waiting(operation, amount, clock()))
        }
        operationJob = viewModelScope.launch {
            val amountText = Money.format(amount, invoice.currency)
            val done = try {
                val result = when (operation) {
                    Operation.PAYMENT -> repository.pay(terminalId, invoice.id)
                    Operation.REFUND -> repository.refund(terminalId, invoice.id)
                }
                result.invoice?.let { updated -> _state.update { it.copy(invoice = updated) } }
                OperationState.Done(
                    operation, ResultViews.of(operation, result, amountText, invoice.number), stale = result.invoice == null,
                )
            } catch (e: ApiException) {
                OperationState.Done(operation, ResultViews.of(operation, e), stale = true)
            }
            _state.update { it.copy(operation = done) }
        }
    }
}
