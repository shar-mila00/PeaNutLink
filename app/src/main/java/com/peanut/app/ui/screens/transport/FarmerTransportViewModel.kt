package com.peanut.app.ui.screens.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.FieldRepository
import com.peanut.app.data.repository.TransportRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FarmerTransportViewModel @Inject constructor(
    private val transportRepository: TransportRepository,
    private val fieldRepository: FieldRepository
) : ViewModel() {

    private val _requests = MutableStateFlow<List<TransportResponse>>(emptyList())
    val requests: StateFlow<List<TransportResponse>> = _requests.asStateFlow()

    private val _fields = MutableStateFlow<List<FieldResponse>>(emptyList())
    val fields: StateFlow<List<FieldResponse>> = _fields.asStateFlow()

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
                _requests.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }

            fieldRepository.getMyFields().onSuccess {
                _fields.value = it
            }
            _isLoading.value = false
        }
    }

    fun createRequest(fieldId: String, loadInfo: String) {
        viewModelScope.launch {
            transportRepository.createRequest(fieldId, loadInfo).onSuccess {
                _successMessage.value = "Transport request submitted"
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
