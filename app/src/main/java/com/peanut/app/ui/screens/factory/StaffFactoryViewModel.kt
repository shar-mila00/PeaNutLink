package com.peanut.app.ui.screens.factory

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
class StaffFactoryViewModel @Inject constructor(
    private val repository: ContractRepository
) : ViewModel() {

    private val _myFactory = MutableStateFlow<FactoryInfoResponse?>(null)
    val myFactory: StateFlow<FactoryInfoResponse?> = _myFactory.asStateFlow()

    private val _factories = MutableStateFlow<List<FactoryAdminResponse>>(emptyList())
    val factories: StateFlow<List<FactoryAdminResponse>> = _factories.asStateFlow()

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
            repository.getMyFactory().onSuccess {
                _myFactory.value = it
            }.onFailure {
                _myFactory.value = null
            }

            repository.getFactories().onSuccess {
                _factories.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun requestJoin(adminId: String) {
        viewModelScope.launch {
            repository.requestJoinFactory(adminId).onSuccess {
                _successMessage.value = "Join request sent to factory admin"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun leaveFactory() {
        viewModelScope.launch {
            repository.leaveFactory().onSuccess {
                _successMessage.value = "Left factory successfully"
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
