package com.example.motoup.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.TransactionType

class CategoryDao(private val db: SQLiteDatabase) {
    fun getAll(): List<CategoryEntity> {
        val cursor = db.rawQuery(
            "SELECT id, name, type FROM categories ORDER BY type, name",
            emptyArray(),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        CategoryEntity(
                            id = it.getLong(0),
                            name = it.getString(1),
                            type = TransactionType.fromStorage(it.getString(2)),
                        )
                    )
                }
            }
        }
    }

    fun getByType(type: TransactionType): List<CategoryEntity> {
        val cursor = db.rawQuery(
            "SELECT id, name, type FROM categories WHERE type = ? ORDER BY name",
            arrayOf(type.name),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        CategoryEntity(
                            id = it.getLong(0),
                            name = it.getString(1),
                            type = TransactionType.fromStorage(it.getString(2)),
                        )
                    )
                }
            }
        }
    }

    fun getById(id: Long): CategoryEntity? {
        val cursor = db.rawQuery(
            "SELECT id, name, type FROM categories WHERE id = ?",
            arrayOf(id.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) {
                CategoryEntity(
                    id = it.getLong(0),
                    name = it.getString(1),
                    type = TransactionType.fromStorage(it.getString(2)),
                )
            } else {
                null
            }
        }
    }

    fun insert(category: CategoryEntity): Long {
        val values = ContentValues().apply {
            if (category.id > 0) put("id", category.id)
            put("name", category.name.trim())
            put("type", category.type.name)
        }
        return db.insertWithOnConflict("categories", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun update(category: CategoryEntity) {
        val values = ContentValues().apply {
            put("name", category.name.trim())
            put("type", category.type.name)
        }
        db.update("categories", values, "id = ?", arrayOf(category.id.toString()))
    }

    fun delete(categoryId: Long) {
        db.delete("categories", "id = ?", arrayOf(categoryId.toString()))
    }
}
