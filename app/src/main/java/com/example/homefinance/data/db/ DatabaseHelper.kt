package com.example.homefinance.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.homefinance.data.model.Transaction
import com.example.homefinance.data.model.User

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "home_finance.db"
        private const val DATABASE_VERSION = 2

        private const val TABLE_USERS = "users"
        private const val COLUMN_USER_ID = "user_id"
        private const val COLUMN_USERNAME = "username"
        private const val COLUMN_PASSWORD = "password"
        private const val COLUMN_EMAIL = "email"

        private const val TABLE_TRANSACTIONS = "transactions"
        private const val COLUMN_ID = "id"
        private const val COLUMN_USER_ID_FK = "user_id"
        private const val COLUMN_AMOUNT = "amount"
        private const val COLUMN_TYPE = "type"
        private const val COLUMN_CATEGORY = "category"
        private const val COLUMN_DESCRIPTION = "description"
        private const val COLUMN_DATE = "date"
        private const val COLUMN_EMOJI = "emoji"
        private const val COLUMN_IMAGE_PATH = "image_path"
        private const val COLUMN_IS_FROM_RECEIPT = "is_from_receipt"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_USERNAME TEXT UNIQUE NOT NULL,
                $COLUMN_PASSWORD TEXT NOT NULL,
                $COLUMN_EMAIL TEXT UNIQUE NOT NULL
            )
        """.trimIndent()

        val createTransactionsTable = """
            CREATE TABLE $TABLE_TRANSACTIONS (
                $COLUMN_ID TEXT PRIMARY KEY,
                $COLUMN_USER_ID_FK INTEGER NOT NULL,
                $COLUMN_AMOUNT REAL NOT NULL,
                $COLUMN_TYPE TEXT NOT NULL,
                $COLUMN_CATEGORY TEXT NOT NULL,
                $COLUMN_DESCRIPTION TEXT NOT NULL,
                $COLUMN_DATE INTEGER NOT NULL,
                $COLUMN_EMOJI TEXT NOT NULL,
                $COLUMN_IMAGE_PATH TEXT,
                $COLUMN_IS_FROM_RECEIPT INTEGER DEFAULT 0,
                FOREIGN KEY ($COLUMN_USER_ID_FK) REFERENCES $TABLE_USERS($COLUMN_USER_ID)
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createTransactionsTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    fun addUser(username: String, password: String, email: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_USERNAME, username)
            put(COLUMN_PASSWORD, password)
            put(COLUMN_EMAIL, email)
        }
        return db.insert(TABLE_USERS, null, values)
    }

    fun getUser(username: String): User? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COLUMN_USERNAME = ?",
            arrayOf(username),
            null, null, null
        )

        return if (cursor.moveToFirst()) {
            User(
                id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_USER_ID)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USERNAME)),
                password = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PASSWORD)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL))
            )
        } else {
            null
        }.also { cursor.close() }
    }

    fun addTransaction(transaction: Transaction, userId: Long): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_ID, transaction.id)
            put(COLUMN_USER_ID_FK, userId)
            put(COLUMN_AMOUNT, transaction.amount)
            put(COLUMN_TYPE, transaction.type.name)
            put(COLUMN_CATEGORY, transaction.category)
            put(COLUMN_DESCRIPTION, transaction.description)
            put(COLUMN_DATE, transaction.date)
            put(COLUMN_EMOJI, transaction.emoji)
            put(COLUMN_IMAGE_PATH, transaction.imagePath)
            put(COLUMN_IS_FROM_RECEIPT, if (transaction.isFromReceipt) 1 else 0)
        }
        return db.insert(TABLE_TRANSACTIONS, null, values)
    }

    fun getTransactions(userId: Long): List<Transaction> {
        val db = readableDatabase
        val transactions = mutableListOf<Transaction>()
        val cursor = db.query(
            TABLE_TRANSACTIONS,
            null,
            "$COLUMN_USER_ID_FK = ?",
            arrayOf(userId.toString()),
            null, null, "$COLUMN_DATE DESC"
        )

        while (cursor.moveToNext()) {
            transactions.add(
                Transaction(
                    id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)),
                    type = Transaction.TransactionType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE))),
                    category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)),
                    date = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE)),
                    emoji = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMOJI)),
                    imagePath = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_IMAGE_PATH)),
                    isFromReceipt = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_FROM_RECEIPT)) == 1
                )
            )
        }
        cursor.close()
        return transactions
    }

    fun getMonthlyStats(userId: Long): Map<String, Double> {
        val db = readableDatabase
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        val startOfMonth = calendar.timeInMillis

        val incomeCursor = db.rawQuery(
            "SELECT SUM($COLUMN_AMOUNT) FROM $TABLE_TRANSACTIONS WHERE $COLUMN_USER_ID_FK = ? AND $COLUMN_TYPE = ? AND $COLUMN_DATE >= ?",
            arrayOf(userId.toString(), Transaction.TransactionType.INCOME.name, startOfMonth.toString())
        )
        val income = if (incomeCursor.moveToFirst() && !incomeCursor.isNull(0)) {
            incomeCursor.getDouble(0)
        } else 0.0
        incomeCursor.close()

        val expenseCursor = db.rawQuery(
            "SELECT SUM($COLUMN_AMOUNT) FROM $TABLE_TRANSACTIONS WHERE $COLUMN_USER_ID_FK = ? AND $COLUMN_TYPE = ? AND $COLUMN_DATE >= ?",
            arrayOf(userId.toString(), Transaction.TransactionType.EXPENSE.name, startOfMonth.toString())
        )
        val expense = if (expenseCursor.moveToFirst() && !expenseCursor.isNull(0)) {
            expenseCursor.getDouble(0)
        } else 0.0
        expenseCursor.close()

        return mapOf(
            "income" to income,
            "expense" to expense,
            "balance" to (income - expense)
        )
    }

    fun getCategoriesStats(userId: Long): Map<String, Double> {
        val db = readableDatabase
        val stats = mutableMapOf<String, Double>()

        val cursor = db.rawQuery(
            "SELECT $COLUMN_CATEGORY, SUM($COLUMN_AMOUNT) as total FROM $TABLE_TRANSACTIONS WHERE $COLUMN_USER_ID_FK = ? AND $COLUMN_TYPE = ? GROUP BY $COLUMN_CATEGORY",
            arrayOf(userId.toString(), Transaction.TransactionType.EXPENSE.name)
        )

        while (cursor.moveToNext()) {
            val category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY))
            val total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"))
            if (total > 0) {
                stats[category] = total
            }
        }
        cursor.close()
        return stats
    }

    fun getAverageSpendingByCategory(userId: Long, category: String): Double {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT AVG($COLUMN_AMOUNT) FROM $TABLE_TRANSACTIONS WHERE $COLUMN_USER_ID_FK = ? AND $COLUMN_TYPE = ? AND $COLUMN_CATEGORY = ?",
            arrayOf(userId.toString(), Transaction.TransactionType.EXPENSE.name, category)
        )

        val average = if (cursor.moveToFirst() && !cursor.isNull(0)) {
            cursor.getDouble(0)
        } else 0.0
        cursor.close()
        return average
    }

    fun deleteTransaction(transactionId: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_TRANSACTIONS, "$COLUMN_ID = ?", arrayOf(transactionId))
    }
}