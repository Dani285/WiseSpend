package com.example.wisespend

import android.app.Application
import com.example.wisespend.data.DatabaseHelper
import com.example.wisespend.data.ExpenseRepository

class WiseSpendApp : Application() {
    val databaseHelper: DatabaseHelper by lazy { DatabaseHelper.getInstance(this) }
    val repository: ExpenseRepository by lazy { ExpenseRepository(databaseHelper) }

    override fun onCreate() {
        super.onCreate()
        // Ensure asset DB is copied early so first screen opens with data.
        runCatching { databaseHelper.openDatabase() }
            .onFailure {
                databaseHelper.resetFromAsset()
                databaseHelper.openDatabase()
            }
    }
}
