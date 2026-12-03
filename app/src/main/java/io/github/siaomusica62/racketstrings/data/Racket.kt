package io.github.siaomusica62.racketstrings.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * ラケットごとの情報(今は画像のみ)。記録とはラケット名で結びつける。
 * imageFile はアプリ内フォルダ(files/rackets)のファイル名。
 */
@Entity(tableName = "rackets")
data class Racket(
    @PrimaryKey val name: String,
    val imageFile: String? = null,
)

@Dao
interface RacketDao {
    @Query("SELECT * FROM rackets")
    fun observeAll(): Flow<List<Racket>>

    @Query("SELECT * FROM rackets")
    suspend fun getAll(): List<Racket>

    @Query("SELECT * FROM rackets WHERE name = :name")
    suspend fun get(name: String): Racket?

    @Upsert
    suspend fun upsert(racket: Racket)

    @Query("DELETE FROM rackets")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(rackets: List<Racket>)
}
