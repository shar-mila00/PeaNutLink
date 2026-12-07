package com.peanut.app.ui.screens.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.ContractRepository
import com.peanut.app.data.repository.LoadRepository
import com.peanut.app.data.repository.PaymentRepository
import com.peanut.app.data.repository.TransportRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminPaymentsViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
    private val transportRepository: TransportRepository,
    private val loadRepository: LoadRepository,
    private val contractRepository: ContractRepository
) : ViewModel() {

    private val _payments = MutableStateFlow<List<PaymentResponse>>(emptyList())
    val payments: StateFlow<List<PaymentResponse>> = _payments.asStateFlow()

    private val _moneyRequests = MutableStateFlow<List<MoneyRequestResponse>>(emptyList())
    val moneyRequests: StateFlow<List<MoneyRequestResponse>> = _moneyRequests.asStateFlow()

    private val _farmers = MutableStateFlow<List<User>>(emptyList())
    val farmers: StateFlow<List<User>> = _farmers.asStateFlow()

    private val _staffList = MutableStateFlow<List<StaffWithLoadsResponse>>(emptyList())
    val staffList: StateFlow<List<StaffWithLoadsResponse>> = _staffList.asStateFlow()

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
    }

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            paymentRepository.getAdminPayments().onSuccess {
                _payments.value = it
            }

            paymentRepository.getAdminMoneyRequests().onSuccess {
                _moneyRequests.value = it
            }

            transportRepository.getAvailableDrivers().onSuccess {
                _drivers.value = it
            }

            loadRepository.getAcceptedStaff().onSuccess {
                _staffList.value = it
            }

            contractRepository.getAdminContracts().onSuccess { cList ->
                val allFarmers = mutableListOf<User>()
                for (c in cList) {
                    contractRepository.getContractFarmers(c.id).onSuccess { cfList ->
                        allFarmers.addAll(cfList.map { it.farmer })
                    }
                }
                _farmers.value = allFarmers.distinctBy { it.id }
            }

            _isLoading.value = false
        }
    }

    fun createPayment(recipientId: String, amount: Double, note: String) {
        viewModelScope.launch {
            paymentRepository.createPayment(recipientId, amount, note).onSuccess {
                _successMessage.value = "Payment created successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun updatePaymentStatus(id: String, status: PaymentStatus) {
        viewModelScope.launch {
            paymentRepository.updatePaymentStatus(id, status).onSuccess {
                _successMessage.value = "Payment status updated"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun updateMoneyRequest(id: String, status: MoneyRequestStatus) {
        viewModelScope.launch {
            paymentRepository.updateMoneyRequestStatus(id, status).onSuccess {
                _successMessage.value = "Money request updated"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun rateUser(targetUserId: String, stars: Int) {
        viewModelScope.launch {
            paymentRepository.rateUser(targetUserId, stars).onSuccess {
                _successMessage.value = "Rating submitted successfully ($stars stars)"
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
