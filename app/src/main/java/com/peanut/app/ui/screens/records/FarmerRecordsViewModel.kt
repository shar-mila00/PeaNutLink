package com.peanut.app.ui.screens.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.FieldRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FarmerRecordsViewModel @Inject constructor(
    private val repository: FieldRepository
) : ViewModel() {

    private val _fields = MutableStateFlow<List<FieldResponse>>(emptyList())
    val fields: StateFlow<List<FieldResponse>> = _fields.asStateFlow()

    private val _selectedField = MutableStateFlow<FieldResponse?>(null)
    val selectedField: StateFlow<FieldResponse?> = _selectedField.asStateFlow()

    private val _plantingRecords = MutableStateFlow<List<PlantingRecordResponse>>(emptyList())
    val plantingRecords: StateFlow<List<PlantingRecordResponse>> = _plantingRecords.asStateFlow()

    private val _chemicalRecords = MutableStateFlow<List<ChemicalRecordResponse>>(emptyList())
    val chemicalRecords: StateFlow<List<ChemicalRecordResponse>> = _chemicalRecords.asStateFlow()

    private val _waterRecords = MutableStateFlow<List<WaterRecordResponse>>(emptyList())
    val waterRecords: StateFlow<List<WaterRecordResponse>> = _waterRecords.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        loadFields()
    }

    fun loadFields() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getMyFields().onSuccess { fList ->
                _fields.value = fList
                if (fList.isNotEmpty()) {
                    if (_selectedField.value == null || fList.none { it.id == _selectedField.value?.id }) {
                        selectField(fList[0])
                    }
                } else {
                    _selectedField.value = null
                }
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun selectField(field: FieldResponse) {
        _selectedField.value = field
        viewModelScope.launch {
            repository.getPlantingRecords(field.id).onSuccess { _plantingRecords.value = it }
            repository.getChemicalRecords(field.id).onSuccess { _chemicalRecords.value = it }
            repository.getWaterRecords(field.id).onSuccess { _waterRecords.value = it }
        }
    }

    fun addPlanting(drillDate: String, density: Double) {
        val fieldId = _selectedField.value?.id ?: return
        viewModelScope.launch {
            repository.addPlantingRecord(fieldId, PlantingRecordRequest(drillDate, density)).onSuccess {
                _successMessage.value = "Planting record added"
                selectField(_selectedField.value!!)
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun addChemical(product: String, rate: Double, appliedOn: String) {
        val fieldId = _selectedField.value?.id ?: return
        viewModelScope.launch {
            repository.addChemicalRecord(fieldId, ChemicalRecordRequest(product, rate, appliedOn)).onSuccess {
                _successMessage.value = "Chemical record added"
                selectField(_selectedField.value!!)
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }

    fun addWater(source: String, amount: Double, appliedOn: String) {
        val fieldId = _selectedField.value?.id ?: return
        viewModelScope.launch {
            repository.addWaterRecord(fieldId, WaterRecordRequest(source, amount, appliedOn)).onSuccess {
                _successMessage.value = "Water record added"
                selectField(_selectedField.value!!)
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
