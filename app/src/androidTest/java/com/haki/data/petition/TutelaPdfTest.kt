package com.haki.data.petition

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.haki.data.appLocale
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

/**
 * Genera en el dispositivo el PDF de dos tutelas de ejemplo (una escrita desde cero contra una
 * EPS, con medida provisional, y otra precargada desde una petición sin respuesta) para revisar
 * el formato. Quedan en la carpeta de archivos externos de la app (Android/data/com.haki/files).
 */
@RunWith(AndroidJUnit4::class)
class TutelaPdfTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale = context.appLocale()
    private val date = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 9, 20, 30) }.timeInMillis

    @Test
    fun tutelaWrittenFromScratch() {
        val draft = PetitionDraft(
            kind = DocumentKind.Tutela,
            entityText = "Salud Total EPS",
            privateEntity = true,
            entityContact = "notificacionesjudiciales@saludtotal.com.co",
            rights = setOf(FundamentalRight.Health, FundamentalRight.Life, FundamentalRight.MinimumLiving),
            customFacts = listOf(
                "Estoy afiliada a Salud Total EPS en el régimen contributivo.",
                "El 2 de octubre de 2026 mi médico tratante me ordenó una cirugía de columna por una hernia discal que me impide caminar.",
                "La EPS negó la autorización el 20 de octubre de 2026 con el argumento de que el procedimiento no está priorizado.",
                "Desde entonces no he podido trabajar y vivo de lo que gano como vendedora.",
            ),
            customRequests = listOf(
                "Que se ORDENE a Salud Total EPS que, en un término máximo de cuarenta y ocho (48) horas, autorice y programe la cirugía ordenada por mi médico tratante.",
                "Que se ORDENE a Salud Total EPS brindarme tratamiento integral para mi diagnóstico.",
            ),
            provisionalMeasure = "Que se ordene a Salud Total EPS autorizar de inmediato la cirugía mientras se decide de fondo esta acción.",
            annexNotes = listOf("Orden médica del 2 de octubre de 2026.", "Respuesta de la EPS del 20 de octubre de 2026."),
            name = "María Rodríguez Pérez",
            phone = "3001234567",
            email = "maria.rodriguez@email.com",
            idNumber = "52123456",
            idCity = "Bogotá D.C.",
            sworn = true,
            authorized = true,
        )
        save(draft, "TUT-261109-2030")
    }

    @Test
    fun tutelaFromUnansweredPetition() {
        val petition = PetitionDraft(
            dateUtcMillis = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { clear(); set(2026, Calendar.SEPTEMBER, 20) }.timeInMillis,
            place = "Av. Jiménez con carrera 7",
            entityText = "Secretaría Distrital de Gobierno",
            name = "Juan Gómez",
            phone = "3109876543",
            email = "juan.gomez@email.com",
            idNumber = "80123456",
            authorized = true,
        )
        val filed = Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 24, 10, 15) }.timeInMillis
        val draft = PetitionText(context.resources, locale).tutelaFrom(petition, "HAK-260924-1015", filed)
            .copy(sworn = true)
        assertTrue(draft.isTutela)
        assertTrue(draft.facts.size >= 2)
        save(draft, "TUT-261109-2031")
    }

    private fun save(draft: PetitionDraft, number: String) {
        val pdf = PetitionPdfGenerator(context).generate(draft, number, locale, date)
        val out = context.getExternalFilesDir(null)!!.resolve("$number.pdf")
        pdf.copyTo(out, overwrite = true)
        assertTrue(out.length() > 0)
    }
}
