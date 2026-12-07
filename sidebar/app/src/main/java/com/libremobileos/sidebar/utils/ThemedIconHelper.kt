package com.libremobileos.sidebar.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import com.libremobileos.sidebar.bean.AppInfo
import org.xmlpull.v1.XmlPullParser
import java.util.Calendar

private const val DEFAULT_LAUNCHER_PACKAGE = "com.android.launcher3"
private const val SETTING_SIDEBAR_THEMED_ICONS = "sidebar_themed_icons"

/**
 * Resolves monochrome themed icons from the active launcher's grayscale_icon_map
 * (or each app's AdaptiveIconDrawable.monochrome fallback) with Material You colors.
 */
object ThemedIconHelper {
    private const val TAG = "SidebarThemedIcon"
    private const val TAG_ICON = "icon"
    private const val ATTR_PACKAGE = "package"
    private const val ATTR_DRAWABLE = "drawable"
    private const val LAUNCHER_INSET = 0.2f

    @Volatile
    private var cachedLauncherPkg: String? = null

    @Volatile
    private var cachedIconMap: Map<String, Int>? = null

    fun isThemedIconsEnabled(context: Context): Boolean {
        return Settings.System.getInt(
            context.contentResolver,
            SETTING_SIDEBAR_THEMED_ICONS,
            0
        ) == 1
    }

    fun resolveIcon(
        context: Context,
        appInfo: AppInfo,
        themedEnabled: Boolean,
        isDark: Boolean
    ): Drawable {
        if (!themedEnabled) {
            return appInfo.icon
        }
        val monoForeground = resolveMonochromeForeground(context, appInfo)
            ?: return appInfo.icon

        val (bgColor, fgColor) = if (isDark) {
            context.getColor(android.R.color.system_neutral1_800) to
                context.getColor(android.R.color.system_accent1_100)
        } else {
            context.getColor(android.R.color.system_accent1_100) to
                context.getColor(android.R.color.system_neutral2_700)
        }

        val tintedFg = (monoForeground.constantState?.newDrawable()?.mutate() ?: monoForeground.mutate())
        tintedFg.setTint(fgColor)
        val themedDrawable: Drawable = AdaptiveIconDrawable(ColorDrawable(bgColor), tintedFg)
        return if (appInfo.userId != 0) {
            context.packageManager.getUserBadgedIcon(themedDrawable, UserHandle.of(appInfo.userId))
        } else {
            themedDrawable
        }
    }

    private fun resolveMonochromeForeground(context: Context, appInfo: AppInfo): Drawable? {
        val adaptive = appInfo.icon as? AdaptiveIconDrawable
        adaptive?.monochrome?.let { return it }
        return loadLauncherMonochromeDrawable(context, appInfo.packageName)
            ?.let(::padLauncherDrawable)
    }

    private fun padLauncherDrawable(drawable: Drawable): Drawable {
        val inner = InsetDrawable(drawable.mutate(), LAUNCHER_INSET)
        val extra = AdaptiveIconDrawable.getExtraInsetFraction()
        val outerInset = extra / (1f + 2f * extra)
        return InsetDrawable(inner, outerInset)
    }

    private fun loadLauncherMonochromeDrawable(context: Context, targetPkg: String): Drawable? {
        val pm = context.packageManager
        val launcherPkg = resolveLauncherPackage(pm)
        val launcherRes = runCatching { pm.getResourcesForApplication(launcherPkg) }.getOrNull()
            ?: return null

        val iconMap = getOrLoadIconMap(launcherRes, launcherPkg)
        val resId = iconMap[targetPkg] ?: return null
        return runCatching {
            when (launcherRes.getResourceTypeName(resId)) {
                "drawable" -> launcherRes.getDrawable(resId, null)
                "array" -> resolveArrayDrawable(launcherRes, resId)
                else -> null
            }
        }.onFailure {
            Log.w(TAG, "Failed loading launcher themed drawable for $targetPkg", it)
        }.getOrNull()
    }

    private fun resolveArrayDrawable(res: Resources, arrayId: Int): Drawable? {
        val ta = res.obtainTypedArray(arrayId)
        try {
            val len = ta.length()
            if (len == 0) return null
            if (len >= 31 && res.getResourceEntryName(arrayId).contains("calendar")) {
                val dayIdx = (Calendar.getInstance().get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, len - 1)
                val id = ta.getResourceId(dayIdx, 0)
                if (id != 0 && res.getResourceTypeName(id) == "drawable") {
                    return res.getDrawable(id, null)
                }
            }
            for (i in 0 until len) {
                val id = ta.getResourceId(i, 0)
                if (id != 0 && runCatching { res.getResourceTypeName(id) == "drawable" }.getOrDefault(false)) {
                    return res.getDrawable(id, null)
                }
            }
            return null
        } finally {
            ta.recycle()
        }
    }

    private fun resolveLauncherPackage(pm: PackageManager): String {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
        if (!resolved.isNullOrBlank()) {
            val res = runCatching { pm.getResourcesForApplication(resolved) }.getOrNull()
            if (res != null && res.getIdentifier("grayscale_icon_map", "xml", resolved) != 0) {
                return resolved
            }
        }
        return DEFAULT_LAUNCHER_PACKAGE
    }

    private fun getOrLoadIconMap(res: Resources, launcherPkg: String): Map<String, Int> {
        cachedIconMap?.let { existing ->
            if (cachedLauncherPkg == launcherPkg) {
                return existing
            }
        }
        val parsed = parseGrayscaleIconMap(res, launcherPkg)
        cachedLauncherPkg = launcherPkg
        cachedIconMap = parsed
        return parsed
    }

    private fun parseGrayscaleIconMap(res: Resources, launcherPkg: String): Map<String, Int> {
        val xmlId = res.getIdentifier("grayscale_icon_map", "xml", launcherPkg)
        if (xmlId == 0) return emptyMap()

        val map = HashMap<String, Int>(1024)
        var parser: XmlResourceParser? = null
        try {
            parser = res.getXml(xmlId)
            val depth = parser.depth
            var type = parser.next()
            while (type != XmlPullParser.START_TAG && type != XmlPullParser.END_DOCUMENT) {
                type = parser.next()
            }
            while (((parser.next().also { type = it }) != XmlPullParser.END_TAG || parser.depth > depth) &&
                type != XmlPullParser.END_DOCUMENT
            ) {
                if (type != XmlPullParser.START_TAG) continue
                if (TAG_ICON == parser.name) {
                    val pkg = parser.getAttributeValue(null, ATTR_PACKAGE)
                    val iconId = parser.getAttributeResourceValue(null, ATTR_DRAWABLE, 0)
                    if (!pkg.isNullOrEmpty() && iconId != 0) {
                        map[pkg] = iconId
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to parse grayscale_icon_map from $launcherPkg", e)
        } finally {
            parser?.close()
        }
        return map
    }
}
