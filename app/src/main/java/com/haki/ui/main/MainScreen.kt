package com.haki.ui.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.haki.R
import com.haki.ui.components.HakiBottomBar
import com.haki.ui.components.HakiBottomBarItem
import com.haki.data.cases.SavedCase
import com.haki.ui.cases.CasesDestination
import com.haki.ui.chat.ChatDestination
import com.haki.ui.home.HomeDestination
import com.haki.ui.navigation.CasesTab
import com.haki.ui.navigation.ChatTab
import com.haki.ui.navigation.HomeTab
import com.haki.ui.navigation.RightsTab
import com.haki.ui.rights.RightsDestination
import com.haki.ui.theme.HakiTheme

/** Pestañas en el orden de la barra inferior. */
enum class MainTab(val route: Any) { Home(HomeTab), Rights(RightsTab), Chat(ChatTab), Cases(CasesTab) }

/**
 * Las cuatro pestañas con su barra inferior. Cada pestaña conserva su estado (scroll, búsqueda,
 * filtro) al cambiar de una a otra; atrás desde cualquier pestaña vuelve a Inicio y luego sale.
 *
 * [requestedTab] permite que una pantalla fuera de las pestañas (una guía) pida abrir una, por
 * ejemplo el Chat; se consume con [onTabRequestHandled].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    onOpenGuide: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onPreparePetition: () -> Unit,
    onPrepareTutela: () -> Unit,
    onOpenCase: (SavedCase) -> Unit,
    onAddResponse: (String) -> Unit,
    onReviewResponse: () -> Unit,
    requestedTab: MainTab?,
    onTabRequestHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabsNav = rememberNavController()
    val entry by tabsNav.currentBackStackEntryAsState()
    val current = MainTab.entries.firstOrNull { tab -> entry?.destination?.hasRoute(tab.route::class) == true }
        ?: MainTab.Home
    val fade = HakiTheme.motion.fastMillis
    val imeVisible = WindowInsets.isImeVisible

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tabsNav.navigateToTab(requestedTab)
            onTabRequestHandled()
        }
    }

    val items = mainTabItems()
    Column(
        modifier
            .fillMaxSize()
            .background(HakiTheme.colors.background),
    ) {
        NavHost(
            navController = tabsNav,
            startDestination = HomeTab,
            // Con el teclado abierto la barra inferior se oculta y el contenido sube con él
            // (el compositor del chat y el buscador quedan visibles).
            modifier = Modifier
                .weight(1f)
                .imePadding(),
            // Entre pestañas solo un fundido corto: no hay jerarquía que mostrar.
            enterTransition = { fadeIn(tween(fade)) },
            exitTransition = { fadeOut(tween(fade)) },
        ) {
            composable<HomeTab> {
                HomeDestination(
                    onTalkToHaki = { tabsNav.navigateToTab(MainTab.Chat) },
                    onSeeAllRights = { tabsNav.navigateToTab(MainTab.Rights) },
                    onOpenGuide = onOpenGuide,
                    onOpenProfile = onOpenProfile,
                    onReviewResponse = onReviewResponse,
                )
            }
            composable<RightsTab> { RightsDestination(onOpenGuide = onOpenGuide) }
            composable<ChatTab> {
                ChatDestination(
                    // Igual que el atrás del sistema: vuelve a Inicio y la conversación queda guardada.
                    onBack = { tabsNav.navigateToTab(MainTab.Home) },
                    onPreparePetition = onPreparePetition,
                    onPrepareTutela = onPrepareTutela,
                )
            }
            composable<CasesTab> {
                CasesDestination(
                    onOpenCase = onOpenCase,
                    onAddResponse = onAddResponse,
                    onReviewResponse = onReviewResponse,
                    onTalkToHaki = { tabsNav.navigateToTab(MainTab.Chat) },
                    onNewPetition = onPreparePetition,
                    onNewTutela = onPrepareTutela,
                )
            }
        }
        if (!imeVisible) {
            HakiBottomBar(items = items, selected = current, onSelect = tabsNav::navigateToTab)
        }
    }
}

@Composable
private fun mainTabItems(): List<HakiBottomBarItem<MainTab>> {
    val home = stringResource(R.string.nav_home)
    val rights = stringResource(R.string.nav_rights)
    val chat = stringResource(R.string.nav_chat)
    val cases = stringResource(R.string.nav_cases)
    return remember(home, rights, chat, cases) {
        listOf(
            HakiBottomBarItem(MainTab.Home, R.drawable.ic_home, home),
            HakiBottomBarItem(MainTab.Rights, R.drawable.ic_book_open, rights),
            HakiBottomBarItem(MainTab.Chat, R.drawable.ic_message_circle, chat),
            HakiBottomBarItem(MainTab.Cases, R.drawable.ic_folder, cases),
        )
    }
}

/** Patrón estándar de barra inferior: una sola copia de cada pestaña y su estado guardado. */
private fun NavController.navigateToTab(tab: MainTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
