// ============================================================================
//  Panda Fit - Novedades029Test.kt
//  0.2.9: codigo de barras con Open Food Facts y comidas/peso a Health Connect.
//  Las respuestas JSON de abajo tienen la forma real de la API (comprobada el
//  2026-12-05 con Nutella 3017620422003 y Coca-Cola 5449000000996).
// ============================================================================
package com.pandafit.app

import androidx.health.connect.client.records.MealType
import com.pandafit.app.data.OpenFoodFacts
import com.pandafit.app.data.ProductoOFF
import com.pandafit.app.data.ResultadoOFF
import com.pandafit.app.data.TipoComida
import com.pandafit.app.health.EnvioHealthConnect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Novedades029Test {

    private val cocaCola = """
        {"code":"5449000000996","product":{"product_name":"Coca-Cola Original","serving_size":"1 portion (330 ml)",
        "serving_quantity":330,"nutriments":{"energy-kcal_100g":44,"energy-kcal_serving":145,"carbohydrates_100g":10.9,
        "carbohydrates_serving":36,"fat_100g":0,"proteins_100g":0}},"status":1,"status_verbose":"product found"}
    """.trimIndent()

    @Test
    fun `codigos validos`() {
        assertTrue(OpenFoodFacts.codigoValido("5449000000996"))
        assertTrue(OpenFoodFacts.codigoValido("12345678"))
        assertFalse(OpenFoodFacts.codigoValido("1234567"))
        assertFalse(OpenFoodFacts.codigoValido("https://ejemplo.com"))
        assertFalse(OpenFoodFacts.codigoValido("123456789012345"))
    }

    @Test
    fun `lee un producto real con porcion`() {
        val r = OpenFoodFacts.interpretar("5449000000996", cocaCola)
        assertTrue(r is ResultadoOFF.Encontrado)
        val p = (r as ResultadoOFF.Encontrado).producto
        assertEquals("Coca-Cola Original", p.nombre)
        assertEquals(44.0, p.kcal100!!, 0.001)
        assertEquals(330.0, p.porcionG!!, 0.001)
        assertEquals("1 portion (330 ml)", p.porcionTexto)
        // Una lata: 44 * 3,3 = 145,2 -> 145 kcal y 36 g de carbohidratos.
        val e = p.paraGramos(330.0)!!
        assertEquals(145, e.kcal)
        assertEquals(36, e.carbohidratosG)
        assertEquals(0, e.grasasG)
        assertEquals("Coca-Cola Original", e.plato)
        assertTrue(e.nota!!.startsWith("Open Food Facts"))
    }

    @Test
    fun `no encontrado y respuestas raras`() {
        assertEquals(
            ResultadoOFF.NoEncontrado,
            OpenFoodFacts.interpretar("00000000", """{"code":"00000000","status":0,"status_verbose":"no code or invalid code"}""")
        )
        assertEquals(ResultadoOFF.NoEncontrado, OpenFoodFacts.interpretar("12345678", "<html>error</html>"))
        // Sin nombre: usa la marca; sin kcal por 100 g pero con porcion: se calcula.
        val r = OpenFoodFacts.interpretar(
            "12345678",
            """{"status":1,"product":{"brands":"Marca X, Otra","serving_quantity":"40","nutriments":{"energy-kcal_serving":"200"}}}"""
        ) as ResultadoOFF.Encontrado
        assertEquals("Marca X", r.producto.nombre)
        assertEquals(500.0, r.producto.kcalPor100()!!, 0.001)
        assertEquals(100, r.producto.paraGramos(20.0)!!.kcal)
    }

    @Test
    fun `sin kcal no se inventa nada`() {
        val p = ProductoOFF("12345678", "Agua", null, null, null, null, null, null, null)
        assertNull(p.kcalPor100())
        assertNull(p.paraGramos(500.0))
        assertNull(ProductoOFF("12345678", "Pan", 250.0, 9.0, 49.0, 3.2, null, null, null).paraGramos(0.0))
    }

    @Test
    fun `tipo de comida para Health Connect`() {
        assertEquals(MealType.MEAL_TYPE_BREAKFAST, EnvioHealthConnect.tipoHc(TipoComida.DESAYUNO))
        assertEquals(MealType.MEAL_TYPE_LUNCH, EnvioHealthConnect.tipoHc(TipoComida.ALMUERZO))
        assertEquals(MealType.MEAL_TYPE_SNACK, EnvioHealthConnect.tipoHc(TipoComida.MERIENDA))
        assertEquals(MealType.MEAL_TYPE_DINNER, EnvioHealthConnect.tipoHc(TipoComida.CENA))
        assertEquals(2, EnvioHealthConnect.permisosExtra.size)
    }
}
