package com.example.droidscope.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import java.io.File

data class AppSummary(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isSystem: Boolean,
    val installedAt: Long,
    val updatedAt: Long,
)

data class AppPermission(val name: String, val granted: Boolean, val dangerous: Boolean)

data class AppDetails(
    val summary: AppSummary,
    val versionCode: Long,
    val targetSdk: Int,
    val minSdk: Int?,
    val apkBytes: Long,
    val splitCount: Int,
    val installer: String?,
    val uid: Int,
    val enabled: Boolean,
    val debuggable: Boolean,
    val activities: Int,
    val services: Int,
    val receivers: Int,
    val providers: Int,
    val permissions: List<AppPermission>,
)

class AppsRepository(private val context: Context) {
    private val pm = context.packageManager
    private val iconCache = LruCache<String, Bitmap>(150)

    /** Apps visible to DroidScope (those with a launcher entry on Android 11+, all apps on older versions). */
    fun list(): List<AppSummary> {
        val pkgs = if (Build.VERSION.SDK_INT >= 33) pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getInstalledPackages(0)
        return pkgs.mapNotNull { it.toSummary() }.sortedBy { it.label.lowercase() }
    }

    fun details(packageName: String): AppDetails? {
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        val info = try {
            if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            else @Suppress("DEPRECATION") pm.getPackageInfo(packageName, flags)
        } catch (_: Exception) { return null }
        val ai = info.applicationInfo ?: return null
        val summary = info.toSummary() ?: return null
        val perms = info.requestedPermissions.orEmpty().mapIndexed { i, name ->
            val granted = (info.requestedPermissionsFlags?.getOrNull(i) ?: 0) and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            val dangerous = try {
                val pi = pm.getPermissionInfo(name, 0)
                val base = if (Build.VERSION.SDK_INT >= 28) pi.protection else @Suppress("DEPRECATION") (pi.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE)
                base == PermissionInfo.PROTECTION_DANGEROUS
            } catch (_: Exception) { false }
            AppPermission(name, granted, dangerous)
        }.sortedWith(compareByDescending<AppPermission> { it.dangerous }.thenBy { it.name })
        val splits = ai.splitSourceDirs.orEmpty()
        val bytes = (listOf(ai.sourceDir) + splits).sumOf { runCatching { File(it).length() }.getOrDefault(0L) }
        val installer = try {
            if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(packageName).installingPackageName
            else @Suppress("DEPRECATION") pm.getInstallerPackageName(packageName)
        } catch (_: Exception) { null }
        return AppDetails(
            summary = summary,
            versionCode = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong(),
            targetSdk = ai.targetSdkVersion,
            minSdk = if (Build.VERSION.SDK_INT >= 24) ai.minSdkVersion else null,
            apkBytes = bytes,
            splitCount = splits.size,
            installer = installer?.let { installerLabel(it) },
            uid = ai.uid,
            enabled = ai.enabled,
            debuggable = ai.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
            activities = info.activities?.size ?: 0,
            services = info.services?.size ?: 0,
            receivers = info.receivers?.size ?: 0,
            providers = info.providers?.size ?: 0,
            permissions = perms,
        )
    }

    fun icon(packageName: String, sizePx: Int): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            pm.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).also { iconCache.put(packageName, it) }
        } catch (_: Exception) { null }
    }

    fun launchIntent(packageName: String): Intent? = pm.getLaunchIntentForPackage(packageName)

    private fun installerLabel(pkg: String) = when (pkg) {
        "com.android.vending" -> "Google Play Store"
        "com.google.android.packageinstaller", "com.android.packageinstaller" -> "Package Installer (sideloaded)"
        "com.amazon.venezia" -> "Amazon Appstore"
        "com.sec.android.app.samsungapps" -> "Galaxy Store"
        "com.huawei.appmarket" -> "Huawei AppGallery"
        "com.android.shell" -> "ADB"
        else -> pkg
    }

    private fun PackageInfo.toSummary(): AppSummary? {
        val ai = applicationInfo ?: return null
        return AppSummary(
            packageName = packageName,
            label = ai.loadLabel(pm).toString(),
            versionName = versionName ?: "—",
            isSystem = ai.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
            installedAt = firstInstallTime,
            updatedAt = lastUpdateTime,
        )
    }
}
