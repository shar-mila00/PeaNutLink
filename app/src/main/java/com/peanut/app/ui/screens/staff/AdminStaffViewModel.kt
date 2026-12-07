package com.peanut.app.ui.screens.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.ContractRepository
import com.peanut.app.data.repository.LoadRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminStaffViewModel @Inject constructor(
    private val loadRepository: LoadRepository,
    private val contractRepository: ContractRepository
) : ViewModel() {

    private val _staffRequests = MutableStateFlow<List<StaffRequestResponse>>(emptyList())
    val staffRequests: StateFlow<List<StaffRequestResponse>> = _staffRequests.asStateFlow()

    private val _acceptedStaff = MutableStateFlow<List<StaffWithLoadsResponse>>(emptyList())
    val acceptedStaff: StateFlow<List<StaffWithLoadsResponse>> = _acceptedStaff.asStateFlow()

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
            contractRepository.getStaffRequests().onSuccess {
                _staffRequests.value = it
            }

            loadRepository.getAcceptedStaff().onSuccess {
                _acceptedStaff.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun respond(staffRecordId: String, status: MembershipStatus) {
        viewModelScope.launch {
            contractRepository.respondStaffRequest(staffRecordId, status).onSuccess {
                _successMessage.value = "Staff request updated"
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
