// Chat: enviar, reintentar lo que falló sin conexión y borrar.
package com.haki.data.chat

import com.haki.data.network.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeChatRepositoryTest {

    private val online = MutableStateFlow(true)
    private val network = object : NetworkMonitor {
        override val isOnline = online
    }
    private val repository = FakeChatRepository(network, latencyMillis = 0)

    @Test
    fun send_online_addsMessageAndReplyWithPetitionOffer() = runBlocking {
        assertEquals(SendResult.Sent, repository.send("  Me quitaron la mercancía  "))
        val messages = repository.messages.value
        assertEquals(2, messages.size)
        assertEquals("Me quitaron la mercancía", (messages[0] as ChatMessage.FromUser).text)
        val reply = messages[1] as ChatMessage.FromHaki
        assertTrue(reply.details?.offersPetition == true)
    }

    @Test
    fun send_offline_marksFailed_thenRetrySucceeds() = runBlocking {
        online.value = false
        assertEquals(SendResult.Offline, repository.send("Hola"))
        val failed = repository.messages.value.single() as ChatMessage.FromUser
        assertTrue(failed.failed)

        online.value = true
        assertEquals(SendResult.Sent, repository.retry(failed.id))
        val messages = repository.messages.value
        assertEquals(false, (messages[0] as ChatMessage.FromUser).failed)
        assertTrue(messages[1] is ChatMessage.FromHaki)
    }

    @Test
    fun clear_emptiesConversationAndRestartsScript() = runBlocking {
        repository.send("Uno")
        repository.send("Dos")
        repository.clear()
        assertTrue(repository.messages.value.isEmpty())

        repository.send("De nuevo")
        val first = repository.messages.value[1] as ChatMessage.FromHaki
        val second = FakeChatRepository(network, 0).apply { send("x") }.messages.value[1] as ChatMessage.FromHaki
        assertEquals(second.text, first.text)
    }
}
