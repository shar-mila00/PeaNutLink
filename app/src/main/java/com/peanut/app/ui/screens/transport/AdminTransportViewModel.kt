package com.peanut.app.ui.screens.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.TransportRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminTransportViewModel @Inject constructor(
    private val repository: TransportRepository
) : ViewModel() {

    private val _requests = MutableStateFlow<List<TransportResponse>>(emptyList())
    val requests: StateFlow<List<TransportResponse>> = _requests.asStateFlow()

    private val _drivers = MutableStateFlow<List<User>>(emptyList())
    val drivers: StateFlow<List<User>> = _drivers.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        loadData()
        loadDrivers()
    }

    fun loadData(status: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAdminRequests(status).onSuccess {
                _requests.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    private fun loadDrivers() {
        viewModelScope.launch {
            repository.getAvailableDrivers().onSuccess {
                _drivers.value = it
            }
        }
    }

    fun approve(requestId: String, driverId: String) {
        viewModelScope.launch {
            repository.approveRequest(requestId, driverId).onSuccess {
                _successMessage.value = "Transport request approved and assigned"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun reject(requestId: String) {
        viewModelScope.launch {
            repository.rejectRequest(requestId).onSuccess {
                _successMessage.value = "Transport request rejected"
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
