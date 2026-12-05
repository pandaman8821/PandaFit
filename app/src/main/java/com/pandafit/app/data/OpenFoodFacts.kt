// ============================================================================
//  Panda Fit - OpenFoodFacts.kt
//  0.2.9: PRODUCTO POR CODIGO DE BARRAS con Open Food Facts (base de datos
//  libre, sin clave). Solo se envia el numero del codigo; nada del usuario.
//
//  Comprobado el 2026-12-05 en openfoodfacts.github.io/openfoodfacts-server/api
//  y con consultas reales:
//    * GET https://world.openfoodfacts.org/api/v2/product/{codigo}?fields=...
//      lectura gratis, sin clave; piden un User-Agent propio de la app.
//    * Limite: 15 consultas por minuto e IP (de sobra: una por escaneo).
//    * status 1 = encontrado; 0 = no esta.
//    * nutriments: energy-kcal_100g / _serving, proteins_, carbohydrates_, fat_;
//      serving_size (texto) y serving_quantity (g o ml).
//    * Datos bajo licencia ODbL: la pantalla muestra la atribucion.
// ============================================================================
package com.pandafit.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/** Producto leido de Open Food Facts (valores por 100 g/ml y por porcion si los hay). */
data class ProductoOFF(
    val codigo: String,
    val nombre: String,
    val kcal100: Double?,
    val proteinas100: Double?,
    val carbohidratos100: Double?,
    val grasas100: Double?,
    val porcionTexto: String?,
    val porcionG: Double?,
    val kcalPorcion: Double?
) {
    /** kcal por 100 g; si solo hay dato por porcion, se calcula con su tamano. */
    fun kcalPor100(): Double? = kcal100 ?: if (kcalPorcion != null && porcionG != null && porcionG > 0) kcalPorcion * 100 / porcionG else null

    /** Lo que se apunta para [gramos] g/ml. null si el producto no trae kcal. */
    fun paraGramos(gramos: Double): EstimacionComida? {
        val k = kcalPor100() ?: return null
        if (gramos <= 0) return null
        val f = gramos / 100.0
        return EstimacionComida(
            plato = nombre.take(80),
            kcal = (k * f).roundToInt().coerceIn(1, 5_000),
            proteinasG = proteinas100?.let { (it * f).roundToInt() },
            carbohidratosG = carbohidratos100?.let { (it * f).roundToInt() },
            grasasG = grasas100?.let { (it * f).roundToInt() },
            nota = "Open Food Facts · " + (if (gramos % 1.0 == 0.0) gramos.toInt().toString() else "%.1f".format(gramos)) + " g"
        )
    }
}

sealed class ResultadoOFF {
    data class Encontrado(val producto: ProductoOFF) : ResultadoOFF()
    data object NoEncontrado : ResultadoOFF()
}

object OpenFoodFacts {

    private const val BASE = "https://world.openfoodfacts.org/api/v2/product/"
    private const val CAMPOS = "product_name,brands,serving_size,serving_quantity,nutriments"
    const val WEB = "https://world.openfoodfacts.org"

    /** Codigos de producto validos: solo cifras, de 8 a 14 (EAN-8, UPC, EAN-13, GTIN-14). */
    fun codigoValido(c: String): Boolean = c.length in 8..14 && c.all { it.isDigit() }

    /** Consulta bloqueante: llamala desde Dispatchers.IO. Lanza excepcion si no hay red. */
    fun buscar(codigo: String, versionApp: String): ResultadoOFF {
        require(codigoValido(codigo)) { "Código no válido" }
        val con = URL("$BASE$codigo?fields=$CAMPOS").openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 8_000
            con.readTimeout = 10_000
            // Identificacion que pide Open Food Facts (app + version + contacto publico del proyecto).
            con.setRequestProperty("User-Agent", "PandaFit/$versionApp (https://github.com/pandaman8821/PandaFit)")
            con.setRequestProperty("Accept", "application/json")
            val codigoHttp = con.responseCode
            if (codigoHttp == 404) return ResultadoOFF.NoEncontrado
            if (codigoHttp !in 200..299) throw IllegalStateException("Open Food Facts respondió $codigoHttp")
            val texto = con.inputStream.bufferedReader().use { it.readText() }
            return interpretar(codigo, texto)
        } finally {
            con.disconnect()
        }
    }

    /** Lee la respuesta JSON (funcion pura, se prueba sin red). */
    fun interpretar(codigo: String, texto: String): ResultadoOFF {
        val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrNull() ?: return ResultadoOFF.NoEncontrado
        val status = runCatching { raiz["status"]?.jsonPrimitive?.intOrNull }.getOrNull()
        val p = runCatching { raiz["product"]?.jsonObject }.getOrNull()
        if (status != 1 || p == null) return ResultadoOFF.NoEncontrado
        val n = runCatching { p["nutriments"]?.jsonObject }.getOrNull() ?: JsonObject(emptyMap())
        val nombre = p.texto("product_name")?.trim()?.takeIf { it.isNotEmpty() }
            ?: p.texto("brands")?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Producto $codigo"
        return ResultadoOFF.Encontrado(
            ProductoOFF(
                codigo = codigo,
                nombre = nombre,
                kcal100 = n.numero("energy-kcal_100g"),
                proteinas100 = n.numero("proteins_100g"),
                carbohidratos100 = n.numero("carbohydrates_100g"),
                grasas100 = n.numero("fat_100g"),
                porcionTexto = p.texto("serving_size")?.trim()?.takeIf { it.isNotEmpty() },
                porcionG = p.numero("serving_quantity")?.takeIf { it > 0 },
                kcalPorcion = n.numero("energy-kcal_serving")
            )
        )
    }

    private fun JsonObject.texto(k: String): String? = runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull()

    private fun JsonObject.numero(k: String): Double? = texto(k)?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it >= 0 }
}
