package dev.downlevel.firedns.dns

/**
 * Domains Fire OS uses to look for and download system updates. Collected from public guides, some of
 * them old, and not confirmed on current Fire OS versions: Amazon has changed them before.
 */
object UpdateBlocklist {
    private val domains = setOf(
        "softwareupdates.amazon.com",
        "updates.amazon.com",
        "amzdigitaldownloads.edgesuite.net",
        "amzdigital-a.akamaihd.net"
    )

    /** Whether [name] (lowercase) is one of the [domains] or a subdomain of one. */
    fun matches(name: String): Boolean = domains.any { name == it || name.endsWith(".$it") }
}
