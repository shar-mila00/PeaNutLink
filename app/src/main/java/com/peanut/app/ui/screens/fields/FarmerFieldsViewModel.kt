package com.peanut.app.ui.screens.fields

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.FieldRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class FarmerFieldsViewModel @Inject constructor(
    private val repository: FieldRepository
) : ViewModel() {

    private val _fields = MutableStateFlow<List<FieldResponse>>(emptyList())
    val fields: StateFlow<List<FieldResponse>> = _fields.asStateFlow()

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
            repository.getMyFields().onSuccess {
                _fields.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }

            repository.getAvailableFields().onSuccess {
                _availableFields.value = it
            }.onFailure {
                // ignore
            }
            _isLoading.value = false
        }
    }

    fun createField(name: String, area: Double, lat: Double, lon: Double, cultivar: String, photoFile: File?) {
        viewModelScope.launch {
            repository.createField(CreateFieldRequest(name, area, lat, lon, cultivar)).onSuccess { created ->
                if (photoFile != null) {
                    repository.uploadFieldPhoto(created.id, photoFile)
                }
                _successMessage.value = "Field added successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun claimField(fieldId: String) {
        viewModelScope.launch {
            repository.claimField(fieldId).onSuccess {
                _successMessage.value = "Field claimed successfully"
                loadData()
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun toggleActive(fieldId: String, currentActive: Boolean) {
        viewModelScope.launch {
            repository.updateFieldActive(fieldId, !currentActive).onSuccess {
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
