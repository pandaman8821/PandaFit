// ============================================================================
//  Panda Fit - PandaDb.kt
//  0.3.4: BASE DE DATOS LOCAL (Room = SQLite oficial de Android).
//  Fase 1: solo el ARCHIVO DE DIAS (una fila por dia). Cada fila guarda la
//  fecha y el resumen del dia en JSON: asi el formato puede crecer (campos
//  nuevos) sin migraciones de esquema, y la fecha queda como clave para
//  buscar por rangos.
//  Fase 2 (pendiente): comidas, peso y entrenos.
// ============================================================================
package com.pandafit.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity(tableName = "dias")
data class DiaEntity(
    /** yyyy-MM-dd */
    @PrimaryKey val fecha: String,
    /** ResumenDia en JSON. */
    val datos: String
)

@Dao
interface DiaDao {
    @Query("SELECT * FROM dias ORDER BY fecha")
    suspend fun todos(): List<DiaEntity>

    @Query("SELECT * FROM dias WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha")
    suspend fun entre(desde: String, hasta: String): List<DiaEntity>

    @Query("SELECT COUNT(*) FROM dias")
    suspend fun cuantos(): Int

    @Upsert
    suspend fun guardar(dia: DiaEntity)

    @Upsert
    suspend fun guardarTodos(dias: List<DiaEntity>)
}

@Database(entities = [DiaEntity::class], version = 1, exportSchema = true)
abstract class PandaDb : RoomDatabase() {
    abstract fun dias(): DiaDao

    companion object {
        const val NOMBRE = "panda_fit.db"

        @Volatile private var instancia: PandaDb? = null

        fun get(context: Context): PandaDb = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, PandaDb::class.java, NOMBRE)
                .build().also { instancia = it }
        }
    }
}
