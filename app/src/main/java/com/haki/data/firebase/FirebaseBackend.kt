package com.haki.data.firebase

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.firestore
import com.google.firebase.functions.functions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Acceso a Firebase: Auth (cuentas e invitados anónimos), Firestore (datos de cada persona en
 * `users/{uid}`) y Cloud Functions (la IA de Haki, que guarda la clave de OpenAI en el servidor).
 */
class FirebaseBackend {
    val auth: FirebaseAuth = Firebase.auth
    private val firestore = Firebase.firestore
    private val functions = Firebase.functions(REGION)

    /** uid de quien usa la app, o `null` sin sesión. Emite al entrar, salir o cambiar de cuenta. */
    val uid: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /** La IA exige sesión: si la persona aún no tiene una, entra como invitada (anónima). */
    suspend fun ensureSignedIn(): String =
        auth.currentUser?.uid ?: checkNotNull(auth.signInAnonymously().await().user).uid

    fun userCollection(uid: String, name: String): CollectionReference =
        firestore.collection(USERS).document(uid).collection(name)

    fun userDocument(uid: String) = firestore.collection(USERS).document(uid)

    /** Llama una función de Haki y devuelve su respuesta como JSON. */
    suspend fun call(function: String, data: Map<String, Any?>): JsonElement {
        ensureSignedIn()
        val result = functions.getHttpsCallable(function).call(data).await()
        return result.getData().toJson()
    }

    companion object {
        /** Debe coincidir con la región de `functions/src/index.ts`. */
        const val REGION = "us-central1"
        const val USERS = "users"

        /** `true` cuando el proyecto trae `google-services.json` y Firebase arrancó. */
        fun isConfigured(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    }
}

/** Convierte lo que devuelve Cloud Functions (mapas, listas y primitivos) a JSON para decodificarlo. */
private fun Any?.toJson(): JsonElement = when (this) {
    null -> JsonNull
    is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJson() })
    is List<*> -> JsonArray(map { it.toJson() })
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    else -> JsonPrimitive(toString())
}
