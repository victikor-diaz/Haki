package com.haki.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.haki.data.petition.DocumentKind
import com.haki.ui.auth.RecoverDestination
import com.haki.ui.auth.SignInDestination
import com.haki.ui.auth.SignUpDestination
import com.haki.ui.auth.WelcomeDestination
import com.haki.ui.cases.CaseDestination
import com.haki.ui.cases.AddResponseDestination
import com.haki.ui.cases.ResponseExplainedDestination
import com.haki.ui.main.MainScreen
import com.haki.ui.profile.ProfileDestination
import com.haki.ui.main.MainTab
import com.haki.ui.petition.DocumentReadyDestination
import com.haki.ui.petition.PetitionDestination
import com.haki.ui.rights.GuideDestination
import com.haki.ui.theme.HakiTheme

/**
 * Grafo de navegación. Al entrar a la app (cuenta, invitado o registro) se borra el flujo de acceso:
 * el botón atrás desde Inicio sale de la app en lugar de volver a Bienvenida.
 */
@Composable
fun HakiNavHost(
    modifier: Modifier = Modifier,
    startInApp: Boolean = false,
    navController: NavHostController = rememberNavController(),
) {
    val motion = HakiTheme.motion
    val enterMillis = motion.mediumMillis
    val exitMillis = motion.fastMillis
    // Desplazamiento corto (1/10 del ancho) con fundido: se nota la dirección sin marear.
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(tween(enterMillis)) + slideInHorizontally(tween(enterMillis)) { it / 10 }
    }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        fadeOut(tween(exitMillis))
    }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(tween(enterMillis)) + slideInHorizontally(tween(enterMillis)) { -it / 10 }
    }
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        fadeOut(tween(exitMillis)) + slideOutHorizontally(tween(exitMillis)) { it / 10 }
    }

    // Pestaña que una pantalla fuera de la barra inferior pide abrir (por ejemplo, Chat desde una guía).
    var requestedTab by rememberSaveable { mutableStateOf<MainTab?>(null) }

    val enterApp: () -> Unit = {
        val inApp = runCatching { navController.getBackStackEntry(MainRoute) }.isSuccess
        if (inApp) {
            // Cuenta creada o sesión iniciada desde dentro de la app (por ejemplo, al guardar un caso):
            // vuelve a la pantalla donde estaba la persona.
            if (!navController.popBackStack(SignUpRoute, inclusive = true)) {
                navController.popBackStack(SignInRoute, inclusive = true)
            }
        } else {
            navController.navigate(MainRoute) {
                popUpTo(WelcomeRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (startInApp) MainRoute else WelcomeRoute,
        modifier = modifier.background(HakiTheme.colors.background),
        enterTransition = enter,
        exitTransition = exit,
        popEnterTransition = popEnter,
        popExitTransition = popExit,
    ) {
        composable<WelcomeRoute> {
            WelcomeDestination(
                onContinueAsGuest = enterApp,
                onSignIn = { navController.navigate(SignInRoute) },
                onSignUp = { navController.navigate(SignUpRoute) },
            )
        }
        composable<SignInRoute> {
            SignInDestination(
                onBack = navController::navigateUp,
                onForgotPassword = { email -> navController.navigate(RecoverRoute(email)) },
                onSignedIn = enterApp,
                onContinueAsGuest = enterApp,
            )
        }
        composable<SignUpRoute> {
            SignUpDestination(onBack = navController::navigateUp, onSignedUp = enterApp)
        }
        composable<RecoverRoute> {
            RecoverDestination(
                onBack = navController::navigateUp,
                onBackToSignIn = { navController.popBackStack(SignInRoute, inclusive = false) },
            )
        }
        composable<MainRoute> {
            MainScreen(
                onOpenGuide = { id -> navController.navigate(GuideRoute(id)) },
                onOpenProfile = { navController.navigate(ProfileRoute) },
                onPreparePetition = { navController.navigate(PetitionRoute()) },
                onPrepareTutela = { navController.navigate(PetitionRoute(kind = DocumentKind.Tutela)) },
                onOpenCase = { case -> navController.navigate(CaseRoute(case.number)) },
                onAddResponse = { number -> navController.navigate(AddResponseRoute(number)) },
                onReviewResponse = { navController.navigate(AddResponseRoute()) },
                requestedTab = requestedTab,
                onTabRequestHandled = { requestedTab = null },
            )
        }
        composable<GuideRoute> {
            GuideDestination(
                onBack = navController::navigateUp,
                onPrepare = { kind -> navController.navigate(PetitionRoute(kind = kind)) },
                onConsultHaki = {
                    requestedTab = MainTab.Chat
                    navController.popBackStack(MainRoute, inclusive = false)
                },
            )
        }
        composable<PetitionRoute> {
            PetitionDestination(
                onExit = navController::navigateUp,
                onGenerated = {
                    navController.navigate(DocumentReadyRoute) {
                        popUpTo<PetitionRoute> { inclusive = true }
                    }
                },
                onSignUp = { navController.navigate(SignUpRoute) },
                onSignIn = { navController.navigate(SignInRoute) },
            )
        }
        composable<DocumentReadyRoute> {
            DocumentReadyDestination(
                onCaseSaved = {
                    requestedTab = MainTab.Cases
                    navController.popBackStack(MainRoute, inclusive = false)
                },
                onSignUp = { navController.navigate(SignUpRoute) },
                onSignIn = { navController.navigate(SignInRoute) },
            )
        }
        composable<ProfileRoute> {
            ProfileDestination(
                onBack = navController::navigateUp,
                onSignUp = { navController.navigate(SignUpRoute) },
                onSignIn = { navController.navigate(SignInRoute) },
                onSignedOut = {
                    navController.navigate(WelcomeRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }
        composable<AddResponseRoute> {
            AddResponseDestination(
                onBack = navController::navigateUp,
                onExplained = { number ->
                    navController.navigate(ResponseExplainedRoute(number)) {
                        popUpTo<AddResponseRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<CaseRoute> {
            CaseDestination(
                onBack = navController::navigateUp,
                onResumeDraft = { number -> navController.navigate(PetitionRoute(resumeNumber = number)) },
                onStartTutela = { number -> navController.navigate(PetitionRoute(kind = DocumentKind.Tutela, fromCase = number)) },
                onOpenCase = { number -> navController.navigate(CaseRoute(number)) },
                onAddResponse = { number -> navController.navigate(AddResponseRoute(number)) },
                onOpenExplanation = { number -> navController.navigate(ResponseExplainedRoute(number)) },
            )
        }
        composable<ResponseExplainedRoute> {
            ResponseExplainedDestination(onBack = navController::navigateUp)
        }
    }
}
