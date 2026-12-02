package com.myplatform.terminal.ui.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.data.InvoiceRepository
import com.myplatform.terminal.data.TerminalContext
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.model.InvoiceFilter
import com.myplatform.terminal.model.InvoiceViews
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InvoicesUiState(
    val context: TerminalContext? = null,
    val invoices: List<Invoice> = emptyList(),
    val filter: InvoiceFilter = InvoiceFilter.TO_COLLECT,
    /** The invoices were loaded once: a failed refresh keeps them. */
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
) {
    val visible: List<Invoice> get() = InvoiceViews.filter(invoices, filter)

    fun count(filter: InvoiceFilter): Int = InvoiceViews.filter(invoices, filter).size
}

class InvoicesViewModel(
    private val repository: InvoiceRepository,
    private val session: TerminalSession,
) : ViewModel() {

    private val _state = MutableStateFlow(InvoicesUiState(context = session.context.value))
    val state: StateFlow<InvoicesUiState> = _state.asStateFlow()
    private var job: Job? = null

    // init already loads the list, so the screen's first resume must not load it a second time.
    private var resumedOnce = false

    init {
        refresh()
    }

    fun onResume() {
        if (resumedOnce) refresh() else resumedOnce = true
    }

    fun refresh() {
        if (job?.isActive == true) return
        val terminalId = session.terminalId()
        if (terminalId == null) {
            _state.update { it.copy(error = "The terminal ID is missing. Set it in Settings.") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val context = session.context.value ?: repository.context(terminalId).also(session::start)
                val invoices = repository.invoices(terminalId)
                _state.update { it.copy(context = context, invoices = invoices, loaded = true, loading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun select(filter: InvoiceFilter) {
        _state.update { it.copy(filter = filter) }
    }
}
