package io.github.siaomusica62.racketstrings.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class StringJobDao {
    @Query("SELECT * FROM string_jobs ORDER BY strungDate DESC, id DESC")
    abstract fun observeAll(): Flow<List<StringJob>>

    @Query("SELECT * FROM string_jobs ORDER BY strungDate DESC, id DESC")
    abstract suspend fun getAll(): List<StringJob>

    @Upsert
    abstract suspend fun upsert(job: StringJob)

    @Delete
    abstract suspend fun delete(job: StringJob)

    @Query("DELETE FROM string_jobs")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insertAll(jobs: List<StringJob>)

    /** バックアップからの復元用:全件を置き換える */
    @Transaction
    open suspend fun replaceAll(jobs: List<StringJob>) {
        deleteAll()
        insertAll(jobs)
    }
}
