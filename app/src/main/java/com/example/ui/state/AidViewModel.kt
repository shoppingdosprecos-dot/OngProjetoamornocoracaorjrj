package com.example.ui.state

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.AccessibilityPreferences
import com.example.data.local.PhotoStorageHelper
import com.example.data.repository.AidRequestRepository
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.UiState
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    val rgFrontPhotoBase64: String = "",
    val amputationTime: String = "",
    val selectedDiaperSize: DiaperSize? = null,
    val prescriptionPhotoBase64: String = "",
    val notes: String = "",
    val isCopyingPhoto: Boolean = false,
    val isSubmitting: Boolean = false,
    val errors: AidFormErrors = AidFormErrors(),
    val submittedRequest: AidRequest? = null,
)

class AidViewModel(
    private val repository: AidRequestRepository,
    private val accessibilityPreferences: AccessibilityPreferences,
    private val currentUserId: String,
    val isAdmin: Boolean,
) : ViewModel() {

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.syncUserProfile()
            }
        }
    }

    val myRequestsState: StateFlow<UiState<List<AidRequest>>> =
        repository.observeMyRequests(currentUserId)
            .map<List<AidRequest>, UiState<List<AidRequest>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user aid requests", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Não foi possível carregar suas solicitações."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val adminRequestsState: StateFlow<UiState<List<AidRequest>>> =
        if (!isAdmin) {
            flowOf<UiState<List<AidRequest>>>(UiState.Success(emptyList()))
        } else {
            repository.observeAllRequestsForAdmin(currentUserId)
                .map<List<AidRequest>, UiState<List<AidRequest>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing admin aid requests", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Não foi possível carregar o painel da ONG."))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = if (isAdmin) UiState.Loading else UiState.Success(emptyList()),
        )

    val largeTextMode: StateFlow<Boolean> = accessibilityPreferences.largeTextMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false,
        )

    private val _formState = MutableStateFlow(AidFormUiState())
    val formState: StateFlow<AidFormUiState> = _formState.asStateFlow()

    fun toggleLargeTextMode() {
        viewModelScope.launch {
            accessibilityPreferences.setLargeTextMode(!largeTextMode.value)
        }
    }

    fun observeRequestById(requestId: String): Flow<UiState<AidRequest?>> =
        repository.observeRequestById(requestId)
            .map<AidRequest?, UiState<AidRequest?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing request detail", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Não foi possível carregar os detalhes."))
            }

    fun startNewForm(aidType: AidType) {
        _formState.value = AidFormUiState(aidType = aidType)
    }

    fun onFullNameChange(value: String) {
        _formState.update {
            it.copy(
                fullName = value.take(120),
                errors = it.errors.copy(fullNameError = null, generalError = null),
            )
        }
    }

    fun onPhoneChange(value: String) {
        _formState.update {
            it.copy(
                phone = value.take(30),
                errors = it.errors.copy(phoneError = null, generalError = null),
            )
        }
    }

    fun onAddressChange(value: String) {
        _formState.update {
            it.copy(
                address = value.take(300),
                errors = it.errors.copy(addressError = null, generalError = null),
            )
        }
    }

    fun onWeightChange(value: String) {
        val sanitized = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(20)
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
                amputationTime = value.take(80),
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
        _formState.update { it.copy(notes = value.take(500)) }
    }

    fun onPhotoPicked(uri: Uri, isRgFront: Boolean) {
        viewModelScope.launch {
            _formState.update { it.copy(isCopyingPhoto = true) }
            val result = repository.encodePickedPhotoToBase64(uri)
            result.onSuccess { encoded ->
                _formState.update { state ->
                    if (isRgFront) {
                        state.copy(
                            rgFrontPhotoBase64 = encoded,
                            isCopyingPhoto = false,
                            errors = state.errors.copy(rgPhotoError = null, generalError = null),
                        )
                    } else {
                        state.copy(
                            prescriptionPhotoBase64 = encoded,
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
        _formState.update { state ->
            if (isRgFront) state.copy(rgFrontPhotoBase64 = "") else state.copy(prescriptionPhotoBase64 = "")
        }
    }

    fun submitForm() {
        val state = _formState.value
        if (state.isSubmitting || state.isCopyingPhoto) return

        val aidType = state.aidType
        val fullNameError = if (state.fullName.trim().length < 3) {
            "Informe o nome completo do beneficiário (mínimo 3 caracteres)."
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

        val rgPhotoError = if (aidType.requiresRgFrontPhoto && state.rgFrontPhotoBase64.isBlank()) {
            "Anexe a foto da frente do RG."
        } else null

        val amputationTimeError = if (aidType.requiresAmputationTime && state.amputationTime.trim().isBlank()) {
            "Informe há quanto tempo ocorreu a amputação."
        } else null

        val diaperSizeError = if (aidType.requiresDiaperSize && state.selectedDiaperSize == null) {
            "Selecione o tamanho da fralda geriátrica."
        } else null

        val prescriptionPhotoError = if (aidType.requiresPrescriptionPhoto && state.prescriptionPhotoBase64.isBlank()) {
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
                rgFrontPhotoBase64 = state.rgFrontPhotoBase64,
                amputationTime = state.amputationTime,
                diaperSize = state.selectedDiaperSize,
                prescriptionPhotoBase64 = state.prescriptionPhotoBase64,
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
                            generalError = err.localizedMessage ?: "Erro ao enviar solicitação para a nuvem. Tente novamente.",
                        ),
                    )
                }
            }
        }
    }

    fun clearSubmittedDialog() {
        _formState.value = AidFormUiState()
    }

    fun advanceRequestStatus(request: AidRequest, onResult: (Boolean) -> Unit = {}) {
        val next = request.status.nextStatus() ?: return
        updateRequestStatus(request.id, next, onResult)
    }

    fun updateRequestStatus(
        requestId: String,
        newStatus: com.example.domain.model.RequestStatus,
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.updateStatus(requestId, newStatus)
            onResult(result.isSuccess)
        }
    }

    fun deleteRequest(requestId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteRequest(requestId)
            onResult(result.isSuccess)
        }
    }

    companion object {
        private const val TAG = "AidViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun provideFactory(
            currentUserId: String,
            isAdmin: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val photoHelper = PhotoStorageHelper(app)
                val repo = AidRequestRepository(db = db, photoStorageHelper = photoHelper)
                val prefs = AccessibilityPreferences(app)
                AidViewModel(
                    repository = repo,
                    accessibilityPreferences = prefs,
                    currentUserId = currentUserId,
                    isAdmin = isAdmin,
                )
            }
        }
    }
}
