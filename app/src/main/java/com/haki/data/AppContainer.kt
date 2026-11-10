package com.haki.data

import android.content.Context
import com.haki.data.ai.GeminiHakiAi
import com.haki.data.ai.HakiAi
import com.haki.data.auth.AuthRepository
import com.haki.data.auth.FakeAuthRepository
import com.haki.data.auth.FirebaseAuthRepository
import com.haki.data.cases.CasesRepository
import com.haki.data.cases.FakeCasesRepository
import com.haki.data.cases.FirebaseCasesRepository
import com.haki.data.chat.ChatRepository
import com.haki.data.chat.FakeChatRepository
import com.haki.data.chat.FirebaseChatRepository
import com.haki.data.firebase.FirebaseBackend
import com.haki.data.network.ConnectivityNetworkMonitor
import com.haki.data.network.NetworkMonitor
import com.haki.data.petition.LocalPetitionRepository
import com.haki.data.petition.PetitionPdfGenerator
import com.haki.data.petition.PetitionRepository
import com.haki.data.petition.PetitionText
import com.haki.data.profile.LocalProfilePhotoRepository
import com.haki.data.profile.ProfilePhotoRepository
import com.haki.data.rights.FakeRightsRepository
import com.haki.data.rights.RightsRepository
import com.haki.data.session.FirebaseSessionRepository
import com.haki.data.session.InMemorySessionRepository
import com.haki.data.session.SessionRepository
import com.haki.data.settings.PreferencesSettingsRepository
import com.haki.data.settings.SettingsRepository
import kotlinx.coroutines.MainScope

/**
 * Dependencias de la app, creadas una sola vez. Con `google-services.json` la app usa Firebase
 * (cuentas, Firestore y la IA de Haki); sin él, los repositorios simulados para trabajar la UI.
 *
 * La IA es Gemini (gratis en el plan Spark). Para pasar a OpenAI, sube `functions/` y cambia
 * [ai] por `CloudFunctionsHakiAi(backend)`.
 */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    /** Vive lo que vive la app; en el hilo principal, igual que los ViewModel. */
    private val scope = MainScope()
    private val backend: FirebaseBackend? = if (FirebaseBackend.isConfigured(app)) FirebaseBackend() else null

    private val ai: HakiAi? = backend?.let { GeminiHakiAi() }

    val networkMonitor: NetworkMonitor = ConnectivityNetworkMonitor(app)
    val sessionRepository: SessionRepository =
        backend?.let { FirebaseSessionRepository(it.auth, scope) } ?: InMemorySessionRepository()
    val authRepository: AuthRepository =
        backend?.let { FirebaseAuthRepository(it, networkMonitor, sessionRepository, ::localeTag) }
            ?: FakeAuthRepository(networkMonitor, sessionRepository)
    val rightsRepository: RightsRepository = FakeRightsRepository()
    val chatRepository: ChatRepository =
        backend?.let { FirebaseChatRepository(it, checkNotNull(ai), networkMonitor, scope, ::localeTag) } ?: FakeChatRepository(networkMonitor)
    val casesRepository: CasesRepository =
        backend?.let { FirebaseCasesRepository(it, checkNotNull(ai), networkMonitor, app.contentResolver, scope, ::localeTag) }
            ?: FakeCasesRepository(networkMonitor)
    val petitionRepository: PetitionRepository = LocalPetitionRepository(
        cases = casesRepository,
        generatePdf = PetitionPdfGenerator(app)::generate,
        tutelaFrom = { case -> PetitionText(app.resources, app.appLocale()).tutelaFrom(case.draft, case.number, case.createdAtMillis) },
    )
    val settingsRepository: SettingsRepository = PreferencesSettingsRepository(app)
    val profilePhotoRepository: ProfilePhotoRepository = LocalProfilePhotoRepository(app, backend, scope)

    private fun localeTag(): String = app.appLocale().toLanguageTag()
}
