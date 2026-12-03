package io.github.siaomusica62.racketstrings.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [StringJob::class, Racket::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stringJobDao(): StringJobDao
    abstract fun racketDao(): RacketDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** v1 → v2: ラケット画像用のテーブルを追加 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rackets` " +
                        "(`name` TEXT NOT NULL, `imageFile` TEXT, PRIMARY KEY(`name`))"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "racket_strings.db",
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
