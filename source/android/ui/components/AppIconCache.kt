package com.prachir.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.prachir.data.PopularAppCatalog

/**
 * High-performance global LRU cache for downscaled app icons (96x96px).
 * Eliminates repetitive Drawable-to-Bitmap decoding and up-front PackageManager icon Binder IPC
 * by loading installed & catalog icons on-demand as rows enter the viewport.
 */
object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(300)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun getOrCreate(packageName: String, drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null
        cache.get(packageName)?.let { return it }

        return runCatching {
            val targetSize = 96
            val bm = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bm)
            drawable.setBounds(0, 0, targetSize, targetSize)
            drawable.draw(canvas)
            val imgBm = bm.asImageBitmap()
            cache.put(packageName, imgBm)
            imgBm
        }.getOrNull()
    }

    /**
     * Resolves an installed package icon via PackageManager first, falling back cleanly
     * to the bundled exact catalog drawable when not installed on this device.
     */
    fun loadForPackage(context: Context, packageName: String, iconResId: Int = 0): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        val pmDrawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
        if (pmDrawable != null) {
            return getOrCreate(packageName, pmDrawable)
        }
        val resolvedResId = if (iconResId != 0) iconResId else PopularAppCatalog.iconResIdForPackage(packageName)
        val catDrawable = PopularAppCatalog.loadDrawable(context, resolvedResId) ?: return null
        return getOrCreate(packageName, catDrawable)
    }

    fun invalidate(packageName: String) {
        cache.remove(packageName)
    }

    fun clear() {
        cache.evictAll()
    }
}
