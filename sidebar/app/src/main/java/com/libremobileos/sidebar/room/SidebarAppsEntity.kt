package com.libremobileos.sidebar.room

/**
 * @author sunshine
 * @date 2021/1/31
 */
class SidebarAppsEntity(
    val sortNum: Int,
    var packageName: String,
    var activityName: String,
    var userId: Int = 0
) {
    override fun toString(): String {
        return "SidebarAppsEntity(sortNum=$sortNum, packageName='$packageName')"
    }
}
