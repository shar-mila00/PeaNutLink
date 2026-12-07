package com.peanut.app.ui.screens.farmers

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.ContractRepository
import com.peanut.app.data.repository.FieldRepository
import com.peanut.app.data.repository.LoadRepository
import com.peanut.app.data.repository.NotificationRepository
import com.peanut.app.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AdminFarmersViewModel @Inject constructor(
    private val contractRepository: ContractRepository,
    private val fieldRepository: FieldRepository,
    private val loadRepository: LoadRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _contracts = MutableStateFlow<List<ContractResponse>>(emptyList())
    val contracts: StateFlow<List<ContractResponse>> = _contracts.asStateFlow()

    private val _selectedContract = MutableStateFlow<ContractResponse?>(null)
    val selectedContract: StateFlow<ContractResponse?> = _selectedContract.asStateFlow()

    private val _farmerRecords = MutableStateFlow<List<ContractFarmerRecordsResponse>>(emptyList())
    val farmerRecords: StateFlow<List<ContractFarmerRecordsResponse>> = _farmerRecords.asStateFlow()

    private val _adminLoads = MutableStateFlow<List<LoadEntryResponse>>(emptyList())
    val adminLoads: StateFlow<List<LoadEntryResponse>> = _adminLoads.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        loadContracts()
    }

    fun loadContracts() {
        viewModelScope.launch {
            _isLoading.value = true
            contractRepository.getAdminContracts().onSuccess { cList ->
                _contracts.value = cList
                if (cList.isNotEmpty() && _selectedContract.value == null) {
                    selectContract(cList[0])
                }
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun selectContract(contract: ContractResponse) {
        _selectedContract.value = contract
        viewModelScope.launch {
            _isLoading.value = true
            fieldRepository.getContractFarmerRecords(contract.id).onSuccess {
                _farmerRecords.value = it
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }

            loadRepository.getAdminLoads().onSuccess {
                _adminLoads.value = it
            }
            _isLoading.value = false
        }
    }

    fun generateReport(context: Context, contractId: String, contractName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            notificationRepository.downloadContractReportCsv(contractId).onSuccess { body ->
                try {
                    val file = File(context.cacheDir, "contract_${contractName.replace(" ", "_")}_report.csv")
                    file.outputStream().use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share CSV Report"))
                    _successMessage.value = "CSV report generated successfully"
                } catch (e: Exception) {
                    _errorMessage.value = e.localizedMessage
                }
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
            _isLoading.value = false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
