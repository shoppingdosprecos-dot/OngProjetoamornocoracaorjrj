package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AccessibilityPreferences
import com.example.data.local.AppDatabase
import com.example.data.local.PhotoStorageHelper
import com.example.data.repository.AidRequestRepository
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.RequestStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AidFormErrors(
    val fullNameError: String? = null,
    val phoneError: String? = null,
    val addressError: String? = null,
    val weightError: String? = null,
    val rgPhotoError: String? = null,
    val amputationTimeError: String? = null,
    val diaperSizeError: String? = null,
    val prescriptionPhotoError: String? = null,
    val generalError: String? = null,
)

data class AidFormUiState(
    val aidType: AidType = AidType.CADEIRA_RODAS,
    val fullName: String = "",
    val phone: String = "",
    val address: String = "",
    val weightKg: String = "",
    val rgFrontPhotoPath: String = "",
    val amputationTime: String = "",
    val selectedDiaperSize: DiaperSize? = null,
    val prescriptionPhotoPath: String = "",
    val notes: String = "",
    val isCopyingPhoto: Boolean = false,
    val isSubmitting: Boolean = false,
    val errors: AidFormErrors = AidFormErrors(),
    val submittedRequest: AidRequest? = null,
)

class AidViewModel(
    private val repository: AidRequestRepository,
    private val accessibilityPreferences: AccessibilityPreferences,
) : ViewModel() {

    val requests: StateFlow<List<AidRequest>> = repository.observeAllRequests()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val largeTextMode: StateFlow<Boolean> = accessibilityPreferences.largeTextMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false,
        )

    private val _formState = MutableStateFlow(AidFormUiState())
    val formState: StateFlow<AidFormUiState> = _formState.asStateFlow()

    fun toggleLargeTextMode() {
        viewModelScope.launch {
            accessibilityPreferences.setLargeTextMode(!largeTextMode.value)
        }
    }

    fun observeRequestById(id: Long): Flow<AidRequest?> = repository.observeRequestById(id)

    fun startNewForm(aidType: AidType) {
        val current = _formState.value
        // Clean up any unsaved temp photo if switching forms without submitting
        if (current.submittedRequest == null) {
            viewModelScope.launch {
                if (current.rgFrontPhotoPath.isNotBlank()) repository.deleteUnusedPhoto(current.rgFrontPhotoPath)
                if (current.prescriptionPhotoPath.isNotBlank()) repository.deleteUnusedPhoto(current.prescriptionPhotoPath)
            }
        }
        _formState.value = AidFormUiState(aidType = aidType)
    }

    fun onFullNameChange(value: String) {
        _formState.update {
            it.copy(
                fullName = value,
                errors = it.errors.copy(fullNameError = null, generalError = null),
            )
        }
    }

    fun onPhoneChange(value: String) {
        _formState.update {
            it.copy(
                phone = value,
                errors = it.errors.copy(phoneError = null, generalError = null),
            )
        }
    }

    fun onAddressChange(value: String) {
        _formState.update {
            it.copy(
                address = value,
                errors = it.errors.copy(addressError = null, generalError = null),
            )
        }
    }

    fun onWeightChange(value: String) {
        val sanitized = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
        _formState.update {
            it.copy(
                weightKg = sanitized,
                errors = it.errors.copy(weightError = null, generalError = null),
            )
        }
    }

    fun onAmputationTimeChange(value: String) {
        _formState.update {
            it.copy(
                amputationTime = value,
                errors = it.errors.copy(amputationTimeError = null, generalError = null),
            )
        }
    }

    fun onDiaperSizeSelect(size: DiaperSize) {
        _formState.update {
            it.copy(
                selectedDiaperSize = size,
                errors = it.errors.copy(diaperSizeError = null, generalError = null),
            )
        }
    }

    fun onNotesChange(value: String) {
        _formState.update { it.copy(notes = value) }
    }

    fun onPhotoPicked(uri: Uri, isRgFront: Boolean) {
        viewModelScope.launch {
            _formState.update { it.copy(isCopyingPhoto = true) }
            val previousPath = if (isRgFront) _formState.value.rgFrontPhotoPath else _formState.value.prescriptionPhotoPath
            val prefix = if (isRgFront) "rg_frente" else "receita"
            val result = repository.persistPickedPhoto(uri, prefix)
            result.onSuccess { newPath ->
                if (previousPath.isNotBlank()) {
                    repository.deleteUnusedPhoto(previousPath)
                }
                _formState.update { state ->
                    if (isRgFront) {
                        state.copy(
                            rgFrontPhotoPath = newPath,
                            isCopyingPhoto = false,
                            errors = state.errors.copy(rgPhotoError = null, generalError = null),
                        )
                    } else {
                        state.copy(
                            prescriptionPhotoPath = newPath,
                            isCopyingPhoto = false,
                            errors = state.errors.copy(prescriptionPhotoError = null, generalError = null),
                        )
                    }
                }
            }.onFailure { error ->
                _formState.update { state ->
                    state.copy(
                        isCopyingPhoto = false,
                        errors = state.errors.copy(
                            generalError = error.localizedMessage ?: "Não foi possível carregar a imagem.",
                        ),
                    )
                }
            }
        }
    }

    fun onPhotoRemoved(isRgFront: Boolean) {
        viewModelScope.launch {
            val currentPath = if (isRgFront) _formState.value.rgFrontPhotoPath else _formState.value.prescriptionPhotoPath
            if (currentPath.isNotBlank()) {
                repository.deleteUnusedPhoto(currentPath)
            }
            _formState.update { state ->
                if (isRgFront) state.copy(rgFrontPhotoPath = "") else state.copy(prescriptionPhotoPath = "")
            }
        }
    }

    fun submitForm() {
        val state = _formState.value
        if (state.isSubmitting || state.isCopyingPhoto) return

        val aidType = state.aidType
        val fullNameError = if (state.fullName.trim().length < 3) {
            "Informe o nome completo do beneficiário."
        } else null

        val digitsOnlyPhone = state.phone.filter { it.isDigit() }
        val phoneError = if (aidType.requiresPhone && digitsOnlyPhone.length < 8) {
            "Informe um telefone ou WhatsApp válido com DDD."
        } else null

        val addressError = if (aidType.requiresAddress && state.address.trim().length < 6) {
            "Informe o endereço completo (rua, número, bairro e cidade)."
        } else null

        val parsedWeight = state.weightKg.replace(',', '.').toDoubleOrNull()
        val weightError = if (aidType.requiresWeight && (parsedWeight == null || parsedWeight <= 0.0 || parsedWeight > 350.0)) {
            "Informe o peso aproximado em kg (ex: 68)."
        } else null

        val rgPhotoError = if (aidType.requiresRgFrontPhoto && state.rgFrontPhotoPath.isBlank()) {
            "Anexe a foto da frente do RG."
        } else null

        val amputationTimeError = if (aidType.requiresAmputationTime && state.amputationTime.trim().isBlank()) {
            "Informe há quanto tempo ocorreu a amputação."
        } else null

        val diaperSizeError = if (aidType.requiresDiaperSize && state.selectedDiaperSize == null) {
            "Selecione o tamanho da fralda geriátrica."
        } else null

        val prescriptionPhotoError = if (aidType.requiresPrescriptionPhoto && state.prescriptionPhotoPath.isBlank()) {
            "Anexe a foto da receita médica atualizada."
        } else null

        val errors = AidFormErrors(
            fullNameError = fullNameError,
            phoneError = phoneError,
            addressError = addressError,
            weightError = weightError,
            rgPhotoError = rgPhotoError,
            amputationTimeError = amputationTimeError,
            diaperSizeError = diaperSizeError,
            prescriptionPhotoError = prescriptionPhotoError,
        )

        val hasErrors = listOfNotNull(
            fullNameError,
            phoneError,
            addressError,
            weightError,
            rgPhotoError,
            amputationTimeError,
            diaperSizeError,
            prescriptionPhotoError,
        ).isNotEmpty()

        if (hasErrors) {
            _formState.update {
                it.copy(
                    errors = errors.copy(
                        generalError = "Verifique os campos obrigatórios destacados acima.",
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, errors = AidFormErrors()) }
            val result = repository.submitRequest(
                aidType = aidType,
                fullName = state.fullName,
                phone = state.phone,
                address = state.address,
                weightKg = state.weightKg,
                rgFrontPhotoPath = state.rgFrontPhotoPath,
                amputationTime = state.amputationTime,
                diaperSize = state.selectedDiaperSize,
                prescriptionPhotoPath = state.prescriptionPhotoPath,
                notes = state.notes,
            )
            result.onSuccess { created ->
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        submittedRequest = created,
                    )
                }
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        errors = AidFormErrors(
                            generalError = err.localizedMessage ?: "Erro ao salvar solicitação. Tente novamente.",
                        ),
                    )
                }
            }
        }
    }

    fun clearSubmittedDialog() {
        _formState.value = AidFormUiState()
    }

    fun advanceRequestStatus(request: AidRequest) {
        val next = request.status.nextStatus() ?: return
        viewModelScope.launch {
            repository.updateStatus(request.id, next)
        }
    }

    fun deleteRequest(id: Long) {
        viewModelScope.launch {
            repository.deleteRequest(id)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.getInstance(app)
                val photoHelper = PhotoStorageHelper(app)
                val repo = AidRequestRepository(db.aidRequestDao(), photoHelper)
                val prefs = AccessibilityPreferences(app)
                AidViewModel(repo, prefs)
            }
        }
    }
}
