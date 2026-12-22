package com.nexora.tv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import java.util.Locale

/** Platform boundary: discover packages without holding an Activity reference. */
internal class TvAppRepository(private val context: Context) {
    @Suppress("DEPRECATION")
    fun installedApps(): List<TvApp> {
        val pm = context.packageManager
        val tvIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val mobileIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return (pm.queryIntentActivities(tvIntent, 0) + pm.queryIntentActivities(mobileIntent, 0))
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map {
                TvApp(
                    name = it.loadLabel(pm).toString(),
                    component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                    resolveInfo = it
                )
            }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }
}

data class TvApp(val name: String, val component: ComponentName, val resolveInfo: android.content.pm.ResolveInfo) {
    val packageName: String get() = component.packageName
}

