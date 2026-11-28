package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.signOut
import com.example.domain.model.AidType
import com.example.domain.model.UiState
import com.example.ui.components.AmorBrandTopBar
import com.example.ui.screens.AboutNgoScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyRequestsScreen
import com.example.ui.screens.RequestDetailScreen
import com.example.ui.screens.RequestFormScreen
import com.example.ui.state.AidViewModel
import kotlinx.coroutines.launch

object AppRoutes {
    const val HOME = "home"
    const val MY_REQUESTS = "my_requests"
    const val ADMIN_PANEL = "admin_panel"
    const val ABOUT_NGO = "about_ngo"
    const val REQUEST_FORM = "request_form/{aidType}"
    const val REQUEST_DETAIL = "request_detail/{requestId}"

    fun requestForm(aidType: AidType): String = "request_form/${aidType.name}"
    fun requestDetail(requestId: String): String = "request_detail/$requestId"
}

private enum class TopTab(
    val route: String,
    val label: String?,
    val labelRes: Int?,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = AppRoutes.HOME,
        label = null,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_tab_home",
    ),
    MY_REQUESTS(
        route = AppRoutes.MY_REQUESTS,
        label = null,
        labelRes = R.string.nav_requests,
        selectedIcon = Icons.Rounded.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
        testTag = "nav_tab_requests",
    ),
    ADMIN_PANEL(
        route = AppRoutes.ADMIN_PANEL,
        label = "Painel ONG",
        labelRes = null,
        selectedIcon = Icons.Rounded.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings,
        testTag = "nav_tab_admin",
    ),
    ABOUT_NGO(
        route = AppRoutes.ABOUT_NGO,
        label = null,
        labelRes = R.string.nav_about,
        selectedIcon = Icons.Rounded.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_tab_about",
    ),
}

@Composable
fun AppNavigation(
    viewModel: AidViewModel,
    userEmail: String,
    isAdmin: Boolean,
    largeTextMode: Boolean,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

    val myRequestsState by viewModel.myRequestsState.collectAsStateWithLifecycle()
    val adminRequestsState by viewModel.adminRequestsState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    val myRequestsCount = (myRequestsState as? UiState.Success)?.data?.size ?: 0
    val adminRequestsCount = (adminRequestsState as? UiState.Success)?.data?.size ?: 0

    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val visibleTabs = remember(isAdmin) {
        if (isAdmin) TopTab.entries else TopTab.entries.filter { it != TopTab.ADMIN_PANEL }
    }
    val isTopLevelRoute = currentRoute in visibleTabs.map { it.route }

    val (topBarTitle, topBarSubtitle) = when {
        currentRoute == AppRoutes.HOME -> "Amor no Coração" to (userEmail.ifBlank { "Projeto Social de Apoio" })
        currentRoute == AppRoutes.MY_REQUESTS -> "Meus Pedidos" to "Sincronizados na nuvem"
        currentRoute == AppRoutes.ADMIN_PANEL -> "Painel da ONG" to "Todas as solicitações recebidas"
        currentRoute == AppRoutes.ABOUT_NGO -> "Sobre a ONG" to "Projeto Amor no Coração"
        currentRoute.startsWith("request_form") -> "Solicitar Ajuda" to formState.aidType.title
        currentRoute.startsWith("request_detail") -> "Detalhes do Pedido" to "Protocolo e andamento"
        else -> "Amor no Coração" to null
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sair da conta Google?") },
            text = {
                Text("Você poderá entrar novamente a qualquer momento para acessar suas solicitações salvas na nuvem.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                ) {
                    Text("Sair")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AmorBrandTopBar(
                    title = topBarTitle,
                    subtitle = topBarSubtitle,
                    showBackButton = !isTopLevelRoute,
                    onBackClick = { navController.popBackStack() },
                    largeTextMode = largeTextMode,
                    onToggleLargeText = {
                        val nextState = !largeTextMode
                        viewModel.toggleLargeTextMode()
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                if (nextState) "Modo leitura ampliada ativado"
                                else "Tamanho de texto padrão restaurado"
                            )
                        }
                    },
                    showSignOut = isTopLevelRoute,
                    onSignOutClick = { showSignOutConfirm = true },
                )
            },
            bottomBar = {
                if (!useNavigationRail && isTopLevelRoute) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = tab.labelRes?.let { stringResource(it) } ?: tab.label.orEmpty()
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        myRequestsCount = myRequestsCount,
                                        adminRequestsCount = adminRequestsCount,
                                    )
                                },
                                label = { Text(tabLabel) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = tab.labelRes?.let { stringResource(it) } ?: tab.label.orEmpty()
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        myRequestsCount = myRequestsCount,
                                        adminRequestsCount = adminRequestsCount,
                                    )
                                },
                                label = { Text(tabLabel) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                    ) {
                        composable(AppRoutes.HOME) {
                            HomeScreen(
                                requestCount = myRequestsCount,
                                onSelectAidType = { aidType ->
                                    viewModel.startNewForm(aidType)
                                    navController.navigate(AppRoutes.requestForm(aidType))
                                },
                                onOpenMyRequests = {
                                    navigateToTopTab(AppRoutes.MY_REQUESTS)
                                },
                            )
                        }

                        composable(AppRoutes.MY_REQUESTS) {
                            MyRequestsScreen(
                                requestsState = myRequestsState,
                                onSelectRequest = { request ->
                                    navController.navigate(AppRoutes.requestDetail(request.id))
                                },
                                onCreateNewRequest = {
                                    navigateToTopTab(AppRoutes.HOME)
                                },
                                isAdminPanel = false,
                            )
                        }

                        composable(AppRoutes.ADMIN_PANEL) {
                            AdminDashboardScreen(
                                isAdmin = isAdmin,
                                userEmail = userEmail,
                                requestsState = adminRequestsState,
                                onSelectRequest = { request ->
                                    navController.navigate(AppRoutes.requestDetail(request.id))
                                },
                                onChangeStatus = { target, newStatus ->
                                    viewModel.updateRequestStatus(target.id, newStatus) { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Status atualizado para ${newStatus.label}!"
                                                else "Não foi possível atualizar o status."
                                            )
                                        }
                                    }
                                },
                                onDeleteRequest = { target ->
                                    viewModel.deleteRequest(target.id) { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Solicitação removida."
                                                else "Erro ao excluir solicitação."
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        composable(AppRoutes.ABOUT_NGO) {
                            AboutNgoScreen(
                                onStartRequest = {
                                    navigateToTopTab(AppRoutes.HOME)
                                },
                            )
                        }

                        composable(
                            route = AppRoutes.REQUEST_FORM,
                            arguments = listOf(navArgument("aidType") { type = NavType.StringType }),
                        ) { entry ->
                            val aidTypeArg = entry.arguments?.getString("aidType").orEmpty()
                            val parsedAidType = AidType.fromNameSafe(aidTypeArg)
                            LaunchedEffect(parsedAidType) {
                                if (formState.aidType != parsedAidType && formState.submittedRequest == null) {
                                    viewModel.startNewForm(parsedAidType)
                                }
                            }
                            RequestFormScreen(
                                formState = formState,
                                onFullNameChange = viewModel::onFullNameChange,
                                onPhoneChange = viewModel::onPhoneChange,
                                onAddressChange = viewModel::onAddressChange,
                                onWeightChange = viewModel::onWeightChange,
                                onAmputationTimeChange = viewModel::onAmputationTimeChange,
                                onDiaperSizeSelect = viewModel::onDiaperSizeSelect,
                                onNotesChange = viewModel::onNotesChange,
                                onPhotoPicked = viewModel::onPhotoPicked,
                                onPhotoRemoved = viewModel::onPhotoRemoved,
                                onSubmit = viewModel::submitForm,
                                onDismissSuccessToRequests = { created ->
                                    viewModel.clearSubmittedDialog()
                                    navController.popBackStack(AppRoutes.HOME, inclusive = false)
                                    navigateToTopTab(AppRoutes.MY_REQUESTS)
                                    navController.navigate(AppRoutes.requestDetail(created.id))
                                },
                                onDismissSuccessToHome = {
                                    viewModel.clearSubmittedDialog()
                                    navController.popBackStack(AppRoutes.HOME, inclusive = false)
                                },
                            )
                        }

                        composable(
                            route = AppRoutes.REQUEST_DETAIL,
                            arguments = listOf(navArgument("requestId") { type = NavType.StringType }),
                        ) { entry ->
                            val requestId = entry.arguments?.getString("requestId").orEmpty()
                            val requestState by viewModel.observeRequestById(requestId)
                                .collectAsStateWithLifecycle(initialValue = UiState.Loading)

                            RequestDetailScreen(
                                requestState = requestState,
                                isAdmin = isAdmin,
                                onAdvanceStatus = { target ->
                                    viewModel.advanceRequestStatus(target) { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Status atualizado na nuvem!"
                                                else "Não foi possível atualizar o status."
                                            )
                                        }
                                    }
                                },
                                onSelectStatus = { target, newStatus ->
                                    viewModel.updateRequestStatus(target.id, newStatus) { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Status atualizado para ${newStatus.label}!"
                                                else "Não foi possível atualizar o status."
                                            )
                                        }
                                    }
                                },
                                onDeleteRequest = { id ->
                                    viewModel.deleteRequest(id) { ok ->
                                        if (ok) {
                                            navController.popBackStack()
                                        }
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Solicitação removida."
                                                else "Erro ao excluir solicitação."
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: TopTab,
    selected: Boolean,
    myRequestsCount: Int,
    adminRequestsCount: Int,
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val count = when (tab) {
        TopTab.MY_REQUESTS -> myRequestsCount
        TopTab.ADMIN_PANEL -> adminRequestsCount
        else -> 0
    }
    if (count > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(count.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}
