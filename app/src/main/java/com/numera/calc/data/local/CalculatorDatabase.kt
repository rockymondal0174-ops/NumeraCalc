package com.numera.calc.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "calculation_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expressionSerialized: String,
    val expressionDisplay: String,
    val resultDisplay: String,
    val angleUnit: String,
    val timestamp: Long
)

/**
 * Schema prepared in Phase 1 so later Spreadsheet Mode plugs directly into Room
 * without destructive database migrations.
 */
@Entity(tableName = "saved_spreadsheets")
data class SpreadsheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val rowsCount: Int,
    val colsCount: Int,
    val cellsJson: String,
    val updatedAt: Long
)

@Dao
interface CalculatorDao {
    @Query("SELECT * FROM calculation_history ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: HistoryEntity)

    @Query("DELETE FROM calculation_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM saved_spreadsheets ORDER BY updatedAt DESC")
    fun observeSpreadsheets(): Flow<List<SpreadsheetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpreadsheet(sheet: SpreadsheetEntity)

    @Query("DELETE FROM saved_spreadsheets WHERE id = :id")
    suspend fun deleteSpreadsheet(id: Long)
}

@Database(
    entities = [HistoryEntity::class, SpreadsheetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CalculatorDatabase : RoomDatabase() {
    abstract fun calculatorDao(): CalculatorDao

    companion object {
        @Volatile
        private var INSTANCE: CalculatorDatabase? = null

        fun getInstance(context: Context): CalculatorDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalculatorDatabase::class.java,
                    "numera_calc.db"
                ).build().also { INSTANCE = it }
            }
    }
}
