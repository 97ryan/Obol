package app.obol.data.repository

import androidx.room.withTransaction
import app.obol.data.local.db.ObolDatabase
import app.obol.data.local.db.entity.CategoryEntity
import app.obol.data.local.db.toDomain
import app.obol.data.local.db.toEntity
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.repository.ObolRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ObolRepositoryImpl(
    private val database: ObolDatabase
) : ObolRepository {

    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val periodicExpenseDao = database.periodicExpenseDao()

    private val seedMutex = Mutex()

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTransactions(): Flow<List<Transaction>> =
        transactionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observePeriodicExpenses(): Flow<List<PeriodicExpense>> =
        periodicExpenseDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureDefaultCategories() {
        seedMutex.withLock {
            if (categoryDao.count() == 0) {
                categoryDao.insertAll(defaultCategoryEntities())
            }
        }
    }

    override suspend fun saveCategory(category: Category): Long {
        return if (category.id == 0L) {
            val nextSort = (categoryDao.getAll().maxOfOrNull { it.sortOrder } ?: 0) + 1
            categoryDao.insert(category.copy(sortOrder = if (category.sortOrder == 0) nextSort else category.sortOrder).toEntity())
        } else {
            categoryDao.update(category.toEntity())
            category.id
        }
    }

    override suspend fun setCategoryHidden(categoryId: Long, hidden: Boolean) {
        categoryDao.setHidden(categoryId, hidden)
    }

    override suspend fun deleteCategory(categoryId: Long) {
        categoryDao.deleteById(categoryId)
    }

    override suspend fun saveTransaction(transaction: Transaction): Long {
        return if (transaction.id == 0L) {
            transactionDao.insert(transaction.toEntity())
        } else {
            transactionDao.update(transaction.toEntity())
            transaction.id
        }
    }

    override suspend fun deleteTransaction(transactionId: Long) {
        transactionDao.deleteById(transactionId)
    }

    override suspend fun savePeriodicExpense(expense: PeriodicExpense): Long {
        return if (expense.id == 0L) {
            periodicExpenseDao.insert(expense.toEntity())
        } else {
            periodicExpenseDao.update(expense.toEntity())
            expense.id
        }
    }

    override suspend fun setPeriodicExpenseActive(expenseId: Long, active: Boolean) {
        periodicExpenseDao.setActive(expenseId, active)
    }

    override suspend fun deletePeriodicExpense(expenseId: Long) {
        periodicExpenseDao.deleteById(expenseId)
    }

    override suspend fun getAllSnapshot(): Triple<List<Category>, List<Transaction>, List<PeriodicExpense>> {
        val categories = categoryDao.getAll().map { it.toDomain() }
        val transactions = transactionDao.getAll().map { it.toDomain() }
        val periodics = periodicExpenseDao.getAll().map { it.toDomain() }
        return Triple(categories, transactions, periodics)
    }

    override suspend fun replaceAllData(
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>
    ) {
        database.withTransaction {
            transactionDao.deleteAll()
            periodicExpenseDao.deleteAll()
            categoryDao.deleteAll()

            val oldIdToNewId = mutableMapOf<Long, Long>()
            val catsToInsert = if (categories.isEmpty()) {
                defaultCategoryEntities().map { it.toDomain() }
            } else {
                categories
            }

            catsToInsert.forEachIndexed { index, cat ->
                val insertedId = categoryDao.insert(
                    cat.copy(id = 0L, sortOrder = index + 1).toEntity()
                )
                if (cat.id != 0L) {
                    oldIdToNewId[cat.id] = insertedId
                }
            }

            val txEntities = transactions.map { tx ->
                val mappedCategoryId = tx.categoryId?.let { oldIdToNewId[it] }
                tx.copy(id = 0L, categoryId = mappedCategoryId).toEntity()
            }
            if (txEntities.isNotEmpty()) {
                transactionDao.insertAll(txEntities)
            }

            val periodicEntities = periodicExpenses.map { item ->
                val mappedCategoryId = item.categoryId?.let { oldIdToNewId[it] }
                item.copy(id = 0L, categoryId = mappedCategoryId).toEntity()
            }
            if (periodicEntities.isNotEmpty()) {
                periodicExpenseDao.insertAll(periodicEntities)
            }
        }
    }

    override suspend fun mergeImportedData(
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>
    ) {
        database.withTransaction {
            val existingCategories = categoryDao.getAll().map { it.toDomain() }
            val byName = existingCategories.associateBy { it.name.trim().lowercase() }.toMutableMap()
            val importedIdToActualId = mutableMapOf<Long, Long>()

            var nextSort = (existingCategories.maxOfOrNull { it.sortOrder } ?: 0) + 1
            for (cat in categories) {
                val key = cat.name.trim().lowercase()
                val existing = byName[key]
                val actualId = if (existing != null) {
                    existing.id
                } else {
                    val inserted = categoryDao.insert(
                        cat.copy(id = 0L, sortOrder = nextSort++).toEntity()
                    )
                    byName[key] = cat.copy(id = inserted)
                    inserted
                }
                if (cat.id != 0L) {
                    importedIdToActualId[cat.id] = actualId
                }
            }

            val txEntities = transactions.map { tx ->
                val resolvedId = tx.categoryId?.let { importedIdToActualId[it] ?: it.takeIf { id -> existingCategories.any { c -> c.id == id } } }
                tx.copy(id = 0L, categoryId = resolvedId).toEntity()
            }
            if (txEntities.isNotEmpty()) {
                transactionDao.insertAll(txEntities)
            }

            val periodicEntities = periodicExpenses.map { item ->
                val resolvedId = item.categoryId?.let { importedIdToActualId[it] ?: it.takeIf { id -> existingCategories.any { c -> c.id == id } } }
                item.copy(id = 0L, categoryId = resolvedId).toEntity()
            }
            if (periodicEntities.isNotEmpty()) {
                periodicExpenseDao.insertAll(periodicEntities)
            }
        }
    }

    private fun defaultCategoryEntities(): List<CategoryEntity> = listOf(
        CategoryEntity(name = "Rent / Home", iconKey = "home", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "Car / Transport", iconKey = "directions_car", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "Food", iconKey = "restaurant", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 3),
        CategoryEntity(name = "Bills", iconKey = "receipt_long", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 4),
        CategoryEntity(name = "Utilities", iconKey = "bolt", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 5),
        CategoryEntity(name = "Discretionary", iconKey = "shopping_bag", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 6),
        CategoryEntity(name = "Savings", iconKey = "savings", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 7),
        CategoryEntity(name = "Health / Supplements", iconKey = "favorite", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 8),
        CategoryEntity(name = "Subscriptions", iconKey = "subscriptions", type = CategoryType.EXPENSE, isDefault = true, sortOrder = 9),
        CategoryEntity(name = "Income", iconKey = "account_balance_wallet", type = CategoryType.INCOME, isDefault = true, sortOrder = 10)
    )
}
