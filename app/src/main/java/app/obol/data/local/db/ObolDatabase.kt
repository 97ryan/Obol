package app.obol.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 2,
    exportSchema = true
)
@TypeConverters(ObolTypeConverters::class)
abstract class ObolDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun periodicExpenseDao(): PeriodicExpenseDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE periodic_expenses ADD COLUMN kind TEXT NOT NULL DEFAULT 'PERIODIC'"
                )
            }
        }
    }
}
