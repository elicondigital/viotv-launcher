package dev.tvhome.launcher.data

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

class AppRepository(
    private val packageManager: PackageManager,
    private val selfPackage: String,
) {
    private val artworkCache = LruCache<String, AppArtwork>(128)

    fun loadApps(): List<AppRecord> {
        val leanback = query(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcher = query(Intent.CATEGORY_LAUNCHER)
        val merged = LinkedHashMap<String, ResolveInfo>()

        leanback.forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg != selfPackage) merged[pkg] = info
        }
        launcher.forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg != selfPackage && pkg !in merged) {
                merged[pkg] = info
            }
        }

        return merged.values.map { info -> toRecord(info, leanbackPackages = leanback.map { it.activityInfo.packageName }.toSet()) }
            .sortedBy { it.label.lowercase() }
    }

    fun artwork(app: AppRecord): AppArtwork {
        artworkCache.get(app.packageName)?.let { return it }
        val loaded = loadArtwork(app)
        artworkCache.put(app.packageName, loaded)
        return loaded
    }

    fun invalidateArtwork() {
        artworkCache.evictAll()
    }

    fun launchIntent(packageName: String): Intent? {
        return packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: packageManager.getLaunchIntentForPackage(packageName)
    }

    private fun query(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    private fun toRecord(info: ResolveInfo, leanbackPackages: Set<String>): AppRecord {
        val activity = info.activityInfo
        val packageName = activity.packageName
        val label = info.loadLabel(packageManager)?.toString()?.ifBlank { packageName } ?: packageName
        val category = activity.applicationInfo.category
        val banner = loadBannerDrawable(info)
        return AppRecord(
            packageName = packageName,
            activityName = activity.name,
            label = label,
            isLeanback = packageName in leanbackPackages,
            hasBanner = banner != null,
            autoRowId = Categorizer.categorize(packageName, label, category),
        )
    }

    private fun loadArtwork(app: AppRecord): AppArtwork {
        val intent = Intent(Intent.ACTION_MAIN).setClassName(app.packageName, app.activityName)
        val resolve = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, 0)
        }
        val banner = resolve?.let { loadBannerDrawable(it) }
        if (banner != null) {
            return AppArtwork(image = banner.toImageBitmap(), isBanner = true)
        }
        val icon = runCatching { packageManager.getApplicationIcon(app.packageName) }.getOrNull()
        return AppArtwork(image = icon?.toImageBitmap(), isBanner = false)
    }

    private fun loadBannerDrawable(info: ResolveInfo): Drawable? {
        val activityBanner = runCatching { info.activityInfo.loadBanner(packageManager) }.getOrNull()
        if (activityBanner != null) return activityBanner
        return runCatching { info.activityInfo.applicationInfo.loadBanner(packageManager) }.getOrNull()
    }
}

data class AppArtwork(
    val image: ImageBitmap?,
    val isBanner: Boolean,
)

private fun Drawable.toImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
