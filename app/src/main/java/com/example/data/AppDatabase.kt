package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {
    @Query("SELECT * FROM encrypted_cases ORDER BY updatedAt DESC")
    fun observeAllCases(): Flow<List<CaseEntity>>

    @Query("SELECT * FROM encrypted_cases ORDER BY updatedAt DESC")
    suspend fun getAllCasesSnapshot(): List<CaseEntity>

    @Query("SELECT * FROM encrypted_cases WHERE id = :id LIMIT 1")
    suspend fun getCaseById(id: String): CaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCase(entity: CaseEntity)

    @Query("DELETE FROM encrypted_cases WHERE id = :id")
    suspend fun deleteCaseById(id: String)

    @Query("DELETE FROM encrypted_cases")
    suspend fun deleteAllCases()
}

@Database(entities = [CaseEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun caseDao(): CaseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mindform_encrypted_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
