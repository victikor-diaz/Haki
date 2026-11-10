package com.haki.data.ai

import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.haki.data.firebase.FirebaseBackend
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** Se agotó el cupo gratuito de hoy en todos los modelos: no sirve reintentar enseguida. */
class AiLimitReachedException(cause: Throwable) : Exception(cause.message, cause)

/** Mensaje de la conversación que se le pasa a la IA. */
class AiMessage(val fromUser: Boolean, val text: String)

/** Foto (JPEG) o PDF de la respuesta de una entidad. */
class AiAttachment(val mimeType: String, val bytes: ByteArray)

/**
 * La IA de Haki. Las dos operaciones devuelven JSON con la forma de [HakiPrompts]: los
 * repositorios lo decodifican a sus tarjetas.
 */
interface HakiAi {
    suspend fun reply(history: List<AiMessage>, locale: String): JsonElement

    suspend fun explain(
        petition: Map<String, Any?>,
        responseText: String,
        attachments: List<AiAttachment>,
        locale: String,
    ): JsonElement
}

/**
 * Gemini a través de Firebase AI Logic (Gemini Developer API). Funciona en el plan gratuito
 * Spark y sin clave dentro de la app. Es la opción del prototipo.
 *
 * En el plan gratuito Google puede usar las conversaciones para mejorar sus productos:
 * para casos reales pasa a la capa de pago o a [CloudFunctionsHakiAi] (OpenAI).
 */
class GeminiHakiAi(modelNames: List<String> = MODELS) : HakiAi {

    private val ai = Firebase.ai(backend = GenerativeBackend.googleAI())

    // Un modelo por entrada de [modelNames]: cada uno tiene su propio cupo diario.
    private val chatModels = modelNames.map { name ->
        ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = JSON_MIME
                responseSchema = ChatSchema
                thinkingConfig = Thinking
            },
            systemInstruction = content { text(HakiPrompts.CHAT) },
        )
    }

    private val explainModels = modelNames.map { name ->
        ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = JSON_MIME
                responseSchema = ExplainSchema
                thinkingConfig = Thinking
            },
            systemInstruction = content { text(HakiPrompts.EXPLAIN) },
        )
    }

    override suspend fun reply(history: List<AiMessage>, locale: String): JsonElement {
        val turns = history.filter { it.text.isNotBlank() }.map { message ->
            content(role = if (message.fromUser) "user" else "model") { text(message.text) }
        }
        val withLanguage = turns.dropLast(1) + content("user") {
            text(history.last().text)
            text(HakiPrompts.languageNote(locale))
        }
        return parse(firstAvailable(chatModels) { it.generateContent(withLanguage) })
    }

    override suspend fun explain(
        petition: Map<String, Any?>,
        responseText: String,
        attachments: List<AiAttachment>,
        locale: String,
    ): JsonElement {
        val request = content("user") {
            text(HakiPrompts.explainRequest(petition, responseText))
            attachments.forEach { inlineData(it.bytes, it.mimeType) }
            text(HakiPrompts.languageNote(locale))
        }
        return parse(firstAvailable(explainModels) { it.generateContent(request) })
    }

    /**
     * Prueba los modelos en orden. Si uno agotó su cupo (429), pasa al siguiente; si todos lo
     * agotaron, lanza [AiLimitReachedException] para que la app lo diga con claridad.
     */
    private suspend fun firstAvailable(
        models: List<GenerativeModel>,
        request: suspend (GenerativeModel) -> GenerateContentResponse,
    ): GenerateContentResponse {
        var limit: QuotaExceededException? = null
        for (model in models) {
            try {
                return withRetry { request(model) }
            } catch (e: QuotaExceededException) {
                Log.w(TAG, "Sin cupo en este modelo, se prueba el siguiente", e)
                limit = e
            }
        }
        throw AiLimitReachedException(checkNotNull(limit))
    }

    /**
     * La capa gratuita a veces responde "saturado" (5xx) o tarda de más: se reintenta un par de
     * veces. El cupo agotado (429) no se reintenta: suele ser el límite del día.
     */
    private suspend fun withRetry(request: suspend () -> GenerateContentResponse): GenerateContentResponse {
        RetryDelaysMillis.forEach { wait ->
            try {
                return request()
            } catch (e: Exception) {
                if (e !is ServerException && e !is RequestTimeoutException) throw e
                Log.w(TAG, "Gemini no respondió, se reintenta en $wait ms", e)
                delay(wait)
            }
        }
        return request()
    }

    /** El esquema pide JSON, pero a veces llega envuelto en ```json …```. */
    private fun parse(response: GenerateContentResponse): JsonElement {
        val text = checkNotNull(response.text) { "Respuesta vacía: ${response.candidates.firstOrNull()?.finishReason}" }
        return Json.parseToJsonElement(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```"))
    }

    companion object {
        /**
         * Primero Flash-Lite: en la capa sin costo tiene muchas más consultas por día que Flash
         * (que solo permite 20 en todo el proyecto) y responde rápido. Flash queda de respaldo.
         */
        val MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.5-flash")
        private const val JSON_MIME = "application/json"
        private const val TAG = "HakiAi"
        private val RetryDelaysMillis = listOf(1_500L, 4_000L)

        // Razonamiento bajo: con preguntas largas el nivel por defecto tardaba 20 s o más
        // (más fácil de abandonar o cortar); en bajo responde en 4–8 s con la misma estructura.
        private val Thinking = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }

        private val Hint = Schema.obj(mapOf("title" to Schema.string(), "body" to Schema.string()))

        private val ChatSchema = Schema.obj(
            properties = mapOf(
                "text" to Schema.string(),
                "card" to Schema.obj(
                    mapOf("title" to Schema.string(), "steps" to Schema.array(Schema.string())),
                ),
                "urgency" to Hint,
                "source" to Hint,
                "followUp" to Schema.string(),
                "offersPetition" to Schema.boolean(),
                "offersTutela" to Schema.boolean(),
            ),
            optionalProperties = listOf("card", "urgency", "source", "followUp"),
        )

        private val ExplainSchema = Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(),
                "decisions" to Schema.array(Hint),
                "steps" to Schema.array(Schema.string()),
                "deadline" to Hint,
            ),
            optionalProperties = listOf("deadline"),
        )
    }
}

/**
 * OpenAI por medio de las Cloud Functions de `functions/` (necesita el plan Blaze y la clave en
 * `OPENAI_API_KEY`). Para usarla, cámbiala en `AppContainer`.
 */
class CloudFunctionsHakiAi(private val backend: FirebaseBackend) : HakiAi {

    override suspend fun reply(history: List<AiMessage>, locale: String): JsonElement = backend.call(
        "hakiChat",
        mapOf(
            "messages" to history.map { mapOf("role" to if (it.fromUser) "user" else "assistant", "text" to it.text) },
            "locale" to locale,
        ),
    )

    override suspend fun explain(
        petition: Map<String, Any?>,
        responseText: String,
        attachments: List<AiAttachment>,
        locale: String,
    ): JsonElement = backend.call(
        "explainResponse",
        mapOf(
            "locale" to locale,
            "petition" to petition,
            "responseText" to responseText,
            "attachments" to attachments.map {
                mapOf(
                    "type" to if (it.mimeType == "application/pdf") "pdf" else "image",
                    "data" to "data:${it.mimeType};base64," + Base64.encodeToString(it.bytes, Base64.NO_WRAP),
                )
            },
        ),
    )
}
