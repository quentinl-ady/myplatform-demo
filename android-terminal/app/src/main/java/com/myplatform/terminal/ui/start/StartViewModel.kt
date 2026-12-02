package com.myplatform.terminal.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.AppSettings
import com.myplatform.terminal.data.InvoiceRepository
import com.myplatform.terminal.data.TerminalContext
import com.myplatform.terminal.data.TerminalSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StartUiState(
    val terminalId: String? = null,
    val backendUrl: String = "",
    val loading: Boolean = false,
    /** The device reports no terminal ID, and none is set in Settings. */
    val missingId: Boolean = false,
    val error: String? = null,
    /** The store of the terminal: the invoices can open. */
    val context: TerminalContext? = null,
)

/** Asks the backend which store the terminal is assigned to. */
class StartViewModel(
    private val repository: InvoiceRepository,
    private val session: TerminalSession,
    private val settings: AppSettings,
) : ViewModel() {

    private val _state = MutableStateFlow(StartUiState())
    val state: StateFlow<StartUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        identify()
    }

    fun identify() {
        if (job?.isActive == true) return
        val terminalId = session.terminalId()
        val backendUrl = settings.backendUrl
        if (terminalId == null) {
            _state.value = StartUiState(backendUrl = backendUrl, missingId = true)
            return
        }
        _state.value = StartUiState(terminalId = terminalId, backendUrl = backendUrl, loading = true)
        job = viewModelScope.launch {
            try {
                val context = repository.context(terminalId)
                session.start(context)
                _state.update { it.copy(loading = false, context = context) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }
}
