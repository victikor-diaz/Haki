// 12 a 15 · Nueva petición o tutela: respuestas, validación y PDF.
package com.haki.ui.petition

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.haki.R
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.DocumentKind
import com.haki.data.petition.Authority
import com.haki.data.petition.Entity
import com.haki.data.petition.IdType
import com.haki.data.petition.LegalTopic
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.PetitionGoal
import com.haki.data.petition.PetitionRepository
import com.haki.data.petition.ReplyChannel
import com.haki.data.session.Session
import com.haki.data.session.SessionRepository
import com.haki.ui.auth.AuthValidation
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.PetitionRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

@Immutable
data class PetitionErrors(
    @param:StringRes val date: Int? = null,
    @param:StringRes val place: Int? = null,
    @param:StringRes val authority: Int? = null,
    @param:StringRes val name: Int? = null,
    @param:StringRes val phone: Int? = null,
    @param:StringRes val contact: Int? = null,
    @param:StringRes val authorize: Int? = null,
    @param:StringRes val entity: Int? = null,
    @param:StringRes val subject: Int? = null,
    @param:StringRes val facts: Int? = null,
    @param:StringRes val requests: Int? = null,
    @param:StringRes val rights: Int? = null,
    @param:StringRes val sworn: Int? = null,
)

@Immutable
data class PetitionUiState(
    val step: Int = 1,
    val draft: PetitionDraft = PetitionDraft(),
    val isGuest: Boolean = true,
    val errors: PetitionErrors = PetitionErrors(),
    val generating: Boolean = false,
    val generateFailed: Boolean = false,
    val draftSaved: Boolean = false,
    val showAccountPrompt: Boolean = false,
    /** Documento generado: la pantalla navega a Documento listo. */
    val generated: Boolean = false,
) {
    val canContinue: Boolean
        get() = when (step) {
            1 -> when {
                draft.isTutela -> draft.entityText.isNotBlank() && draft.rights.isNotEmpty()
                else -> !draft.isFree || draft.entityText.isNotBlank()
            }
            2 -> when {
                draft.isTutela -> draft.facts.isNotEmpty() && draft.requests.isNotEmpty()
                draft.isFree -> draft.subject.isNotBlank() && draft.facts.isNotEmpty() && draft.requests.isNotEmpty()
                else -> draft.dateUtcMillis != null && draft.place.isNotBlank() && draft.authority != null
            }
            4 -> draft.authorized && (!draft.isTutela || draft.sworn) &&
                draft.name.isNotBlank() && draft.phone.isNotEmpty() && contactValue.isNotBlank() && !generating
            else -> true
        }

    val contactValue: String
        get() = when (draft.channel) {
            ReplyChannel.Email -> draft.email
            ReplyChannel.WhatsApp -> draft.whatsapp
            ReplyChannel.Address -> draft.address
        }
}

/** Atrás vuelve al paso anterior; desde el paso 1 sale del flujo. */
class PetitionViewModel(
    private val petitions: PetitionRepository,
    session: SessionRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val local = MutableStateFlow(LocalState(step = savedState[KEY_STEP] ?: 1))

    val uiState: StateFlow<PetitionUiState> =
        combine(petitions.draft, local, session.session) { draft, local, session ->
            PetitionUiState(
                step = local.step,
                draft = draft,
                isGuest = session !is Session.User,
                errors = local.errors,
                generating = local.generating,
                generateFailed = local.generateFailed,
                draftSaved = local.draftSaved,
                showAccountPrompt = local.showAccountPrompt,
                generated = local.generated,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PetitionUiState(step = local.value.step))

    init {
        if (savedState.get<Boolean>(KEY_STARTED) != true) {
            savedState[KEY_STARTED] = true
            val route = savedState.toRoute<PetitionRoute>()
            val name = (session.session.value as? Session.User)?.name
            val resumed = route.resumeNumber?.let(petitions::resume) == true
            when {
                resumed -> Unit
                route.kind == DocumentKind.Tutela -> petitions.startTutela(name, route.fromCase)
                else -> petitions.startNew(name)
            }
        }
    }

    // Paso 1
    fun onGoal(goal: PetitionGoal) = edit { it.copy(goal = goal) }
    fun onEntity(entity: Entity) = edit { it.copy(entity = entity) }
    fun onEntityText(value: String) = edit(clearError = { it.copy(entity = null) }) { it.copy(entityText = value) }
    fun onPrivateEntity(private: Boolean) = edit { it.copy(privateEntity = private) }

    // Tutela
    fun onRight(right: FundamentalRight) = edit(clearError = { it.copy(rights = null) }) {
        it.copy(rights = if (right in it.rights) it.rights - right else it.rights + right)
    }
    fun onCourt(value: String) = edit { it.copy(court = value) }
    fun onEntityContact(value: String) = edit { it.copy(entityContact = value) }
    fun onProvisionalMeasure(value: String) = edit { it.copy(provisionalMeasure = value) }
    fun onSworn(checked: Boolean) = edit(clearError = { it.copy(sworn = null) }) { it.copy(sworn = checked) }

    // Paso 2 · petición libre
    fun onSubject(value: String) = edit(clearError = { it.copy(subject = null) }) { it.copy(subject = value) }
    fun onFact(index: Int, value: String) = edit(clearError = { it.copy(facts = null) }) { it.copy(customFacts = it.customFacts.set(index, value)) }
    fun onAddFact() = edit { it.copy(customFacts = it.customFacts.add()) }
    fun onRemoveFact(index: Int) = edit { it.copy(customFacts = it.customFacts.remove(index)) }
    fun onRequest(index: Int, value: String) = edit(clearError = { it.copy(requests = null) }) { it.copy(customRequests = it.customRequests.set(index, value)) }
    fun onAddRequest() = edit { it.copy(customRequests = it.customRequests.add()) }
    fun onRemoveRequest(index: Int) = edit { it.copy(customRequests = it.customRequests.remove(index)) }
    fun onTopic(topic: LegalTopic) = edit { it.copy(topics = if (topic in it.topics) it.topics - topic else it.topics + topic) }
    fun onAnnex(index: Int, value: String) = edit { it.copy(annexNotes = it.annexNotes.set(index, value)) }
    fun onAddAnnex() = edit { it.copy(annexNotes = it.annexNotes.add()) }
    fun onRemoveAnnex(index: Int) = edit { it.copy(annexNotes = it.annexNotes.filterIndexed { i, _ -> i != index }) }

    // Paso 2
    fun onDate(utcMillis: Long) = edit(clearError = { it.copy(date = null) }) { it.copy(dateUtcMillis = utcMillis) }
    fun onTime(hour: Int, minute: Int) = edit { it.copy(hour = hour, minute = minute) }
    fun onPlace(place: String) = edit(clearError = { it.copy(place = null) }) { it.copy(place = place) }
    fun onAuthority(authority: Authority) = edit(clearError = { it.copy(authority = null) }) { it.copy(authority = authority) }
    fun onGoods(goods: String) = edit { it.copy(goods = goods) }
    fun onNoRecord(checked: Boolean) = edit { it.copy(noRecord = checked) }
    fun onWitnessesChecked(checked: Boolean) = edit { it.copy(witnesses = if (checked) maxOf(it.witnesses, 1) else 0) }
    fun onWitnessCount(count: Int) = edit { it.copy(witnesses = count.coerceIn(1, PetitionDraft.MAX_WITNESSES)) }
    fun onPhotosPicked(uris: List<String>) = edit {
        it.copy(photos = (it.photos + uris).distinct().take(PetitionDraft.MAX_PHOTOS))
    }
    fun onRemovePhoto(index: Int) = edit { it.copy(photos = it.photos.filterIndexed { i, _ -> i != index }) }

    // Paso 4
    fun onName(name: String) = edit(clearError = { it.copy(name = null) }) { it.copy(name = name) }
    fun onPhone(input: String) = edit(clearError = { it.copy(phone = null) }) { it.copy(phone = AuthValidation.phoneDigits(input)) }
    fun onChannel(channel: ReplyChannel) = edit(clearError = { it.copy(contact = null) }) { it.copy(channel = channel) }
    fun onContact(input: String) = edit(clearError = { it.copy(contact = null) }) {
        when (it.channel) {
            ReplyChannel.Email -> it.copy(email = input.trim())
            ReplyChannel.WhatsApp -> it.copy(whatsapp = AuthValidation.phoneDigits(input))
            ReplyChannel.Address -> it.copy(address = input)
        }
    }
    fun onIdType(type: IdType) = edit { it.copy(idType = type) }
    fun onIdNumber(value: String) = edit { it.copy(idNumber = value.filter { c -> c.isLetterOrDigit() || c == '.' || c == '-' }) }
    fun onIdCity(value: String) = edit { it.copy(idCity = value) }
    fun onBehalf(value: String) = edit { it.copy(onBehalfOf = value) }
    fun onAuthorized(checked: Boolean) = edit(clearError = { it.copy(authorize = null) }) { it.copy(authorized = checked) }

    /** Botón principal de cada paso. */
    fun next(locale: Locale) {
        val draft = petitions.draft.value
        when (local.value.step) {
            1 -> {
                val errors = when {
                    draft.isTutela -> PetitionErrors(
                        entity = R.string.error_defendant_required.takeIf { draft.entityText.isBlank() },
                        rights = R.string.error_rights_required.takeIf { draft.rights.isEmpty() },
                    )
                    draft.isFree -> PetitionErrors(entity = R.string.error_entity_required.takeIf { draft.entityText.isBlank() })
                    else -> PetitionErrors()
                }
                if (errors != PetitionErrors()) return local.update { it.copy(errors = errors) }
                goTo(2)
            }
            2 -> {
                val errors = if (draft.isTutela) PetitionErrors(
                    facts = R.string.error_facts_required.takeIf { draft.facts.isEmpty() },
                    requests = R.string.error_orders_required.takeIf { draft.requests.isEmpty() },
                ) else if (draft.isFree) PetitionErrors(
                    subject = R.string.error_subject_required.takeIf { draft.subject.isBlank() },
                    facts = R.string.error_facts_required.takeIf { draft.facts.isEmpty() },
                    requests = R.string.error_requests_required.takeIf { draft.requests.isEmpty() },
                ) else PetitionErrors(
                    date = R.string.error_date_required.takeIf { draft.dateUtcMillis == null },
                    place = R.string.error_place_required.takeIf { draft.place.isBlank() },
                    authority = R.string.error_authority_required.takeIf { draft.authority == null },
                )
                if (errors != PetitionErrors()) return local.update { it.copy(errors = errors) }
                goTo(3)
            }
            4 -> generate(draft, locale)
            else -> goTo(local.value.step + 1)
        }
    }

    /** Atrás: `false` si ya está en el paso 1 y la pantalla debe salir del flujo. */
    fun back(): Boolean {
        val step = local.value.step
        if (step <= 1) return false
        goTo(step - 1)
        return true
    }

    /** "Editar" hechos en la revisión. */
    fun editFacts() = goTo(2)

    /** "Editar" juez, accionado y derechos en la revisión de la tutela. */
    fun editParties() = goTo(1)

    fun saveDraft() {
        if (uiState.value.isGuest) return local.update { it.copy(showAccountPrompt = true) }
        petitions.saveDraft()
        local.update { it.copy(draftSaved = true) }
    }

    fun dismissAccountPrompt() = local.update { it.copy(showAccountPrompt = false) }
    fun onGeneratedHandled() = local.update { it.copy(generated = false) }

    /** Revisa el paso 4 y genera el PDF. */
    private fun generate(draft: PetitionDraft, locale: Locale) {
        val errors = PetitionErrors(
            name = R.string.error_name_required.takeIf { draft.name.isBlank() },
            phone = when {
                draft.phone.isEmpty() -> R.string.error_phone_required
                !AuthValidation.isValidPhone(draft.phone) -> R.string.error_phone_invalid
                else -> null
            },
            contact = when (draft.channel) {
                ReplyChannel.Email -> R.string.error_email_invalid.takeIf { !AuthValidation.isValidEmail(draft.email) }
                ReplyChannel.WhatsApp -> R.string.error_phone_invalid.takeIf { !AuthValidation.isValidPhone(draft.whatsapp) }
                ReplyChannel.Address -> R.string.error_reply_address_required.takeIf { draft.address.isBlank() }
            },
            authorize = R.string.error_authorize_required.takeIf { !draft.authorized },
            sworn = R.string.error_sworn_required.takeIf { draft.isTutela && !draft.sworn },
        )
        if (errors != PetitionErrors()) return local.update { it.copy(errors = errors) }

        local.update { it.copy(generating = true, generateFailed = false) }
        viewModelScope.launch {
            val result = petitions.generate(locale)
            local.update { it.copy(generating = false, generateFailed = result.isFailure, generated = result.isSuccess) }
        }
    }

    /** Cambia de paso y lo guarda por si el sistema cierra la app. */
    private fun goTo(step: Int) {
        savedState[KEY_STEP] = step
        local.update { it.copy(step = step, errors = PetitionErrors(), draftSaved = false, generateFailed = false) }
    }

    /** Cambia el borrador y limpia el error del campo editado. */
    private fun edit(
        clearError: (PetitionErrors) -> PetitionErrors = { it },
        transform: (PetitionDraft) -> PetitionDraft,
    ) {
        petitions.update(transform)
        local.update { it.copy(errors = clearError(it.errors), draftSaved = false) }
    }

    private data class LocalState(
        val step: Int,
        val errors: PetitionErrors = PetitionErrors(),
        val generating: Boolean = false,
        val generateFailed: Boolean = false,
        val draftSaved: Boolean = false,
        val showAccountPrompt: Boolean = false,
        val generated: Boolean = false,
    )

    /** Listas editables de la petición libre: siempre queda al menos un renglón. */
    private fun List<String>.set(index: Int, value: String) = mapIndexed { i, old -> if (i == index) value else old }
    private fun List<String>.add() = if (size < PetitionDraft.MAX_ITEMS) this + "" else this
    private fun List<String>.remove(index: Int) = filterIndexed { i, _ -> i != index }.ifEmpty { listOf("") }

    companion object {
        private const val KEY_STEP = "step"
        private const val KEY_STARTED = "started"

        val Factory = hakiViewModelFactory { container, savedState ->
            PetitionViewModel(container.petitionRepository, container.sessionRepository, savedState)
        }
    }
}
