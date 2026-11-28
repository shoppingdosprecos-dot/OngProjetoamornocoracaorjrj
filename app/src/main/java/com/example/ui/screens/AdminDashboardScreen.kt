package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.NgoAuthConfig
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.RequestStatus
import com.example.domain.model.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTimePtBr
import com.example.ui.components.shareProtocolSummary
import com.example.ui.theme.StatusAnalyzingColor
import com.example.ui.theme.StatusApprovedColor
import com.example.ui.theme.StatusDeliveredColor
import com.example.ui.theme.StatusReceivedColor

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    userEmail: String,
    requestsState: UiState<List<AidRequest>>,
    onSelectRequest: (AidRequest) -> Unit,
    onChangeStatus: (AidRequest, RequestStatus) -> Unit,
    onDeleteRequest: (AidRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Defense-in-depth UI gate: never render incoming requests unless verified admin email matches
    if (!isAdmin || !userEmail.equals(NgoAuthConfig.ADMIN_EMAIL, ignoreCase = true)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("admin_access_denied_card"),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "Acesso Restrito à Coordenação",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Este painel administrativo é exclusivo para a conta autorizada ${NgoAuthConfig.ADMIN_EMAIL}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf<RequestStatus?>(null) }
    var aidTypeFilter by rememberSaveable { mutableStateOf<AidType?>(null) }
    var pendingDeleteRequest by remember { mutableStateOf<AidRequest?>(null) }

    val deleteTarget = pendingDeleteRequest
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteRequest = null },
            title = { Text("Excluir solicitação?") },
            text = {
                Text("Deseja remover permanentemente o protocolo ${deleteTarget.protocolCode} de ${deleteTarget.fullName}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteRequest = null
                        onDeleteRequest(deleteTarget)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRequest = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (requestsState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Carregando painel administrativo da ONG...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Erro ao carregar painel administrativo",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = requestsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            is UiState.Success -> {
                val allRequests = requestsState.data
                val normalizedQuery = searchQuery.trim().lowercase()
                val filteredRequests = allRequests.filter { req ->
                    val matchesStatus = statusFilter == null || req.status == statusFilter
                    val matchesType = aidTypeFilter == null || req.aidType == aidTypeFilter
                    val matchesSearch = normalizedQuery.isEmpty() ||
                        req.fullName.lowercase().contains(normalizedQuery) ||
                        req.protocolCode.lowercase().contains(normalizedQuery) ||
                        req.phone.lowercase().contains(normalizedQuery) ||
                        req.address.lowercase().contains(normalizedQuery) ||
                        req.userEmail.lowercase().contains(normalizedQuery) ||
                        req.aidType.title.lowercase().contains(normalizedQuery)
                    matchesStatus && matchesType && matchesSearch
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("admin_dashboard_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Coordinator verified header
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Painel Administrativo ONG",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        Text(
                                            text = "${allRequests.size} ${if (allRequests.size == 1) "solicitação recebida" else "solicitações recebidas"} na nuvem",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Administrador verificado: $userEmail",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4-status KPI summary grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AdminKpiCard(
                                    label = "Recebidos",
                                    count = allRequests.count { it.status == RequestStatus.RECEBIDO },
                                    accentColor = StatusReceivedColor,
                                    icon = Icons.Rounded.Schedule,
                                    selected = statusFilter == RequestStatus.RECEBIDO,
                                    onClick = {
                                        statusFilter = if (statusFilter == RequestStatus.RECEBIDO) null else RequestStatus.RECEBIDO
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AdminKpiCard(
                                    label = "Em Análise",
                                    count = allRequests.count { it.status == RequestStatus.EM_ANALISE },
                                    accentColor = StatusAnalyzingColor,
                                    icon = Icons.Rounded.HourglassTop,
                                    selected = statusFilter == RequestStatus.EM_ANALISE,
                                    onClick = {
                                        statusFilter = if (statusFilter == RequestStatus.EM_ANALISE) null else RequestStatus.EM_ANALISE
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AdminKpiCard(
                                    label = "Aprovados",
                                    count = allRequests.count { it.status == RequestStatus.APROVADO },
                                    accentColor = StatusApprovedColor,
                                    icon = Icons.Rounded.Inventory2,
                                    selected = statusFilter == RequestStatus.APROVADO,
                                    onClick = {
                                        statusFilter = if (statusFilter == RequestStatus.APROVADO) null else RequestStatus.APROVADO
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AdminKpiCard(
                                    label = "Entregues",
                                    count = allRequests.count { it.status == RequestStatus.ENTREGUE },
                                    accentColor = StatusDeliveredColor,
                                    icon = Icons.Rounded.CheckCircle,
                                    selected = statusFilter == RequestStatus.ENTREGUE,
                                    onClick = {
                                        statusFilter = if (statusFilter == RequestStatus.ENTREGUE) null else RequestStatus.ENTREGUE
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Search bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar por nome, protocolo, telefone ou e-mail...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input"),
                        )
                    }

                    // Category filter chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = aidTypeFilter == null && statusFilter == null,
                                    onClick = {
                                        aidTypeFilter = null
                                        statusFilter = null
                                    },
                                    label = { Text("Todos (${allRequests.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                            items(AidType.entries) { type ->
                                val count = allRequests.count { it.aidType == type }
                                FilterChip(
                                    selected = aidTypeFilter == type,
                                    onClick = {
                                        aidTypeFilter = if (aidTypeFilter == type) null else type
                                    },
                                    label = { Text("${type.shortTitle} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }

                    if (filteredRequests.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (allRequests.isEmpty()) {
                                        "Nenhuma solicitação foi enviada ainda pelos beneficiários."
                                    } else {
                                        "Nenhuma solicitação encontrada para os filtros aplicados."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }
                    } else {
                        items(filteredRequests, key = { it.id }) { request ->
                            AdminApplicationCard(
                                request = request,
                                onOpenDetail = { onSelectRequest(request) },
                                onChangeStatus = { targetStatus -> onChangeStatus(request, targetStatus) },
                                onRequestDelete = { pendingDeleteRequest = request },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    count: Int,
    accentColor: Color,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminApplicationCard(
    request: AidRequest,
    onOpenDetail: () -> Unit,
    onChangeStatus: (RequestStatus) -> Unit,
    onRequestDelete: () -> Unit,
) {
    val context = LocalContext.current
    var showStatusMenu by remember { mutableStateOf(false) }

    Card(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_request_card_${request.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = request.protocolCode,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = formatDateTimePtBr(request.createdAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(status = request.status)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = request.aidType.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.aidType.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = request.fullName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (request.userEmail.isNotBlank()) {
                        Text(
                            text = "Conta: ${request.userEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Key triage specs
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (request.phone.isNotBlank()) {
                    InfoBadgeChip("Tel: ${request.phone}")
                }
                if (request.weightKg.isNotBlank()) {
                    InfoBadgeChip("Peso: ${request.weightKg} kg")
                }
                if (request.amputationTime.isNotBlank()) {
                    InfoBadgeChip("Amputação: ${request.amputationTime}")
                }
                request.diaperSize?.let { size ->
                    InfoBadgeChip("Fralda: ${size.code}")
                }
                if (request.attachedPhotoBase64.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = request.attachedPhotoLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            if (request.address.isNotBlank()) {
                Text(
                    text = "Endereço: ${request.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showStatusMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_status_btn_${request.id}"),
                    ) {
                        Text(
                            text = "Status: ${request.status.label}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                    ) {
                        RequestStatus.entries.forEach { targetStatus ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = targetStatus.label,
                                        fontWeight = if (targetStatus == request.status) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    showStatusMenu = false
                                    if (targetStatus != request.status) {
                                        onChangeStatus(targetStatus)
                                    }
                                },
                            )
                        }
                    }
                }

                Button(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Abrir")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }

                IconButton(
                    onClick = { shareProtocolSummary(context, request) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar resumo",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Excluir solicitação",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBadgeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
