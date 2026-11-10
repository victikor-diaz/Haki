package com.haki.data.petition

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withTranslation
import androidx.core.net.toUri
import com.haki.R
import java.io.File
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Genera el PDF de la petición o de la tutela en el teléfono, sin internet: una página de texto (o más si el
 * relato es largo) y una página por cada foto anexa. Las fotos se reducen al cargarlas para no
 * agotar la memoria en teléfonos de gama baja.
 */
class PetitionPdfGenerator(private val context: Context) {

    /** [dateMillis]: fecha que lleva el documento (la original cuando se vuelve a descargar). */
    fun generate(draft: PetitionDraft, number: String, locale: Locale, dateMillis: Long): File {
        val res = context.resources
        val text = PetitionText(res, locale)
        val regular = ResourcesCompat.getFont(context, R.font.atkinson_hyperlegible_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.atkinson_hyperlegible_bold) ?: Typeface.DEFAULT_BOLD
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = regular; textSize = BODY_SIZE; color = Color.BLACK }
        val heading = TextPaint(body).apply { typeface = bold }
        val small = TextPaint(body).apply { textSize = SMALL_SIZE; color = Color.DKGRAY }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.8f; color = Color.BLACK }

        val doc = Doc(res, body, heading)
        if (draft.isTutela) doc.tutela(draft, text, locale, dateMillis) else doc.petition(draft, text, locale, dateMillis)
        val blocks = doc.blocks
        val footer = res.getString(if (draft.isTutela) R.string.pdf_footer_tutela else R.string.pdf_footer, number)

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var y = MARGIN
            val width = PAGE_WIDTH - 2 * MARGIN.toInt()
            val layouts = blocks.map { block ->
                val inner = width - (if (block.number != null) INDENT else 0f).toInt() - (if (block.boxed) 2 * BOX_PADDING else 0f).toInt()
                layout(block.text, block.paint, inner, block.centered)
            }
            fun height(i: Int) = layouts[i].height + if (blocks[i].boxed) 2 * BOX_PADDING else 0f
            for ((i, block) in blocks.withIndex()) {
                val layout = layouts[i]
                // Un título no se queda solo al final de la página: baja con el bloque que lo sigue.
                var needed = height(i)
                var j = i
                while (blocks[j].keepWithNext && j + 1 < blocks.size) {
                    needed += blocks[j].gapAfter + height(j + 1)
                    j++
                }
                if (y + needed > PAGE_HEIGHT - MARGIN - FOOTER_SPACE && y > MARGIN) {
                    drawFooter(page.canvas, footer, small, width)
                    document.finishPage(page)
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++pageNumber).create())
                    y = MARGIN
                }
                if (block.boxed && y > MARGIN) y += BOX_SPACE_BEFORE
                val canvas = page.canvas
                when {
                    block.boxed -> {
                        canvas.drawRect(MARGIN, y, MARGIN + width, y + height(i), boxPaint)
                        canvas.withTranslation(MARGIN + BOX_PADDING, y + BOX_PADDING) { layout.draw(this) }
                    }
                    block.number != null -> {
                        canvas.drawText(block.number, MARGIN + NUMBER_INSET, y - block.paint.fontMetrics.ascent, block.paint)
                        canvas.withTranslation(MARGIN + INDENT, y) { layout.draw(this) }
                    }
                    else -> canvas.withTranslation(MARGIN, y) { layout.draw(this) }
                }
                y += height(i) + block.gapAfter
            }
            drawFooter(page.canvas, footer, small, width)
            document.finishPage(page)

            draft.photos.forEachIndexed { index, uri ->
                val annex = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++pageNumber).create())
                val title = layout(res.getString(R.string.pdf_annex_title, index + 1), heading, width)
                annex.canvas.withTranslation(MARGIN, MARGIN) { title.draw(this) }
                loadScaled(uri.toUri())?.let { bitmap ->
                    val top = MARGIN + title.height + SMALL_GAP
                    val maxW = width.toFloat()
                    val maxH = PAGE_HEIGHT - top - MARGIN - FOOTER_SPACE
                    val scale = min(maxW / bitmap.width, maxH / bitmap.height)
                    val dest = RectF(MARGIN, top, MARGIN + bitmap.width * scale, top + bitmap.height * scale)
                    annex.canvas.drawBitmap(bitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                    bitmap.recycle()
                }
                drawFooter(annex.canvas, footer, small, width)
                document.finishPage(annex)
            }

            val folder = File(context.cacheDir, PDF_FOLDER).apply { mkdirs() }
            val file = File(folder, "$number.pdf")
            file.outputStream().use(document::writeTo)
            return file
        } finally {
            document.close()
        }
    }

    private fun layout(text: String, paint: TextPaint, width: Int, centered: Boolean = false): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, LINE_SPACING)
            .build()

    private fun drawFooter(canvas: Canvas, footer: String, paint: TextPaint, width: Int) {
        val layout = layout(footer, paint, width)
        canvas.withTranslation(MARGIN, PAGE_HEIGHT - MARGIN - layout.height) { layout.draw(this) }
    }

    /** Carga la foto con el tamaño justo para la página (máx. ~1200 px de lado). */
    private fun loadScaled(uri: Uri): Bitmap? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_PHOTO_SIDE || bounds.outHeight / (sample * 2) >= MAX_PHOTO_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()

    /**
     * Estructura del modelo de derecho de petición: encabezado, asunto, HECHOS, PETICIONES,
     * FUNDAMENTOS JURÍDICOS, ANEXOS, NOTIFICACIONES y firma.
     */
    private fun Doc.petition(draft: PetitionDraft, text: PetitionText, locale: Locale, dateMillis: Long) {
        val name = draft.name.trim().uppercase(locale)
        add(res.getString(R.string.pdf_place_date, text.localDate(dateMillis)))
        add(res.getString(R.string.pdf_addressee, text.addressee(draft).uppercase(locale)), heading)
        add(res.getString(R.string.pdf_subject, text.subject(draft).uppercase(locale)), heading)
        add(res.getString(R.string.pdf_intro, name, text.identity(draft)))
        title(R.string.pdf_facts_title)
        numbered(if (draft.isFree) draft.facts else text.factList(draft))
        add(res.getString(R.string.pdf_requests_intro))
        title(R.string.pdf_request_title)
        add(res.getString(R.string.pdf_requests_lead), gapAfter = SMALL_GAP)
        numbered(if (draft.isFree) draft.requests else text.requests(draft.goal))
        title(R.string.pdf_basis_title)
        val toPrivate = draft.privateEntity && draft.isFree
        subtitle(res.getString(if (toPrivate) R.string.pdf_basis_petition_private_title else R.string.pdf_basis_petition_title))
        add(res.getString(R.string.pdf_basis_petition_1))
        if (toPrivate) add(res.getString(R.string.pdf_basis_petition_private))
        add(res.getString(R.string.pdf_basis_petition_2))
        add(res.getString(R.string.pdf_basis_petition_3))
        // Un párrafo por tema, en el orden del enum; cada uno cita su norma.
        LegalTopic.entries.filter { it in draft.legalTopics }.forEach { topic ->
            val (titleRes, bodyRes) = TopicBasis.getValue(topic)
            subtitle(res.getString(titleRes))
            add(res.getString(bodyRes))
        }
        val annexes = annexes(draft)
        if (annexes.isNotEmpty()) {
            title(R.string.pdf_annexes_title)
            add(res.getString(R.string.pdf_annexes_intro), gapAfter = SMALL_GAP)
            numbered(annexes)
        }
        title(R.string.pdf_notify_title)
        val channel = text.channelName(draft.channel).lowercase(locale)
        add(res.getString(R.string.pdf_notify_body, channel, text.contact(draft), text.formatPhone(draft.phone)), gapAfter = SIGNATURE_SPACE)
        add(res.getString(R.string.pdf_signature), gapAfter = SIGNATURE_SPACE, keepWithNext = true)
        signature(draft, text, name)
    }

    /**
     * Estructura de la acción de tutela (art. 14 del Decreto 2591 de 1991 y los escritos que
     * reciben los juzgados): juez, referencia, HECHOS, DERECHOS VULNERADOS, PRETENSIONES, MEDIDA
     * PROVISIONAL (si se pide), FUNDAMENTOS DE DERECHO, PRUEBAS, JURAMENTO, NOTIFICACIONES y firma.
     */
    private fun Doc.tutela(draft: PetitionDraft, text: PetitionText, locale: Locale, dateMillis: Long) {
        val name = draft.name.trim().uppercase(locale)
        val entity = text.addressee(draft).uppercase(locale)
        val rightsShort = text.join(draft.orderedRights.map(text::rightLabel)).uppercase(locale)
        add(res.getString(R.string.pdf_place_date, text.localDate(dateMillis)))
        add(res.getString(R.string.pdf_tutela_addressee, text.court(draft).uppercase(locale)), heading)
        add(res.getString(R.string.pdf_tutela_reference, name, entity, rightsShort), heading)
        add(res.getString(R.string.pdf_tutela_intro, name, text.identity(draft), entity, text.rightsPhrase(draft)))
        title(R.string.pdf_facts_title)
        numbered(draft.facts)
        title(R.string.pdf_tutela_rights_title)
        draft.orderedRights.forEach { right ->
            subtitle(text.rightTitle(right))
            add(text.rightBasis(right))
        }
        title(R.string.pdf_tutela_requests_title)
        add(res.getString(R.string.pdf_tutela_requests_lead), gapAfter = SMALL_GAP)
        numbered(text.tutelaRequests(draft))
        val measure = draft.provisionalMeasure.trim()
        if (measure.isNotEmpty()) {
            title(R.string.pdf_tutela_measure_title)
            add(res.getString(R.string.pdf_tutela_measure_body, measure))
        }
        title(R.string.pdf_tutela_basis_title)
        subtitle(res.getString(R.string.pdf_tutela_basis_procedure_title))
        add(res.getString(R.string.pdf_tutela_basis_procedure_1))
        if (draft.privateEntity) add(res.getString(R.string.pdf_tutela_basis_private))
        add(res.getString(R.string.pdf_tutela_basis_procedure_2))
        subtitle(res.getString(R.string.pdf_tutela_basis_court_title))
        add(res.getString(R.string.pdf_tutela_basis_court))
        title(R.string.pdf_tutela_evidence_title)
        val evidence = annexes(draft)
        if (evidence.isEmpty()) {
            add(res.getString(R.string.pdf_tutela_evidence_none))
        } else {
            add(res.getString(R.string.pdf_tutela_evidence_intro), gapAfter = SMALL_GAP)
            numbered(evidence)
        }
        title(R.string.pdf_tutela_oath_title)
        add(res.getString(R.string.pdf_tutela_oath))
        title(R.string.pdf_notify_title)
        val channel = text.channelName(draft.channel).lowercase(locale)
        add(res.getString(R.string.pdf_tutela_notify_plaintiff, channel, text.contact(draft), text.formatPhone(draft.phone)), gapAfter = SMALL_GAP)
        val entityContact = draft.entityContact.trim()
        add(
            if (entityContact.isEmpty()) {
                res.getString(R.string.pdf_tutela_notify_defendant_blank, entity)
            } else {
                res.getString(R.string.pdf_tutela_notify_defendant, entity, entityContact)
            },
            gapAfter = SIGNATURE_SPACE,
        )
        add(res.getString(R.string.pdf_tutela_signature), gapAfter = SIGNATURE_SPACE, keepWithNext = true)
        signature(draft, text, name)
    }

    /** Anexos escritos y una línea por foto (cada foto va en su propia página al final). */
    private fun Doc.annexes(draft: PetitionDraft): List<String> =
        draft.annexes + draft.photos.indices.map { res.getString(R.string.pdf_annex_item, it + 1) }

    /** Firma: sin número de documento, la línea queda en blanco para escribirlo a mano al firmar. */
    private fun Doc.signature(draft: PetitionDraft, text: PetitionText, name: String) {
        val lines = buildList {
            add(res.getString(R.string.pdf_signature_line))
            add(name)
            add(text.signatureId(draft))
            if (draft.channel == ReplyChannel.Email) add(res.getString(R.string.pdf_signature_email, draft.email.trim()))
            add(res.getString(R.string.pdf_signature_phone, text.formatPhone(draft.phone)))
        }
        add(lines.joinToString("\n"), heading)
    }

    /** Bloques del documento en orden, con la numeración de secciones (I., II.…) y subtítulos (A., B.…). */
    private class Doc(val res: Resources, val body: TextPaint, val heading: TextPaint) {
        val blocks = mutableListOf<Block>()
        private var section = 0
        private var letter = 'A'

        fun add(text: String, paint: TextPaint = body, gapAfter: Float = PARAGRAPH_GAP, keepWithNext: Boolean = false) {
            blocks += Block(text, paint, gapAfter = gapAfter, keepWithNext = keepWithNext)
        }

        /** Sección en recuadro con número romano (I. HECHOS, II. PETICIONES…), como el modelo. */
        fun title(id: Int) {
            blocks += Block(
                "${Roman[section++]}.   ${res.getString(id)}", heading,
                gapAfter = PARAGRAPH_GAP, centered = true, boxed = true, keepWithNext = true,
            )
            letter = 'A'
        }

        fun subtitle(text: String) {
            blocks += Block("${letter++}. $text", heading, gapAfter = SMALL_GAP, keepWithNext = true)
        }

        fun numbered(items: List<String>) {
            items.forEachIndexed { i, item -> blocks += Block(item, body, gapAfter = SMALL_GAP, number = "${i + 1}.") }
        }
    }

    private data class Block(
        val text: String,
        val paint: TextPaint,
        val gapAfter: Float = PARAGRAPH_GAP,
        val centered: Boolean = false,
        /** Título de sección dentro de un recuadro. */
        val boxed: Boolean = false,
        val keepWithNext: Boolean = false,
        /** Numeral de lista ("1."), con sangría francesa. */
        val number: String? = null,
    )

    companion object {
        const val PDF_FOLDER = "petitions"

        // A4 en puntos PDF (1/72 de pulgada).
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 56f
        private const val BODY_SIZE = 11f
        private const val SMALL_SIZE = 8f
        private const val LINE_SPACING = 1.25f
        private const val PARAGRAPH_GAP = 14f
        private const val SMALL_GAP = 6f
        private const val SIGNATURE_SPACE = 36f
        private const val FOOTER_SPACE = 28f
        private const val MAX_PHOTO_SIDE = 1200
        private const val INDENT = 22f
        private const val NUMBER_INSET = 4f
        private const val BOX_PADDING = 3f
        private const val BOX_SPACE_BEFORE = 8f
        /** Subtítulo y párrafo de FUNDAMENTOS JURÍDICOS por tema. */
        private val TopicBasis = mapOf(
            LegalTopic.Police to (R.string.pdf_basis_process_title to R.string.pdf_basis_process_1),
            LegalTopic.Vendors to (R.string.pdf_basis_vendors_title to R.string.pdf_basis_vendors_1),
            LegalTopic.Work to (R.string.pdf_basis_work_title to R.string.pdf_basis_work_1),
            LegalTopic.Children to (R.string.pdf_basis_children_title to R.string.pdf_basis_children_1),
            LegalTopic.Data to (R.string.pdf_basis_data_title to R.string.pdf_basis_data_1),
            LegalTopic.Migrants to (R.string.pdf_basis_migrants_title to R.string.pdf_basis_migrants_1),
        )
        private val Roman = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X")

        /**
         * Número interno con fecha y hora: HAK-260925-0941 el 25 de septiembre de 2026 a las 9:41
         * (TUT-260925-0941 si es una tutela). Es el id del caso en Firestore; solo con la fecha, dos
         * peticiones del mismo día se pisaban.
         */
        fun numberFor(date: Date, kind: DocumentKind = DocumentKind.Petition): String =
            (if (kind == DocumentKind.Tutela) "TUT-" else "HAK-") + java.text.SimpleDateFormat("yyMMdd-HHmm", Locale.ROOT).format(date)

        /** Número de una respuesta revisada sin petición hecha en Haki: RES-260925-094112. */
        fun responseNumberFor(date: Date): String =
            "RES-" + java.text.SimpleDateFormat("yyMMdd-HHmmss", Locale.ROOT).format(date)
    }
}
