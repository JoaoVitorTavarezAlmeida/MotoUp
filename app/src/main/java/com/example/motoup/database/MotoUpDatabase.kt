package com.example.motoup.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.motoup.model.TransactionType

class MotoUpDatabase(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    override fun onCreate(db: SQLiteDatabase) {
        createCashTables(db)
        createMaintenanceTables(db)
        createPlanningTables(db)
        createPlanningMovementTables(db)
        createCommitmentTables(db)
        createNotificationTables(db)
        seedCategories(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createMaintenanceTables(db)
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN counts_for_daily_goal INTEGER NOT NULL DEFAULT 1")
        }
        if (oldVersion < 4) {
            createPlanningTables(db)
        }
        if (oldVersion < 5) {
            createNotificationTables(db)
        }
        if (oldVersion in 4..5) {
            db.execSQL("ALTER TABLE weekly_goal ADD COLUMN only_daily_goal_entries INTEGER NOT NULL DEFAULT 1")
        }
        if (oldVersion < 7) {
            createPlanningMovementTables(db)
            createCommitmentTables(db)
        }
        if (oldVersion < 8) {
            migratePlannedExpensesToCommitments(db)
        }
        if (oldVersion < 9) {
            db.execSQL("ALTER TABLE fuel_records ADD COLUMN station TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE fuel_records ADD COLUMN cost_per_km_cents INTEGER")
        }
        if (oldVersion < 10) {
            addFuelConsumptionColumns(db)
        }
    }

    private fun createCashTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                UNIQUE(name, type)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                category_id INTEGER,
                category_name TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                description TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                counts_for_daily_goal INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
    }

    private fun createMaintenanceTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS fuel_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                current_km INTEGER NOT NULL,
                liters_milli INTEGER NOT NULL,
                total_cents INTEGER NOT NULL,
                fuel_type TEXT NOT NULL,
                station TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                average_km_per_liter REAL,
                cost_per_km_cents INTEGER,
                calculated_distance_km INTEGER,
                liters_used_in_calculation_milli INTEGER,
                previous_fuel_record_id INTEGER,
                is_consumption_calculated INTEGER NOT NULL DEFAULT 0,
                transaction_id INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS maintenance_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                current_km INTEGER NOT NULL,
                type TEXT NOT NULL,
                description TEXT NOT NULL,
                total_cents INTEGER NOT NULL,
                note TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                transaction_id INTEGER
            )
            """.trimIndent()
        )
    }

    private fun createPlanningTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS planning_goal (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                target_cents INTEGER NOT NULL,
                current_cents INTEGER NOT NULL,
                note TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS weekly_goal (
                id INTEGER PRIMARY KEY,
                target_cents INTEGER NOT NULL,
                only_daily_goal_entries INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reserve_goal (
                id INTEGER PRIMARY KEY,
                target_cents INTEGER NOT NULL,
                current_cents INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createNotificationTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS app_notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                type TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                is_read INTEGER NOT NULL DEFAULT 0,
                reference TEXT
            )
            """.trimIndent()
        )
    }

    private fun createPlanningMovementTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS planning_movements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                description TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createCommitmentTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS commitments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                installment_cents INTEGER NOT NULL,
                total_installments INTEGER NOT NULL,
                first_due_millis INTEGER NOT NULL,
                note TEXT NOT NULL,
                create_cash_expense INTEGER NOT NULL DEFAULT 1,
                paid_installments INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS commitment_payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                commitment_id INTEGER NOT NULL,
                installment_number INTEGER NOT NULL,
                due_date_millis INTEGER NOT NULL,
                paid_at_millis INTEGER NOT NULL,
                transaction_id INTEGER
            )
            """.trimIndent()
        )
    }

    private fun migratePlannedExpensesToCommitments(db: SQLiteDatabase) {
        val tableExists = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'planned_expenses'",
            emptyArray(),
        ).use { it.moveToFirst() }
        if (!tableExists) return

        createCommitmentTables(db)
        db.execSQL(
            """
            INSERT INTO commitments (name, installment_cents, total_installments, first_due_millis, note, create_cash_expense, paid_installments)
            SELECT name, estimated_cents, 1, due_date_millis, note, 1, 0
            FROM planned_expenses
            """.trimIndent()
        )
        db.execSQL("DROP TABLE IF EXISTS planned_expenses")
    }

    private fun addFuelConsumptionColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE fuel_records ADD COLUMN calculated_distance_km INTEGER")
        db.execSQL("ALTER TABLE fuel_records ADD COLUMN liters_used_in_calculation_milli INTEGER")
        db.execSQL("ALTER TABLE fuel_records ADD COLUMN previous_fuel_record_id INTEGER")
        db.execSQL("ALTER TABLE fuel_records ADD COLUMN is_consumption_calculated INTEGER NOT NULL DEFAULT 0")
    }

    private fun seedCategories(db: SQLiteDatabase) {
        val income = listOf("Corrida", "Entrega", "Venda extra", "Gorjeta", "Outro")
        val expense = listOf("Gasolina", "Óleo", "Manutenção", "Alimentação", "Dívida", "Outro")

        income.forEach { insertCategory(db, it, TransactionType.INCOME) }
        expense.forEach { insertCategory(db, it, TransactionType.EXPENSE) }
    }

    private fun insertCategory(db: SQLiteDatabase, name: String, type: TransactionType) {
        db.execSQL(
            "INSERT OR IGNORE INTO categories (name, type) VALUES (?, ?)",
            arrayOf(name, type.name),
        )
    }

    companion object {
        private const val DATABASE_NAME = "motoup.db"
        private const val DATABASE_VERSION = 10
    }
}
