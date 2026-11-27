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
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.domain.model.AidType
import com.example.ui.components.AmorBrandTopBar
import com.example.ui.screens.AboutNgoScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyRequestsScreen
import com.example.ui.screens.RequestDetailScreen
import com.example.ui.screens.RequestFormScreen
import com.example.ui.state.AidViewModel
import kotlinx.coroutines.launch

object AppRoutes {
    const val HOME = "home"
    const val MY_REQUESTS = "my_requests"
    const val ABOUT_NGO = "about_ngo"
    const val REQUEST_FORM = "request_form/{aidType}"
    const val REQUEST_DETAIL = "request_detail/{requestId}"

    fun requestForm(aidType: AidType): String = "request_form/${aidType.name}"
    fun requestDetail(requestId: Long): String = "request_detail/$requestId"
}

private enum class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = AppRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_tab_home",
    ),
    MY_REQUESTS(
        route = AppRoutes.MY_REQUESTS,
        labelRes = R.string.nav_requests,
        selectedIcon = Icons.Rounded.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
        testTag = "nav_tab_requests",
    ),
    ABOUT_NGO(
        route = AppRoutes.ABOUT_NGO,
        labelRes = R.string.nav_about,
        selectedIcon = Icons.Rounded.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_tab_about",
    ),
}

@Composable
fun AppNavigation(
    viewModel: AidViewModel,
    largeTextMode: Boolean,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isTopLevelRoute = currentRoute in TopTab.entries.map { it.route }

    val (topBarTitle, topBarSubtitle) = when {
        currentRoute == AppRoutes.HOME -> "Amor no Coração" to "Projeto Social de Apoio"
        currentRoute == AppRoutes.MY_REQUESTS -> "Meus Pedidos" to "Acompanhe seus protocolos"
        currentRoute == AppRoutes.ABOUT_NGO -> "Sobre a ONG" to "Projeto Amor no Coração"
        currentRoute.startsWith("request_form") -> "Solicitar Ajuda" to formState.aidType.title
        currentRoute.startsWith("request_detail") -> "Detalhes do Pedido" to "Protocolo e andamento"
        else -> "Amor no Coração" to null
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
                )
            },
            bottomBar = {
                if (!useNavigationRail && isTopLevelRoute) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        requestCount = requests.size,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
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
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        requestCount = requests.size,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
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
                                requestCount = requests.size,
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
                                requests = requests,
                                onSelectRequest = { request ->
                                    navController.navigate(AppRoutes.requestDetail(request.id))
                                },
                                onCreateNewRequest = {
                                    navigateToTopTab(AppRoutes.HOME)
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
                            arguments = listOf(navArgument("requestId") { type = NavType.LongType }),
                        ) { entry ->
                            val requestId = entry.arguments?.getLong("requestId") ?: 0L
                            val request by viewModel.observeRequestById(requestId)
                                .collectAsStateWithLifecycle(initialValue = requests.firstOrNull { it.id == requestId })

                            RequestDetailScreen(
                                request = request,
                                onAdvanceStatus = { target ->
                                    viewModel.advanceRequestStatus(target)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Status atualizado!")
                                    }
                                },
                                onDeleteRequest = { id ->
                                    viewModel.deleteRequest(id)
                                    navController.popBackStack()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Solicitação removida.")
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
    requestCount: Int,
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == TopTab.MY_REQUESTS && requestCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(requestCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}
