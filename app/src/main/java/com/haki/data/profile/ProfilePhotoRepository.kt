package com.haki.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.haki.data.firebase.FirebaseBackend
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/** Foto de perfil de la cuenta. */
interface ProfilePhotoRepository {
    /** Nula si la persona no ha puesto foto. */
    val photo: StateFlow<ImageBitmap?>

    /** Recorta la imagen en cuadrado, la reduce y la guarda. `false` si no se pudo leer. */
    suspend fun setPhoto(uri: Uri): Boolean
    fun removePhoto()
}

/**
 * Guarda la foto en el teléfono y, con Firebase, en el campo `photo` de `users/{uid}`.
 *
 * Va en Firestore (no en Cloud Storage) porque Storage pide el plan Blaze: a [SIZE] px y en JPEG
 * pesa unos 20–40 KB, muy por debajo del límite de 1 MB de un documento.
 */
class LocalProfilePhotoRepository(
    context: Context,
    private val backend: FirebaseBackend?,
    scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ProfilePhotoRepository {

    private val resolver = context.contentResolver
    private val file = File(context.filesDir, FILE_NAME)
    private val state = MutableStateFlow<ImageBitmap?>(null)
    override val photo: StateFlow<ImageBitmap?> = state.asStateFlow()
    private var uid: String? = null

    init {
        scope.launch {
            if (backend == null) {
                state.value = withContext(io) { readCache() }
                return@launch
            }
            backend.uid.collect { newUid ->
                val previous = uid
                uid = newUid
                // Otra cuenta en el mismo teléfono: la foto anterior no es suya.
                if (previous != null && previous != newUid) clearLocal()
                if (newUid != null) {
                    state.value = withContext(io) { readCache() }
                    download(newUid)
                }
            }
        }
    }

    override suspend fun setPhoto(uri: Uri): Boolean {
        val bytes = withContext(io) { runCatching { squareJpeg(uri) }.getOrNull() } ?: return false
        withContext(io) { file.writeBytes(bytes) }
        state.value = bytes.toImageBitmap()
        uid?.let { uid ->
            // Sin conexión, Firestore la sube cuando vuelva la señal.
            backend?.userDocument(uid)?.set(mapOf(FIELD_PHOTO to Blob.fromBytes(bytes)), SetOptions.merge())
        }
        return true
    }

    override fun removePhoto() {
        clearLocal()
        uid?.let { backend?.userDocument(it)?.update(FIELD_PHOTO, FieldValue.delete()) }
    }

    private suspend fun download(uid: String) {
        val doc = runCatching { backend?.userDocument(uid)?.get()?.await() }.getOrNull() ?: return
        if (this.uid != uid) return
        val bytes = doc.getBlob(FIELD_PHOTO)?.toBytes()
        if (bytes == null) {
            if (doc.exists()) clearLocal()
            return
        }
        withContext(io) { file.writeBytes(bytes) }
        state.value = bytes.toImageBitmap()
    }

    private fun clearLocal() {
        file.delete()
        state.value = null
    }

    private fun readCache(): ImageBitmap? =
        if (file.exists()) runCatching { file.readBytes().toImageBitmap() }.getOrNull() else null

    /** Recorte central cuadrado de [SIZE] px. ImageDecoder respeta la rotación de la cámara. */
    private fun squareJpeg(uri: Uri): ByteArray {
        val source: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                val shortest = minOf(info.size.width, info.size.height)
                if (shortest > SIZE * 2) decoder.setTargetSampleSize(shortest / (SIZE * 2))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
            val shortest = minOf(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply { inSampleSize = maxOf(1, shortest / (SIZE * 2)) }
            resolver.openInputStream(uri)!!.use { checkNotNull(BitmapFactory.decodeStream(it, null, options)) }
        }
        val side = minOf(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
        return ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray()
    }

    private companion object {
        const val FILE_NAME = "profile_photo.jpg"
        const val FIELD_PHOTO = "photo"
        const val SIZE = 320
        const val QUALITY = 85
    }
}

private fun ByteArray.toImageBitmap(): ImageBitmap =
    checkNotNull(BitmapFactory.decodeByteArray(this, 0, size)).asImageBitmap()
