package com.peanut.app.ui.screens.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.PaymentRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FarmerPaymentViewModel @Inject constructor(
    private val repository: PaymentRepository
) : ViewModel() {

    private val _payments = MutableStateFlow<List<PaymentResponse>>(emptyList())
    val payments: StateFlow<List<PaymentResponse>> = _payments.asStateFlow()

    private val _moneyRequests = MutableStateFlow<List<MoneyRequestResponse>>(emptyList())
    val moneyRequests: StateFlow<List<MoneyRequestResponse>> = _moneyRequests.asStateFlow()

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
            repository.getMyPayments().onSuccess {
                _payments.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }

            repository.getMyMoneyRequests().onSuccess {
                _moneyRequests.value = it
            }
            _isLoading.value = false
        }
    }

    fun requestMoney(purpose: String, amount: Double) {
        viewModelScope.launch {
            repository.createMoneyRequest(purpose, amount).onSuccess {
                _successMessage.value = "Money request submitted successfully"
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
