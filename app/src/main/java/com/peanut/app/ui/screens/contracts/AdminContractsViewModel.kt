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
class AdminContractsViewModel @Inject constructor(
    private val repository: ContractRepository
) : ViewModel() {

    private val _contracts = MutableStateFlow<List<ContractResponse>>(emptyList())
    val contracts: StateFlow<List<ContractResponse>> = _contracts.asStateFlow()

    private val _selectedContractFarmers = MutableStateFlow<List<FarmerContractFarmerResponse>>(emptyList())
    val selectedContractFarmers: StateFlow<List<FarmerContractFarmerResponse>> = _selectedContractFarmers.asStateFlow()

    private val _availableFarmers = MutableStateFlow<List<User>>(emptyList())
    val availableFarmers: StateFlow<List<User>> = _availableFarmers.asStateFlow()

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
            repository.getAdminContracts().onSuccess {
                _contracts.value = it
                // Also aggregate join requests and renewals across all contracts
                val allFarmers = mutableListOf<FarmerContractFarmerResponse>()
                for (c in it) {
                    repository.getContractFarmers(c.id).onSuccess { farmers ->
                        allFarmers.addAll(farmers)
                    }
                }
                _selectedContractFarmers.value = allFarmers
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun createContract(name: String, description: String, startDate: String, endDate: String) {
        viewModelScope.launch {
            repository.createContract(CreateContractRequest(name, description, startDate, endDate)).onSuccess {
                _successMessage.value = "Contract created successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun loadContractFarmers(contractId: String) {
        viewModelScope.launch {
            repository.getContractFarmers(contractId).onSuccess {
                _selectedContractFarmers.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun loadAvailableFarmers(contractId: String) {
        viewModelScope.launch {
            repository.getAvailableFarmers(contractId).onSuccess {
                _availableFarmers.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun inviteFarmers(contractId: String, farmerIds: List<String>) {
        viewModelScope.launch {
            repository.inviteFarmers(contractId, InviteFarmersRequest(farmerIds)).onSuccess {
                _successMessage.value = "Farmers invited successfully"
                loadContractFarmers(contractId)
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun respondJoinRequest(contractFarmerId: String, status: MembershipStatus, contractIdForRefresh: String) {
        viewModelScope.launch {
            repository.respondContractFarmer(contractFarmerId, status).onSuccess {
                _successMessage.value = "Join request updated"
                loadContractFarmers(contractIdForRefresh)
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun approveRenewal(contractFarmerId: String, newEndDate: String, contractIdForRefresh: String) {
        viewModelScope.launch {
            repository.approveRenewal(contractFarmerId, newEndDate).onSuccess {
                _successMessage.value = "Renewal approved successfully"
                loadContractFarmers(contractIdForRefresh)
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
