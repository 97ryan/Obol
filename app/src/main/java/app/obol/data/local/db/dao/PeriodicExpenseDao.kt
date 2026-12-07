package app.obol.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.obol.data.local.db.entity.PeriodicExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodicExpenseDao {
    @Query("SELECT * FROM periodic_expenses ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PeriodicExpenseEntity>>

    @Query("SELECT * FROM periodic_expenses ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    suspend fun getAll(): List<PeriodicExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PeriodicExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PeriodicExpenseEntity>)

    @Update
    suspend fun update(entity: PeriodicExpenseEntity)

    @Query("UPDATE periodic_expenses SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM periodic_expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM periodic_expenses")
    suspend fun deleteAll()
}
