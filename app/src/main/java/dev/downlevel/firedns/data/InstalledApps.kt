package dev.downlevel.firedns.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val packageName: String, val label: String, val isSystem: Boolean)

/**
 * Apps the user can open from the launcher. The manifest declares the same intents in `<queries>`:
 * from Android 11 any other app is invisible to FireDNS.
 */
class InstalledApps(private val context: Context) {

    private val packageManager: PackageManager get() = context.packageManager

    /** Sorted by name, without FireDNS. */
    suspend fun load(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val collator = Collator.getInstance()
        listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER)
            .flatMap { packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(it), 0) }
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filterNot { it.packageName == context.packageName }
            .map {
                InstalledApp(
                    packageName = it.packageName,
                    label = it.loadLabel(packageManager).toString(),
                    isSystem = it.flags and ApplicationInfo.FLAG_SYSTEM != 0
                )
            }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    /** `null` if the app was uninstalled meanwhile. */
    suspend fun icon(packageName: String, sizePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun isInstalled(packageName: String): Boolean = try {
        packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
