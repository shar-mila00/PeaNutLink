package com.peanut.app.ui.screens.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.TransportRepository
import com.peanut.app.domain.models.TransportResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DriverTransportViewModel @Inject constructor(
    private val repository: TransportRepository
) : ViewModel() {

    private val _requests = MutableStateFlow<List<TransportResponse>>(emptyList())
    val requests: StateFlow<List<TransportResponse>> = _requests.asStateFlow()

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
            repository.getDriverRequests().onSuccess {
                _requests.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun accept(id: String) {
        viewModelScope.launch {
            repository.acceptRequest(id).onSuccess {
                _successMessage.value = "Transport accepted (Incoming)"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun decline(id: String) {
        viewModelScope.launch {
            repository.declineRequest(id).onSuccess {
                _successMessage.value = "Transport declined"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun complete(id: String) {
        viewModelScope.launch {
            repository.completeRequest(id).onSuccess {
                _successMessage.value = "Transport delivery completed"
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
