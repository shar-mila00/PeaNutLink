package com.peanut.app.ui.screens.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.FieldRepository
import com.peanut.app.data.repository.LoadRepository
import com.peanut.app.data.repository.TransportRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StaffLoadsViewModel @Inject constructor(
    private val transportRepository: TransportRepository,
    private val fieldRepository: FieldRepository,
    private val loadRepository: LoadRepository
) : ViewModel() {

    private val _transportRequests = MutableStateFlow<List<TransportResponse>>(emptyList())
    val transportRequests: StateFlow<List<TransportResponse>> = _transportRequests.asStateFlow()

    private val _incomingTransport = MutableStateFlow<List<TransportResponse>>(emptyList())
    val incomingTransport: StateFlow<List<TransportResponse>> = _incomingTransport.asStateFlow()

    private val _myLoads = MutableStateFlow<List<LoadEntryResponse>>(emptyList())
    val myLoads: StateFlow<List<LoadEntryResponse>> = _myLoads.asStateFlow()

    private val _availableFields = MutableStateFlow<List<FieldResponse>>(emptyList())
    val availableFields: StateFlow<List<FieldResponse>> = _availableFields.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            transportRepository.getMyRequests().onSuccess {
                _transportRequests.value = it
            }

            loadRepository.getIncomingTransport().onSuccess {
                _incomingTransport.value = it
            }

            loadRepository.getMyLoads().onSuccess {
                _myLoads.value = it
            }

            fieldRepository.getAvailableFields().onSuccess {
                _availableFields.value = it
            }
            _isLoading.value = false
        }
    }

    fun requestMoreLoad(fieldId: String, loadInfo: String) {
        viewModelScope.launch {
            transportRepository.createRequest(fieldId, loadInfo).onSuccess {
                _successMessage.value = "Load transport request created"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun createLoad(weightKg: Double, moisturePct: Double, grade: String, fieldIds: List<String>, transportRequestId: String?) {
        viewModelScope.launch {
            loadRepository.createLoad(weightKg, moisturePct, grade, fieldIds, transportRequestId).onSuccess {
                _successMessage.value = "Load entry recorded successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
