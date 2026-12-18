package com.nexora.tv

internal fun normalizeLauncherMode(saved: String?): String = when(saved) {
    "lite" -> "lite"
    "premium", "ultra" -> "ultra"
    else -> "pro"
}
internal fun matchesLauncherApp(name: String, packageName: String, query: String): Boolean =
    name.contains(query.trim(), ignoreCase = true) || packageName.contains(query.trim(), ignoreCase = true)
