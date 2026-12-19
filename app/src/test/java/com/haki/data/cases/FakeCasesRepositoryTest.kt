// Casos: explicar una respuesta, con y sin conexión, y borrar todo.
package com.haki.data.cases

import com.haki.data.network.NetworkMonitor
import com.haki.data.petition.PetitionDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeCasesRepositoryTest {

    private val online = MutableStateFlow(true)
    private val repository = FakeCasesRepository(
        object : NetworkMonitor {
            override val isOnline = online
        },
        latencyMillis = 0,
    )
    private val response = CaseResponse(receivedUtcMillis = 0, text = "Respuesta", attachments = emptyList())

    @Test
    fun explain_marksCaseAnswered() = runBlocking {
        repository.upsert(SavedCase("HAK-1", PetitionDraft(), 0, isDraft = false))
        assertEquals(CaseStatus.Open, repository.case("HAK-1")?.status)

        assertEquals(ExplainResult.Explained, repository.explain("HAK-1", response))
        assertEquals(CaseStatus.Answered, repository.case("HAK-1")?.status)
    }

    @Test
    fun explain_offline_keepsCaseOpen() = runBlocking {
        repository.upsert(SavedCase("HAK-1", PetitionDraft(), 0, isDraft = false))
        online.value = false
        assertEquals(ExplainResult.Offline, repository.explain("HAK-1", response))
        assertNull(repository.case("HAK-1")?.response)
    }

    @Test
    fun explain_unknownCase_fails() = runBlocking {
        assertEquals(ExplainResult.Failed, repository.explain("HAK-404", response))
    }

    @Test
    fun clear_removesEverything() {
        repository.upsert(SavedCase("HAK-1", PetitionDraft(), 0, isDraft = true))
        repository.clear()
        assertEquals(emptyList<SavedCase>(), repository.cases.value)
    }
}
