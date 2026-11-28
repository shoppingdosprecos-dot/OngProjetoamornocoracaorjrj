package com.example.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.AssistWalker
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.ui.graphics.vector.ImageVector

enum class AidCategoryGroup(val label: String) {
    ALL("Todos"),
    MOBILITY("Mobilidade e Leito"),
    PROSTHESIS("Prótese Sob Medida"),
    HYGIENE("Fraldas Geriátricas"),
    MEDICATION("Medicações"),
}

enum class AidType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val group: AidCategoryGroup,
    val icon: ImageVector,
    val requiresAddress: Boolean,
    val requiresPhone: Boolean,
    val requiresWeight: Boolean,
    val requiresRgFrontPhoto: Boolean,
    val requiresAmputationTime: Boolean,
    val requiresDiaperSize: Boolean,
    val requiresPrescriptionPhoto: Boolean,
    val requiredDocsSummary: List<String>,
) {
    CADEIRA_RODAS(
        title = "Cadeira de Rodas",
        shortTitle = "Cadeira de Rodas",
        subtitle = "Locomoção segura e digna para o dia a dia e consultas.",
        group = AidCategoryGroup.MOBILITY,
        icon = Icons.Rounded.Accessible,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = true,
        requiresRgFrontPhoto = true,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Peso (kg)", "Foto do RG (frente)"),
    ),
    CADEIRA_HIGIENICA(
        title = "Cadeira Higiênica",
        shortTitle = "Cadeira Higiênica",
        subtitle = "Conforto e segurança para o banho e cuidados pessoais.",
        group = AidCategoryGroup.MOBILITY,
        icon = Icons.Rounded.Bathtub,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = true,
        requiresRgFrontPhoto = true,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Peso (kg)", "Foto do RG (frente)"),
    ),
    MULETAS(
        title = "Muletas",
        shortTitle = "Muletas",
        subtitle = "Apoio auxiliar para recuperação e equilíbrio ao caminhar.",
        group = AidCategoryGroup.MOBILITY,
        icon = Icons.Rounded.DirectionsWalk,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = true,
        requiresRgFrontPhoto = true,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Peso (kg)", "Foto do RG (frente)"),
    ),
    ANDADORES(
        title = "Andadores",
        shortTitle = "Andadores",
        subtitle = "Estabilidade firme para idosos e pacientes em reabilitação.",
        group = AidCategoryGroup.MOBILITY,
        icon = Icons.Rounded.AssistWalker,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = true,
        requiresRgFrontPhoto = true,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Peso (kg)", "Foto do RG (frente)"),
    ),
    CAMA_HOSPITALAR(
        title = "Cama Hospitalar",
        shortTitle = "Cama Hospitalar",
        subtitle = "Leito articulado para cuidados domiciliares com conforto.",
        group = AidCategoryGroup.MOBILITY,
        icon = Icons.Rounded.Hotel,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = true,
        requiresRgFrontPhoto = true,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Peso (kg)", "Foto do RG (frente)"),
    ),
    PROTESE_PERNA(
        title = "Prótese de Perna sob Medida",
        shortTitle = "Prótese de Perna",
        subtitle = "Avaliação especializada e confecção sob medida para reabilitação.",
        group = AidCategoryGroup.PROSTHESIS,
        icon = Icons.Rounded.AccessibilityNew,
        requiresAddress = false,
        requiresPhone = true,
        requiresWeight = false,
        requiresRgFrontPhoto = false,
        requiresAmputationTime = true,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Telefone", "Tempo de amputação"),
    ),
    FRALDAS_GERIATRICAS(
        title = "Fraldas Geriátricas",
        shortTitle = "Fraldas Geriátricas",
        subtitle = "Fornecimento contínuo conforme o tamanho adequado ao paciente.",
        group = AidCategoryGroup.HYGIENE,
        icon = Icons.Rounded.Elderly,
        requiresAddress = true,
        requiresPhone = true,
        requiresWeight = false,
        requiresRgFrontPhoto = false,
        requiresAmputationTime = false,
        requiresDiaperSize = true,
        requiresPrescriptionPhoto = false,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Telefone", "Tamanho da fralda"),
    ),
    MEDICACOES(
        title = "Medicações",
        shortTitle = "Medicações",
        subtitle = "Apoio solidário para acesso a medicamentos com receita atualizada.",
        group = AidCategoryGroup.MEDICATION,
        icon = Icons.Rounded.Medication,
        requiresAddress = true,
        requiresPhone = false,
        requiresWeight = false,
        requiresRgFrontPhoto = false,
        requiresAmputationTime = false,
        requiresDiaperSize = false,
        requiresPrescriptionPhoto = true,
        requiredDocsSummary = listOf("Nome completo", "Endereço", "Foto da receita atualizada"),
    );

    companion object {
        fun fromNameSafe(name: String): AidType =
            entries.firstOrNull { it.name == name } ?: CADEIRA_RODAS
    }
}

enum class DiaperSize(
    val code: String,
    val label: String,
    val weightHint: String,
) {
    P("P", "Tamanho P", "30 a 45 kg"),
    M("M", "Tamanho M", "45 a 70 kg"),
    G("G", "Tamanho G", "70 a 90 kg"),
    XG("XG", "Tamanho XG", "Acima de 90 kg"),
    XXG("XXG", "Tamanho XXG", "Uso especial / extra grande");

    companion object {
        fun fromCodeSafe(code: String): DiaperSize? =
            entries.firstOrNull { it.code == code }
    }
}

enum class RequestStatus(
    val label: String,
    val description: String,
    val stepIndex: Int,
) {
    RECEBIDO(
        label = "Recebido",
        description = "Solicitação registrada na nuvem com protocolo gerado.",
        stepIndex = 0,
    ),
    EM_ANALISE(
        label = "Em Análise",
        description = "Equipe social da ONG conferindo os dados e documentos.",
        stepIndex = 1,
    ),
    APROVADO(
        label = "Aprovado",
        description = "Item separado ou encaminhado para entrega e contato.",
        stepIndex = 2,
    ),
    ENTREGUE(
        label = "Entregue",
        description = "Atendimento concluído com o beneficiário.",
        stepIndex = 3,
    );

    fun nextStatus(): RequestStatus? = when (this) {
        RECEBIDO -> EM_ANALISE
        EM_ANALISE -> APROVADO
        APROVADO -> ENTREGUE
        ENTREGUE -> null
    }

    companion object {
        fun fromNameSafe(name: String): RequestStatus =
            entries.firstOrNull { it.name == name } ?: RECEBIDO
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AidRequest(
    val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val protocolCode: String,
    val aidType: AidType,
    val fullName: String,
    val phone: String = "",
    val address: String = "",
    val weightKg: String = "",
    val rgFrontPhotoBase64: String = "",
    val amputationTime: String = "",
    val diaperSize: DiaperSize? = null,
    val prescriptionPhotoBase64: String = "",
    val notes: String = "",
    val status: RequestStatus = RequestStatus.RECEBIDO,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val attachedPhotoBase64: String
        get() = rgFrontPhotoBase64.ifBlank { prescriptionPhotoBase64 }

    val attachedPhotoLabel: String
        get() = when {
            rgFrontPhotoBase64.isNotBlank() -> "Foto do RG (frente)"
            prescriptionPhotoBase64.isNotBlank() -> "Foto da receita atualizada"
            else -> ""
        }
}
