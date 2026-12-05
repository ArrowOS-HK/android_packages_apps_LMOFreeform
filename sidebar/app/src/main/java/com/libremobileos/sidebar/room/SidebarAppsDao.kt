package com.libremobileos.sidebar.room

import android.content.ContentValues
import android.database.sqlite.SQLiteOpenHelper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @author sunshine
 * @date 2021/1/31
 */
class SidebarAppsDao(private val dbHelper: SQLiteOpenHelper) {
    private val allFlow = MutableStateFlow<List<SidebarAppsEntity>?>(queryAll())
    private val allLiveData = MutableLiveData<List<SidebarAppsEntity>?>(allFlow.value)
    private val allNameLiveData = MutableLiveData<List<String>?>(
        allFlow.value?.map { it.packageName }
    )

    private fun notifyChanged() {
        val list = queryAll()
        allFlow.value = list
        allLiveData.postValue(list)
        allNameLiveData.postValue(list.map { it.packageName })
    }

    private fun queryAll(): List<SidebarAppsEntity> {
        val result = ArrayList<SidebarAppsEntity>()
        val db = dbHelper.readableDatabase
        db.rawQuery(
            "SELECT sortNum, packageName, activityName, userId FROM ${MyDatabase.TABLE_SIDEBAR_APPS}",
            null
        ).use { cursor ->
            val sortIdx = cursor.getColumnIndexOrThrow("sortNum")
            val pkgIdx = cursor.getColumnIndexOrThrow("packageName")
            val actIdx = cursor.getColumnIndexOrThrow("activityName")
            val userIdx = cursor.getColumnIndexOrThrow("userId")
            while (cursor.moveToNext()) {
                result.add(
                    SidebarAppsEntity(
                        cursor.getInt(sortIdx),
                        cursor.getString(pkgIdx),
                        cursor.getString(actIdx),
                        cursor.getInt(userIdx)
                    )
                )
            }
        }
        return result
    }

    @Synchronized
    fun insert(packageName: String, activityName: String, userId: Int) {
        val values = ContentValues().apply {
            put("packageName", packageName)
            put("activityName", activityName)
            put("userId", userId)
        }
        dbHelper.writableDatabase.insert(MyDatabase.TABLE_SIDEBAR_APPS, null, values)
        notifyChanged()
    }

    @Synchronized
    fun delete(packageName: String, activityName: String, userId: Int) {
        dbHelper.writableDatabase.delete(
            MyDatabase.TABLE_SIDEBAR_APPS,
            "packageName = ? AND activityName = ? AND userId = ?",
            arrayOf(packageName, activityName, userId.toString())
        )
        notifyChanged()
    }

    fun getAll(): LiveData<List<SidebarAppsEntity>?> = allLiveData

    fun getAllByFlow(): Flow<List<SidebarAppsEntity>?> = allFlow.asStateFlow()

    fun getAllName(): LiveData<List<String>?> = allNameLiveData

    @Synchronized
    fun getAllWithoutLiveData(): List<SidebarAppsEntity>? = queryAll()

    @Synchronized
    fun getCount(): Int {
        dbHelper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MyDatabase.TABLE_SIDEBAR_APPS}",
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun deleteAll() {
        dbHelper.writableDatabase.delete(MyDatabase.TABLE_SIDEBAR_APPS, null, null)
        notifyChanged()
    }

    @Synchronized
    fun deleteList(sidebarAppsEntityList: List<SidebarAppsEntity>) {
        if (sidebarAppsEntityList.isEmpty()) return
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            sidebarAppsEntityList.forEach { entity ->
                db.delete(
                    MyDatabase.TABLE_SIDEBAR_APPS,
                    "sortNum = ?",
                    arrayOf(entity.sortNum.toString())
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        notifyChanged()
    }

    @Synchronized
    fun update(entity: SidebarAppsEntity) {
        val values = ContentValues().apply {
            put("packageName", entity.packageName)
            put("activityName", entity.activityName)
            put("userId", entity.userId)
        }
        dbHelper.writableDatabase.update(
            MyDatabase.TABLE_SIDEBAR_APPS,
            values,
            "sortNum = ?",
            arrayOf(entity.sortNum.toString())
        )
        notifyChanged()
    }
}
