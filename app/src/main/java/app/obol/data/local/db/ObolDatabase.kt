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
    version = 4,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Ensure a Subscriptions category exists on upgraded databases
                db.execSQL(
                    """
                    INSERT INTO categories (name, iconKey, type, isHidden, isDefault, sortOrder)
                    SELECT 'Subscriptions', 'subscriptions', 'EXPENSE', 0, 1,
                           COALESCE((SELECT MAX(sortOrder) FROM categories), 0) + 1
                    WHERE NOT EXISTS (
                        SELECT 1 FROM categories WHERE LOWER(name) = 'subscriptions'
                    )
                    """.trimIndent()
                )

                // Move any uncategorized v1.1.0 SUBSCRIPTION rows to the Subscriptions category
                db.execSQL(
                    """
                    UPDATE periodic_expenses
                    SET categoryId = (
                        SELECT id FROM categories WHERE LOWER(name) = 'subscriptions' LIMIT 1
                    )
                    WHERE kind = 'SUBSCRIPTION' AND categoryId IS NULL
                    """.trimIndent()
                )

                // Rebuild periodic_expenses without the temporary kind column (API 26+ safe)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `periodic_expenses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `totalCost` TEXT NOT NULL,
                        `intervalValue` TEXT NOT NULL,
                        `intervalUnit` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `startDateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `periodic_expenses_new` (
                        `id`, `name`, `totalCost`, `intervalValue`, `intervalUnit`,
                        `categoryId`, `startDateEpochDay`, `note`, `isActive`, `createdAtEpochMillis`
                    )
                    SELECT
                        `id`, `name`, `totalCost`, `intervalValue`, `intervalUnit`,
                        `categoryId`, `startDateEpochDay`, `note`, `isActive`, `createdAtEpochMillis`
                    FROM `periodic_expenses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `periodic_expenses`")
                db.execSQL("ALTER TABLE `periodic_expenses_new` RENAME TO `periodic_expenses`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_periodic_expenses_categoryId` ON `periodic_expenses` (`categoryId`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `periodic_expenses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `totalCost` TEXT NOT NULL,
                        `intervalValue` TEXT NOT NULL,
                        `intervalUnit` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `startDateEpochDay` INTEGER,
                        `note` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `periodic_expenses_new` (
                        `id`, `name`, `totalCost`, `intervalValue`, `intervalUnit`,
                        `categoryId`, `startDateEpochDay`, `note`, `isActive`, `createdAtEpochMillis`
                    )
                    SELECT
                        `id`, `name`, `totalCost`, `intervalValue`, `intervalUnit`,
                        `categoryId`, `startDateEpochDay`, `note`, `isActive`, `createdAtEpochMillis`
                    FROM `periodic_expenses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `periodic_expenses`")
                db.execSQL("ALTER TABLE `periodic_expenses_new` RENAME TO `periodic_expenses`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_periodic_expenses_categoryId` ON `periodic_expenses` (`categoryId`)"
                )
            }
        }
    }
}
