package dev.downlevel.firedns.data

import dev.downlevel.firedns.dns.UpdateBlocklist
import kotlinx.serialization.Serializable

/** All persisted app state (a single DataStore JSON file). */
@Serializable
data class Settings(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val activeProfileId: String = Presets.default.id,
    val vpnDesiredOn: Boolean = false,
    val autostartOnBoot: Boolean = true,
    val fallbackEnabled: Boolean = true,
    /** Blocks the domains Fire OS uses for system updates (see dns/UpdateBlocklist), with any profile. */
    val blockSystemUpdates: Boolean = false,
    val onboardingDone: Boolean = false,
    /** Daily check of the latest GitHub release (see update/UpdateChecker). */
    val checkUpdates: Boolean = true,
    /** Last versionCode whose "What's new" the user has seen; 0 = never recorded. */
    val lastSeenVersionCode: Int = 0,
    /** Last available versionCode already announced with a notification, so it is not repeated. */
    val notifiedUpdateVersionCode: Int = 0,
    val customProfiles: List<DnsProfile> = emptyList(),
    val appFilterMode: AppFilterMode = AppFilterMode.ALL,
    /** Apps that do not use FireDNS in [AppFilterMode.EXCLUDE]; may contain uninstalled ones. */
    val excludedApps: Set<String> = emptySet(),
    /** Apps that use FireDNS in [AppFilterMode.INCLUDE]; may contain uninstalled ones. */
    val includedApps: Set<String> = emptySet()
) {
    fun findProfile(id: String): DnsProfile? = Presets.byId(id) ?: customProfiles.firstOrNull { it.id == id }

    /** Active profile; if its id no longer exists, the default built-in profile. */
    fun activeProfile(): DnsProfile = findProfile(activeProfileId) ?: Presets.default

    fun appFilter(): AppFilter = AppFilter(
        mode = appFilterMode,
        packages = when (appFilterMode) {
            AppFilterMode.ALL -> emptySet()
            AppFilterMode.EXCLUDE -> excludedApps
            AppFilterMode.INCLUDE -> includedApps
        },
        // Outside the tunnel its queries would never reach FireDNS, and could not be blocked.
        required = if (blockSystemUpdates) setOf(UpdateBlocklist.UPDATER_PACKAGE) else emptySet()
    )

    /** Sets whether an app uses FireDNS in the current mode; the other mode's list is left alone. */
    fun withAppUsing(packageName: String, uses: Boolean): Settings = when (appFilterMode) {
        AppFilterMode.ALL -> this
        AppFilterMode.EXCLUDE ->
            copy(excludedApps = if (uses) excludedApps - packageName else excludedApps + packageName)
        AppFilterMode.INCLUDE ->
            copy(includedApps = if (uses) includedApps + packageName else includedApps - packageName)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}
