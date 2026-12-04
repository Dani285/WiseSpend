package com.example.wisespend.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.io.FileOutputStream

/**
 * Copies [assets/wisespend.db] into the app databases folder on first launch,
 * then opens it with the platform SQLite API (no Room schema validation).
 */
class DatabaseHelper private constructor(
    private val context: Context
) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase?) = Unit

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) = Unit

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        db.execSQL("PRAGMA foreign_keys=ON;")
    }

    fun openDatabase(): SQLiteDatabase {
        ensureCopied()
        return writableDatabase
    }

    private fun ensureCopied() {
        val dbFile = context.getDatabasePath(DB_NAME)
        if (dbFile.exists() && dbFile.length() > 0L) return

        dbFile.parentFile?.mkdirs()
        // Remove broken partial copies
        listOf(dbFile, File(dbFile.path + "-shm"), File(dbFile.path + "-wal"), File(dbFile.path + "-journal"))
            .forEach { if (it.exists()) it.delete() }

        context.assets.open(ASSET_NAME).use { input ->
            FileOutputStream(dbFile).use { output -> input.copyTo(output) }
        }
    }

    fun resetFromAsset() {
        close()
        val dbFile = context.getDatabasePath(DB_NAME)
        listOf(dbFile, File(dbFile.path + "-shm"), File(dbFile.path + "-wal"), File(dbFile.path + "-journal"))
            .forEach { if (it.exists()) it.delete() }
        ensureCopied()
    }

    companion object {
        const val DB_NAME = "wisespend.db"
        private const val ASSET_NAME = "wisespend.db"
        private const val DB_VERSION = 1

        @Volatile
        private var INSTANCE: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DatabaseHelper(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
