package dev.downlevel.firedns.data

import kotlinx.serialization.Serializable

@Serializable
enum class AppFilterMode {
    /** Every app uses FireDNS. */
    ALL,

    /** Every app except the chosen ones. */
    EXCLUDE,

    /** Only the chosen apps. */
    INCLUDE
}

/**
 * Which apps use FireDNS; [packages] are the apps chosen for [mode] (empty for [AppFilterMode.ALL]).
 * [required] are system apps a feature needs in the tunnel: added to the chosen ones in
 * [AppFilterMode.INCLUDE], never shown to the user as their choice.
 */
data class AppFilter(
    val mode: AppFilterMode,
    val packages: Set<String>,
    val required: Set<String> = emptySet()
) {

    /** Whether the user wants [packageName] to use FireDNS. */
    fun uses(packageName: String): Boolean = when (mode) {
        AppFilterMode.ALL -> true
        AppFilterMode.EXCLUDE -> packageName !in packages
        AppFilterMode.INCLUDE -> packageName in packages
    }

    /**
     * The app list for `VpnService.Builder`. Uninstalled apps are dropped, because Android rejects them.
     * FireDNS itself always stays outside the tunnel, otherwise its upstream traffic would loop.
     *
     * [AppFilterMode.INCLUDE] with no installed app means every app: Android has no "no app" tunnel (an
     * empty allowlist already means all apps, FireDNS included), so the default behavior is kept.
     */
    fun tunnelApps(ownPackage: String, isInstalled: (String) -> Boolean): TunnelApps {
        val installed = packages.filterTo(mutableSetOf()) { it != ownPackage && isInstalled(it) }
        return when {
            mode == AppFilterMode.INCLUDE && installed.isNotEmpty() ->
                TunnelApps.Only(installed + required.filter(isInstalled))
            mode == AppFilterMode.EXCLUDE -> TunnelApps.AllExcept(installed + ownPackage)
            else -> TunnelApps.AllExcept(setOf(ownPackage))
        }
    }
}

/** Android accepts either an allowlist or a denylist for a VPN, never both. */
sealed interface TunnelApps {
    data class AllExcept(val packages: Set<String>) : TunnelApps

    data class Only(val packages: Set<String>) : TunnelApps
}
