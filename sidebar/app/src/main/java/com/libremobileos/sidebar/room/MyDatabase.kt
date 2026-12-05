package com.libremobileos.sidebar.room

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * @author sunshine
 * @date 2021/1/31
 */
class MyDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    val sidebarAppsDao: SidebarAppsDao by lazy { SidebarAppsDao(this) }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SIDEBAR_APPS (
                sortNum INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                packageName TEXT NOT NULL,
                activityName TEXT NOT NULL,
                userId INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    companion object {
        private const val DB_NAME = "database.db"
        private const val DB_VERSION = 5
        const val TABLE_SIDEBAR_APPS = "SidebarAppsEntity"

        @Volatile
        private var database: MyDatabase? = null

        @Synchronized
        fun getDatabase(context: Context): MyDatabase {
            if (database == null) {
                database = MyDatabase(context.applicationContext)
            }
            return database!!
        }
    }
}
