package dev.downlevel.firedns.dns

/**
 * Domains Fire OS uses to look for and download system updates. On Fire OS 7.7.1.8 the update check
 * was seen using softwareupdates.amazon.com; the others come from public guides, some of them old, and
 * are not confirmed. Amazon has changed these domains before.
 */
object UpdateBlocklist {
    /** Fire OS updater: a system app without an icon, so the user cannot pick it in the app list. */
    const val UPDATER_PACKAGE = "com.amazon.device.software.ota"

    private val domains = setOf(
        "softwareupdates.amazon.com",
        "updates.amazon.com",
        "amzdigitaldownloads.edgesuite.net",
        "amzdigital-a.akamaihd.net"
    )

    /** Whether [name] (lowercase) is one of the [domains] or a subdomain of one. */
    fun matches(name: String): Boolean = domains.any { name == it || name.endsWith(".$it") }
}
