package com.peanut.app.ui.screens.contracts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.ContractRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FarmerContractsViewModel @Inject constructor(
    private val repository: ContractRepository
) : ViewModel() {

    private val _contracts = MutableStateFlow<List<FarmerContractResponse>>(emptyList())
    val contracts: StateFlow<List<FarmerContractResponse>> = _contracts.asStateFlow()

    private val _availableContracts = MutableStateFlow<List<ContractWithAdminResponse>>(emptyList())
    val availableContracts: StateFlow<List<ContractWithAdminResponse>> = _availableContracts.asStateFlow()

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
            repository.getFarmerContracts().onSuccess {
                _contracts.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }

            repository.getAvailableContracts().onSuccess {
                _availableContracts.value = it
            }.onFailure {
                // ignore or log
            }
            _isLoading.value = false
        }
    }

    fun respond(contractFarmerId: String, status: MembershipStatus) {
        viewModelScope.launch {
            repository.respondContractFarmer(contractFarmerId, status).onSuccess {
                _successMessage.value = "Response submitted"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun requestRenewal(contractFarmerId: String) {
        viewModelScope.launch {
            repository.requestRenewal(contractFarmerId).onSuccess {
                _successMessage.value = "Renewal requested successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun requestJoin(contractId: String) {
        viewModelScope.launch {
            repository.requestJoinContract(contractId).onSuccess {
                _successMessage.value = "Join request sent successfully"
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
