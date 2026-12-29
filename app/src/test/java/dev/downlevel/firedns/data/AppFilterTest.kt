package dev.downlevel.firedns.data

import dev.downlevel.firedns.dns.UpdateBlocklist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterTest {

    private val own = "dev.downlevel.firedns"
    private val installed = setOf(own, "netflix", "browser")

    private fun tunnel(mode: AppFilterMode, vararg packages: String): TunnelApps =
        AppFilter(mode, packages.toSet()).tunnelApps(own) { it in installed }

    @Test
    fun `all apps excludes only FireDNS`() {
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(AppFilterMode.ALL))
    }

    @Test
    fun `exclude adds the installed apps and always FireDNS`() {
        assertEquals(TunnelApps.AllExcept(setOf(own, "netflix")), tunnel(AppFilterMode.EXCLUDE, "netflix", "gone"))
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(AppFilterMode.EXCLUDE))
    }

    @Test
    fun `include keeps the installed apps and never FireDNS`() {
        assertEquals(TunnelApps.Only(setOf("browser")), tunnel(AppFilterMode.INCLUDE, "browser", "gone", own))
    }

    @Test
    fun `include with no installed app falls back to all apps`() {
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(AppFilterMode.INCLUDE))
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(AppFilterMode.INCLUDE, "gone", own))
    }

    @Test
    fun `include adds the required apps only when installed and something is chosen`() {
        fun tunnel(mode: AppFilterMode, chosen: Set<String>, required: String) =
            AppFilter(mode, chosen, setOf(required)).tunnelApps(own) { it in installed + "updater" }
        val only = AppFilterMode.INCLUDE
        assertEquals(TunnelApps.Only(setOf("browser", "updater")), tunnel(only, setOf("browser"), "updater"))
        assertEquals(TunnelApps.Only(setOf("browser")), tunnel(only, setOf("browser"), "gone"))
        // Nothing chosen still means every app, not just the updater.
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(only, emptySet(), "updater"))
        assertEquals(TunnelApps.AllExcept(setOf(own)), tunnel(AppFilterMode.ALL, emptySet(), "updater"))
    }

    @Test
    fun `blocking updates requires the updater without showing it as chosen`() {
        val settings = Settings(appFilterMode = AppFilterMode.INCLUDE, includedApps = setOf("browser"))
        assertEquals(emptySet<String>(), settings.appFilter().required)
        val blocking = settings.copy(blockSystemUpdates = true).appFilter()
        assertEquals(setOf(UpdateBlocklist.UPDATER_PACKAGE), blocking.required)
        assertEquals(setOf("browser"), blocking.packages)
    }

    @Test
    fun `each mode keeps its own app list`() {
        val excluding = Settings(appFilterMode = AppFilterMode.EXCLUDE).withAppUsing("netflix", uses = false)
        assertFalse(excluding.appFilter().uses("netflix"))
        assertTrue(excluding.appFilter().uses("browser"))

        val including = excluding.copy(appFilterMode = AppFilterMode.INCLUDE).withAppUsing("browser", uses = true)
        assertTrue(including.appFilter().uses("browser"))
        assertFalse(including.appFilter().uses("netflix"))

        val back = including.copy(appFilterMode = AppFilterMode.EXCLUDE)
        assertEquals(setOf("netflix"), back.appFilter().packages)
        assertEquals(emptySet<String>(), back.withAppUsing("netflix", uses = true).appFilter().packages)
    }
}
