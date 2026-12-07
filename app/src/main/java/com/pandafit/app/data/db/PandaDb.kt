// ============================================================================
//  Panda Fit - PandaDb.kt
//  0.3.4: BASE DE DATOS LOCAL (Room = SQLite oficial de Android).
//  Cada fila guarda su clave y el registro en JSON: asi el formato puede
//  crecer (campos nuevos) sin migraciones de esquema, y la clave sirve para
//  buscar y borrar.
//  Fase 1 (0.3.4, version 1): ARCHIVO DE DIAS (una fila por dia).
//  Fase 2 (0.3.5, version 2): COMIDAS, PESO y ENTRENOS. La version 2 solo
//  anade tablas nuevas: Room la aplica sola (AutoMigration) sin tocar "dias".
// ============================================================================
package com.pandafit.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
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

// --- 0.3.5: comidas -----------------------------------------------------------

@Entity(tableName = "comidas", indices = [Index("fecha")])
data class ComidaEntity(
    /** Momento (ms) en que se apunto. */
    @PrimaryKey val id: Long,
    /** yyyy-MM-dd */
    val fecha: String,
    /** Comida en JSON. */
    val datos: String
)

@Dao
interface ComidaDao {
    @Query("SELECT * FROM comidas ORDER BY id")
    suspend fun todas(): List<ComidaEntity>

    @Query("SELECT COUNT(*) FROM comidas")
    suspend fun cuantas(): Int

    @Upsert
    suspend fun guardar(c: ComidaEntity)

    @Upsert
    suspend fun guardarTodas(l: List<ComidaEntity>)

    @Query("DELETE FROM comidas WHERE id = :id")
    suspend fun borrar(id: Long)
}

// --- 0.3.5: peso y medidas (una por dia) ---------------------------------------

@Entity(tableName = "medidas")
data class MedidaEntity(
    /** yyyy-MM-dd */
    @PrimaryKey val fecha: String,
    /** Medida en JSON. */
    val datos: String
)

@Dao
interface MedidaDao {
    @Query("SELECT * FROM medidas ORDER BY fecha")
    suspend fun todas(): List<MedidaEntity>

    @Query("SELECT COUNT(*) FROM medidas")
    suspend fun cuantas(): Int

    @Upsert
    suspend fun guardar(m: MedidaEntity)

    @Upsert
    suspend fun guardarTodas(l: List<MedidaEntity>)

    @Query("DELETE FROM medidas WHERE fecha = :fecha")
    suspend fun borrar(fecha: String)
}

// --- 0.3.5: entrenamientos -------------------------------------------------------

@Entity(tableName = "entrenos", indices = [Index("inicio")])
data class EntrenoEntity(
    @PrimaryKey val id: String,
    /** Inicio (ms): para ordenar del mas reciente al mas antiguo. */
    val inicio: Long,
    /** WorkoutSession en JSON (con el recorrido ya reducido). */
    val datos: String
)

@Dao
interface EntrenoDao {
    @Query("SELECT * FROM entrenos ORDER BY inicio DESC")
    suspend fun todos(): List<EntrenoEntity>

    @Query("SELECT COUNT(*) FROM entrenos")
    suspend fun cuantos(): Int

    @Upsert
    suspend fun guardar(e: EntrenoEntity)

    @Upsert
    suspend fun guardarTodos(l: List<EntrenoEntity>)

    @Query("DELETE FROM entrenos WHERE id = :id")
    suspend fun borrar(id: String)
}

@Database(
    entities = [DiaEntity::class, ComidaEntity::class, MedidaEntity::class, EntrenoEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
abstract class PandaDb : RoomDatabase() {
    abstract fun dias(): DiaDao
    abstract fun comidas(): ComidaDao
    abstract fun medidas(): MedidaDao
    abstract fun entrenos(): EntrenoDao

    companion object {
        const val NOMBRE = "panda_fit.db"

        @Volatile private var instancia: PandaDb? = null

        fun get(context: Context): PandaDb = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, PandaDb::class.java, NOMBRE)
                .build().also { instancia = it }
        }
    }
}
