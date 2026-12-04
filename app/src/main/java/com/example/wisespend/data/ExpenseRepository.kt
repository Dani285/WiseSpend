package com.example.wisespend.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.wisespend.data.entity.BudgetEntity
import com.example.wisespend.data.entity.CategoryEntity
import com.example.wisespend.data.entity.SavingsGoalEntity
import com.example.wisespend.data.entity.TransactionEntity
import com.example.wisespend.data.model.BudgetWithCategory
import com.example.wisespend.data.model.CategorySpend
import com.example.wisespend.data.model.DashboardSummary
import com.example.wisespend.data.model.MonthlyTrend
import com.example.wisespend.data.model.TransactionWithCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext

class ExpenseRepository(private val helper: DatabaseHelper) {
    private val db: SQLiteDatabase by lazy { helper.openDatabase() }

    private val changes = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1).also {
        it.tryEmit(Unit)
    }

    private fun notifyChanged() {
        changes.tryEmit(Unit)
    }

    private fun <T> observeQuery(block: () -> T): Flow<T> =
        merge(flow { emit(Unit) }, changes).map { block() }.flowOn(Dispatchers.IO)

    fun observeDistinctCategories(): Flow<List<CategoryEntity>> = observeQuery {
        queryCategories(null)
    }

    fun observeCategoriesByType(type: String): Flow<List<CategoryEntity>> = observeQuery {
        queryCategories(type)
    }

    private fun queryCategories(type: String?): List<CategoryEntity> {
        val sql = buildString {
            append(
                """
                SELECT c.category_id, c.name, c.icon, c.color, c.type
                FROM categories c
                INNER JOIN (
                    SELECT name, type, MIN(category_id) AS min_id
                    FROM categories
                """.trimIndent()
            )
            if (type != null) append(" WHERE type = ? ")
            append(
                """
                    GROUP BY name, type
                ) d ON c.category_id = d.min_id
                ORDER BY c.type DESC, c.name ASC
                """.trimIndent()
            )
        }
        val args = type?.let { arrayOf(it) }
        return db.rawQuery(sql, args).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toCategory())
            }
        }
    }

    fun observeTransactions(query: String = "", type: String = "ALL"): Flow<List<TransactionWithCategory>> =
        observeQuery { queryTransactions(query, type, null, null, null) }

    fun observeRecentTransactions(limit: Int = 8): Flow<List<TransactionWithCategory>> =
        observeQuery { queryTransactions("", "ALL", null, null, limit) }

    fun observeTransactionsInRange(start: Long, end: Long): Flow<List<TransactionWithCategory>> =
        observeQuery { queryTransactions("", "ALL", start, end, null) }

    private fun queryTransactions(
        query: String,
        type: String,
        start: Long?,
        end: Long?,
        limit: Int?
    ): List<TransactionWithCategory> {
        val args = mutableListOf<String>()
        val sql = buildString {
            append(
                """
                SELECT t.transaction_id, t.amount, t.type, t.category_id, t.description, t.date,
                       t.is_recurring, t.merchant, c.name, c.icon, c.color
                FROM transactions t
                INNER JOIN categories c ON t.category_id = c.category_id
                WHERE 1=1
                """.trimIndent()
            )
            if (type != "ALL") {
                append(" AND t.type = ? ")
                args += type
            }
            if (query.isNotBlank()) {
                append(
                    """
                     AND (
                        IFNULL(t.description,'') LIKE ? OR
                        IFNULL(t.merchant,'') LIKE ? OR
                        c.name LIKE ?
                     )
                    """.trimIndent()
                )
                val like = "%$query%"
                args += like
                args += like
                args += like
            }
            if (start != null && end != null) {
                append(" AND t.date BETWEEN ? AND ? ")
                args += start.toString()
                args += end.toString()
            }
            append(" ORDER BY t.date DESC ")
            if (limit != null) {
                append(" LIMIT ? ")
                args += limit.toString()
            }
        }
        return db.rawQuery(sql, args.toTypedArray()).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toTransactionWithCategory())
            }
        }
    }

    fun observeCategorySpend(start: Long?, end: Long?): Flow<List<CategorySpend>> = observeQuery {
        val args = mutableListOf<String>()
        val sql = buildString {
            append(
                """
                SELECT MIN(c.category_id) AS category_id, c.name, c.icon, c.color,
                       COALESCE(SUM(t.amount), 0) AS total
                FROM transactions t
                INNER JOIN categories c ON t.category_id = c.category_id
                WHERE t.type = 'EXPENSE'
                """.trimIndent()
            )
            if (start != null && end != null) {
                append(" AND t.date BETWEEN ? AND ? ")
                args += start.toString()
                args += end.toString()
            }
            append(" GROUP BY c.name, c.icon, c.color ORDER BY total DESC ")
        }
        db.rawQuery(sql, args.toTypedArray()).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        CategorySpend(
                            categoryId = cursor.getLong(0),
                            categoryName = cursor.getString(1),
                            categoryIcon = cursor.getStringOrNull(2),
                            categoryColor = cursor.getStringOrNull(3),
                            total = cursor.getLong(4)
                        )
                    )
                }
            }
        }
    }

    fun observeMonthlyTrend(): Flow<List<MonthlyTrend>> = observeQuery {
        val sql =
            """
            SELECT
                CAST(strftime('%Y', t.date / 1000, 'unixepoch') AS INTEGER) AS year,
                CAST(strftime('%m', t.date / 1000, 'unixepoch') AS INTEGER) AS month,
                COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount ELSE 0 END), 0) AS income,
                COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount ELSE 0 END), 0) AS expense
            FROM transactions t
            GROUP BY year, month
            ORDER BY year ASC, month ASC
            """.trimIndent()
        db.rawQuery(sql, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        MonthlyTrend(
                            year = cursor.getInt(0),
                            month = cursor.getInt(1),
                            income = cursor.getLong(2),
                            expense = cursor.getLong(3)
                        )
                    )
                }
            }
        }
    }

    fun observeDashboardSummary(start: Long?, end: Long?): Flow<DashboardSummary> = observeQuery {
        val income = sumByType("INCOME", start, end)
        val expense = sumByType("EXPENSE", start, end)
        val count = db.rawQuery("SELECT COUNT(*) FROM transactions", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        DashboardSummary(
            balance = income - expense,
            income = income,
            expense = expense,
            transactionCount = count
        )
    }

    private fun sumByType(type: String, start: Long?, end: Long?): Long {
        val args = mutableListOf(type)
        val sql = buildString {
            append("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = ?")
            if (start != null && end != null) {
                append(" AND date BETWEEN ? AND ?")
                args += start.toString()
                args += end.toString()
            }
        }
        return db.rawQuery(sql, args.toTypedArray()).use {
            if (it.moveToFirst()) it.getLong(0) else 0L
        }
    }

    suspend fun getTransaction(id: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        db.rawQuery(
            """
            SELECT transaction_id, amount, type, category_id, description, date, is_recurring, merchant
            FROM transactions WHERE transaction_id = ? LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toTransaction() else null
        }
    }

    suspend fun upsertTransaction(transaction: TransactionEntity): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("amount", transaction.amount)
            put("type", transaction.type)
            put("category_id", transaction.categoryId)
            put("description", transaction.description)
            put("date", transaction.date)
            put("is_recurring", transaction.isRecurring)
            put("merchant", transaction.merchant)
        }
        val id = if (transaction.transactionId == 0L) {
            db.insert("transactions", null, values)
        } else {
            db.update(
                "transactions",
                values,
                "transaction_id = ?",
                arrayOf(transaction.transactionId.toString())
            )
            transaction.transactionId
        }
        notifyChanged()
        id
    }

    suspend fun deleteTransaction(id: Long) = withContext(Dispatchers.IO) {
        db.delete("transactions", "transaction_id = ?", arrayOf(id.toString()))
        notifyChanged()
    }

    fun observeBudgets(month: Int, year: Int): Flow<List<BudgetWithCategory>> = observeQuery {
        val sql =
            """
            SELECT b.budget_id, b.category_id, b.limit_amount, b.month, b.year,
                   c.name, c.icon, c.color,
                   COALESCE((
                       SELECT SUM(t.amount) FROM transactions t
                       INNER JOIN categories c2 ON t.category_id = c2.category_id
                       WHERE t.type = 'EXPENSE'
                         AND c2.name = c.name
                         AND CAST(strftime('%m', t.date / 1000, 'unixepoch') AS INTEGER) = b.month
                         AND CAST(strftime('%Y', t.date / 1000, 'unixepoch') AS INTEGER) = b.year
                   ), 0) AS spent
            FROM budgets b
            INNER JOIN categories c ON b.category_id = c.category_id
            WHERE b.month = ? AND b.year = ?
            ORDER BY c.name ASC
            """.trimIndent()
        db.rawQuery(sql, arrayOf(month.toString(), year.toString())).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        BudgetWithCategory(
                            budget = BudgetEntity(
                                budgetId = cursor.getLong(0),
                                categoryId = cursor.getLong(1),
                                limitAmount = cursor.getLong(2),
                                month = cursor.getInt(3),
                                year = cursor.getInt(4)
                            ),
                            categoryName = cursor.getString(5),
                            categoryIcon = cursor.getStringOrNull(6),
                            categoryColor = cursor.getStringOrNull(7),
                            spent = cursor.getLong(8)
                        )
                    )
                }
            }
        }
    }

    suspend fun upsertBudget(budget: BudgetEntity): Long = withContext(Dispatchers.IO) {
        val existing = db.rawQuery(
            "SELECT budget_id FROM budgets WHERE category_id = ? AND month = ? AND year = ? LIMIT 1",
            arrayOf(budget.categoryId.toString(), budget.month.toString(), budget.year.toString())
        ).use { if (it.moveToFirst()) it.getLong(0) else null }

        val values = ContentValues().apply {
            put("category_id", budget.categoryId)
            put("limit_amount", budget.limitAmount)
            put("month", budget.month)
            put("year", budget.year)
        }
        val id = if (existing != null) {
            db.update("budgets", values, "budget_id = ?", arrayOf(existing.toString()))
            existing
        } else {
            db.insert("budgets", null, values)
        }
        notifyChanged()
        id
    }

    suspend fun deleteBudget(id: Long) = withContext(Dispatchers.IO) {
        db.delete("budgets", "budget_id = ?", arrayOf(id.toString()))
        notifyChanged()
    }

    fun observeGoals(): Flow<List<SavingsGoalEntity>> = observeQuery {
        db.rawQuery(
            "SELECT goal_id, name, target_amount, current_amount, deadline FROM savings_goals ORDER BY deadline IS NULL, deadline ASC, name ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        SavingsGoalEntity(
                            goalId = cursor.getLong(0),
                            name = cursor.getString(1),
                            targetAmount = cursor.getLong(2),
                            currentAmount = cursor.getLong(3),
                            deadline = if (cursor.isNull(4)) null else cursor.getLong(4)
                        )
                    )
                }
            }
        }
    }

    suspend fun upsertGoal(goal: SavingsGoalEntity): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("name", goal.name)
            put("target_amount", goal.targetAmount)
            put("current_amount", goal.currentAmount)
            if (goal.deadline == null) putNull("deadline") else put("deadline", goal.deadline)
        }
        val id = if (goal.goalId == 0L) {
            db.insert("savings_goals", null, values)
        } else {
            db.update("savings_goals", values, "goal_id = ?", arrayOf(goal.goalId.toString()))
            goal.goalId
        }
        notifyChanged()
        id
    }

    suspend fun addToGoal(goalId: Long, amount: Long) = withContext(Dispatchers.IO) {
        db.execSQL(
            "UPDATE savings_goals SET current_amount = MAX(0, current_amount + ?) WHERE goal_id = ?",
            arrayOf(amount, goalId)
        )
        notifyChanged()
    }

    suspend fun deleteGoal(id: Long) = withContext(Dispatchers.IO) {
        db.delete("savings_goals", "goal_id = ?", arrayOf(id.toString()))
        notifyChanged()
    }

    private fun Cursor.toCategory() = CategoryEntity(
        categoryId = getLong(0),
        name = getString(1),
        icon = getStringOrNull(2),
        color = getStringOrNull(3),
        type = getString(4)
    )

    private fun Cursor.toTransaction() = TransactionEntity(
        transactionId = getLong(0),
        amount = getLong(1),
        type = getString(2),
        categoryId = getLong(3),
        description = getStringOrNull(4),
        date = getLong(5),
        isRecurring = getInt(6),
        merchant = getStringOrNull(7)
    )

    private fun Cursor.toTransactionWithCategory() = TransactionWithCategory(
        transaction = toTransaction(),
        categoryName = getString(8),
        categoryIcon = getStringOrNull(9),
        categoryColor = getStringOrNull(10)
    )

    private fun Cursor.getStringOrNull(index: Int): String? =
        if (isNull(index)) null else getString(index)
}
