package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AidRequest
import com.example.domain.model.DiaperSize
import com.example.ui.components.PhotoPickerUploadCard
import com.example.ui.components.shareProtocolSummary
import com.example.ui.state.AidFormUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestFormScreen(
    formState: AidFormUiState,
    onFullNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onAmputationTimeChange: (String) -> Unit,
    onDiaperSizeSelect: (DiaperSize) -> Unit,
    onNotesChange: (String) -> Unit,
    onPhotoPicked: (android.net.Uri, Boolean) -> Unit,
    onPhotoRemoved: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onDismissSuccessToRequests: (AidRequest) -> Unit,
    onDismissSuccessToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val aidType = formState.aidType
    val errors = formState.errors
    val context = LocalContext.current

    if (formState.submittedRequest != null) {
        val created = formState.submittedRequest
        AlertDialog(
            onDismissRequest = { onDismissSuccessToRequests(created) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(44.dp),
                )
            },
            title = {
                Text(
                    text = "Solicitação Registrada!",
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Seu pedido de ${created.aidType.title} foi salvo com sucesso para ${created.fullName}.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "PROTOCOLO DE ATENDIMENTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = created.protocolCode,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "Você pode acompanhar este pedido em \"Meus Pedidos\" ou enviar o resumo diretamente para nossa equipe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDismissSuccessToRequests(created) },
                    modifier = Modifier.testTag("dialog_view_requests_button"),
                ) {
                    Text("Acompanhar Pedido")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { shareProtocolSummary(context, created) },
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enviar")
                    }
                    TextButton(onClick = onDismissSuccessToHome) {
                        Text("Início")
                    }
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Selected category summary header
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = aidType.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = aidType.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Campos necessários: ${aidType.requiredDocsSummary.joinToString(", ")}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        )
                    }
                }
            }

            // 1. Nome completo (All categories)
            OutlinedTextField(
                value = formState.fullName,
                onValueChange = onFullNameChange,
                label = { Text("Nome completo *") },
                placeholder = { Text("Ex: Maria Aparecida da Silva") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                isError = errors.fullNameError != null,
                supportingText = errors.fullNameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_full_name"),
            )

            // 2. Endereço completo (Mobility/Bed, Diapers, Medications)
            if (aidType.requiresAddress) {
                OutlinedTextField(
                    value = formState.address,
                    onValueChange = onAddressChange,
                    label = { Text("Endereço completo *") },
                    placeholder = { Text("Rua, número, complemento, bairro e cidade") },
                    leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                    isError = errors.addressError != null,
                    supportingText = errors.addressError?.let { msg -> { Text(msg) } },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_address"),
                )
            }

            // 3. Telefone (Required on Mobility/Bed, Prosthesis, Diapers; optional helper on Medications)
            OutlinedTextField(
                value = formState.phone,
                onValueChange = onPhoneChange,
                label = {
                    Text(
                        if (aidType.requiresPhone) "Telefone / WhatsApp *" else "Telefone / WhatsApp (opcional)"
                    )
                },
                placeholder = { Text("(11) 99999-9999") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                isError = errors.phoneError != null,
                supportingText = errors.phoneError?.let { msg -> { Text(msg) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_phone"),
            )

            // 4. Peso da pessoa (Mobility & Hospital Bed)
            if (aidType.requiresWeight) {
                OutlinedTextField(
                    value = formState.weightKg,
                    onValueChange = onWeightChange,
                    label = { Text("Peso da pessoa (kg) *") },
                    placeholder = { Text("Ex: 68") },
                    leadingIcon = { Icon(Icons.Rounded.MonitorWeight, contentDescription = null) },
                    suffix = { Text("kg") },
                    isError = errors.weightError != null,
                    supportingText = (errors.weightError ?: "Importante para indicar a capacidade e o modelo ideais.").let { msg ->
                        { Text(msg) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_weight"),
                )
            }

            // 5. Tempo de amputação (Prótese de Perna sob Medida)
            if (aidType.requiresAmputationTime) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = formState.amputationTime,
                        onValueChange = onAmputationTimeChange,
                        label = { Text("Tempo de amputação *") },
                        placeholder = { Text("Ex: 1 ano e 3 meses") },
                        leadingIcon = { Icon(Icons.Rounded.AccessTime, contentDescription = null) },
                        isError = errors.amputationTimeError != null,
                        supportingText = errors.amputationTimeError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_amputation_time"),
                    )
                    Text(
                        text = "Sugestões rápidas:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val quickDurations = listOf(
                        "Menos de 6 meses",
                        "6 meses a 1 ano",
                        "1 a 3 anos",
                        "Mais de 3 anos",
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickDurations.forEach { suggestion ->
                            FilterChip(
                                selected = formState.amputationTime == suggestion,
                                onClick = { onAmputationTimeChange(suggestion) },
                                label = { Text(suggestion) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                }
            }

            // 6. Tamanho da fralda (Fraldas Geriátricas)
            if (aidType.requiresDiaperSize) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tamanho da fralda geriátrica *",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiaperSize.entries.forEach { size ->
                            val selected = formState.selectedDiaperSize == size
                            Surface(
                                onClick = { onDiaperSizeSelect(size) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.secondary
                                    } else if (errors.diaperSizeError != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("diaper_size_${size.code}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = size.code,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onSecondary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = size.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Referência: ${size.weightHint}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = errors.diaperSizeError != null) {
                        Text(
                            text = errors.diaperSizeError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // 7. Foto do RG (frente) (Mobility & Hospital Bed)
            if (aidType.requiresRgFrontPhoto) {
                PhotoPickerUploadCard(
                    title = "Foto do RG (frente) *",
                    helperText = "Anexe uma foto nítida da frente do documento de identidade do beneficiário.",
                    photoBase64 = formState.rgFrontPhotoBase64,
                    isLoading = formState.isCopyingPhoto,
                    errorText = errors.rgPhotoError,
                    onImagePicked = { uri -> onPhotoPicked(uri, true) },
                    onRemovePhoto = { onPhotoRemoved(true) },
                )
            }

            // 8. Foto da receita atualizada (Medicações)
            if (aidType.requiresPrescriptionPhoto) {
                PhotoPickerUploadCard(
                    title = "Foto da receita atualizada *",
                    helperText = "Envie uma foto legível da receita médica atualizada com nome do medicamento e carimbo.",
                    photoBase64 = formState.prescriptionPhotoBase64,
                    isLoading = formState.isCopyingPhoto,
                    errorText = errors.prescriptionPhotoError,
                    onImagePicked = { uri -> onPhotoPicked(uri, false) },
                    onRemovePhoto = { onPhotoRemoved(false) },
                )
            }

            // 9. Observações opcionais
            OutlinedTextField(
                value = formState.notes,
                onValueChange = onNotesChange,
                label = { Text("Observações adicionais (opcional)") },
                placeholder = {
                    Text(
                        when {
                            aidType.requiresAmputationTime -> "Ex: Perna direita/esquerda, altura do corte, urgência..."
                            aidType.requiresPrescriptionPhoto -> "Ex: Nome da medicação, dosagem ou ponto de referência..."
                            else -> "Ex: Ponto de referência para entrega, melhor horário ou urgência..."
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_notes"),
            )

            AnimatedVisibility(visible = errors.generalError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = errors.generalError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Button(
                onClick = onSubmit,
                enabled = !formState.isSubmitting && !formState.isCopyingPhoto,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("submit_request_button"),
            ) {
                if (formState.isSubmitting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Enviando solicitação...")
                } else {
                    Text(
                        text = "Enviar Solicitação de Ajuda",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
