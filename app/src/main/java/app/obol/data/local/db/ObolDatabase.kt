package app.obol.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.obol.data.local.db.dao.CategoryDao
import app.obol.data.local.db.dao.PeriodicExpenseDao
import app.obol.data.local.db.dao.TransactionDao
import app.obol.data.local.db.entity.CategoryEntity
import app.obol.data.local.db.entity.PeriodicExpenseEntity
import app.obol.data.local.db.entity.TransactionEntity

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        PeriodicExpenseEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(ObolTypeConverters::class)
abstract class ObolDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun periodicExpenseDao(): PeriodicExpenseDao
}
