package dev.leo.phrasalverb.dados

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import dev.leo.phrasalverb.dominio.Progresso

@Entity(tableName = "progresso")
data class ProgressoLinha(
    @PrimaryKey val cartaoId: Int,
    val nivel: Int,
    val venceEm: Long,
    val introduzidoEm: Long,
    val repetirEm: Long?,
    val acertos: Int,
    val erros: Int,
) {
    fun paraDominio() =
        Progresso(cartaoId, nivel, venceEm, introduzidoEm, repetirEm, acertos, erros)
}

fun Progresso.paraLinha() =
    ProgressoLinha(cartaoId, nivel, venceEm, introduzidoEm, repetirEm, acertos, erros)

@Dao
interface ProgressoDao {
    @Query("SELECT * FROM progresso")
    suspend fun todos(): List<ProgressoLinha>

    @Upsert
    suspend fun gravar(linha: ProgressoLinha)
}

/** Toda mudança de versão precisa de migração; nunca usar migração destrutiva. */
@Database(entities = [ProgressoLinha::class], version = 1)
abstract class Banco : RoomDatabase() {
    abstract fun progresso(): ProgressoDao

    companion object {
        fun abrir(context: Context, nome: String = "progresso.db"): Banco =
            Room.databaseBuilder(context, Banco::class.java, nome).build()
    }
}
