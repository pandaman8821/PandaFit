// ============================================================================
//  Panda Fit - Version041Test.kt
//  0.4.1: el aviso de privacidad nombra todo lo que recibe la IA, en los 6 idiomas.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.PromptBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version041Test {

    @Test
    fun `el aviso nombra edad peso presion oxigeno y comidas en todos los idiomas`() {
        val claves = mapOf(
            "es" to listOf("sexo", "edad", "peso", "sueño", "pulso", "presión", "oxígeno", "comidas", "fotos"),
            "en" to listOf("sex", "age", "weight", "sleep", "heart rate", "blood pressure", "oxygen", "meals", "photos"),
            "pt" to listOf("sexo", "idade", "peso", "sono", "pulso", "pressão", "oxigênio", "refeições", "fotos"),
            "fr" to listOf("sexe", "âge", "poids", "sommeil", "pouls", "tension", "oxygène", "repas", "photos"),
            "it" to listOf("sesso", "età", "peso", "sonno", "battito", "pressione", "ossigeno", "pasti", "foto"),
            "de" to listOf("Geschlecht", "Alter", "Gewicht", "Schlaf", "Puls", "Blutdruck", "Sauerstoff", "Mahlzeiten", "Essensfotos")
        )
        claves.forEach { (idioma, palabras) ->
            val aviso = PromptBuilder.avisoPrivacidad(idioma)
            palabras.forEach { assertTrue("$idioma: falta $it", aviso.contains(it)) }
            assertFalse(aviso.contains("anón", true) || aviso.contains("anon", true))
        }
        assertEquals(6, claves.keys.map { PromptBuilder.avisoPrivacidad(it) }.toSet().size)
    }
}
