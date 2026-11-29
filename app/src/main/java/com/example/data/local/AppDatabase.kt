package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

@Dao
interface BintangPintarDao {
    @Query("SELECT * FROM local_quiz_attempts WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeAttempts(userId: String): Flow<List<LocalQuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: LocalQuizAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempts(attempts: List<LocalQuizAttemptEntity>)

    @Query("SELECT * FROM local_quiz_attempts WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedAttempts(userId: String): List<LocalQuizAttemptEntity>

    @Query("UPDATE local_quiz_attempts SET synced = 1 WHERE id = :attemptId")
    suspend fun markAttemptSynced(attemptId: String)
}

@Database(
    entities = [
        UserProfileProgressEntity::class,
        LocalLearnerEntity::class,
        LocalQuizAttemptEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class BintangPintarDatabase : RoomDatabase() {
    abstract fun dao(): BintangPintarDao
    abstract fun userProfileProgressDao(): UserProfileProgressDao

    companion object {
        @Volatile
        private var INSTANCE: BintangPintarDatabase? = null

        fun getInstance(context: Context): BintangPintarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BintangPintarDatabase::class.java,
                    "bintang_pintar_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
