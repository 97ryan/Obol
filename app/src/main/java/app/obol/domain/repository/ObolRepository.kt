package app.obol.domain.repository

import app.obol.domain.model.Category
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface ObolRepository {
    fun observeCategories(): Flow<List<Category>>
    fun observeTransactions(): Flow<List<Transaction>>
    fun observePeriodicExpenses(): Flow<List<PeriodicExpense>>

    suspend fun ensureDefaultCategories()

    suspend fun saveCategory(category: Category): Long
    suspend fun setCategoryHidden(categoryId: Long, hidden: Boolean)
    suspend fun deleteCategory(categoryId: Long)

    suspend fun saveTransaction(transaction: Transaction): Long
    suspend fun deleteTransaction(transactionId: Long)

    suspend fun savePeriodicExpense(expense: PeriodicExpense): Long
    suspend fun setPeriodicExpenseActive(expenseId: Long, active: Boolean)
    suspend fun deletePeriodicExpense(expenseId: Long)

    suspend fun getAllSnapshot(): Triple<List<Category>, List<Transaction>, List<PeriodicExpense>>
    suspend fun replaceAllData(
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>
    )
    suspend fun mergeImportedData(
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>
    )
}
