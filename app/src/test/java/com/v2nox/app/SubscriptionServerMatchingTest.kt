package com.v2nox.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionServerMatchingTest {
    @Test
    fun keepsSelectionWhenALinkLabelChanges() {
        val old = server("selected", "Old label", "original")
        val renamed = server("incoming", "New label", "original")

        val updated = matchSubscriptionServers(listOf(old), listOf(renamed), "subscription")

        assertEquals(listOf(renamed.copy(id = old.id, subscriptionId = "subscription")), updated)
    }

    @Test
    fun keepsTheUniqueMatchingEndpointWhenParametersChange() {
        val old = server("selected", "Frankfurt", "original")
        val unrelated = server("unrelated", "Paris", "other").copy(address = "paris.example")
        val changed = server("incoming", "Frankfurt", "replacement")

        val updated = matchSubscriptionServers(listOf(old), listOf(unrelated, changed), "subscription")

        assertEquals(listOf("unrelated", "selected"), updated.map { it.id })
        assertEquals(changed.rawUrl, updated.last().rawUrl)
    }

    @Test
    fun doesNotAssignAnExistingIdToAnAmbiguousEndpoint() {
        val first = server("old-first", "Frankfurt", "first")
        val second = server("old-second", "Frankfurt", "second")
        val changed = server("incoming", "Frankfurt", "replacement")

        val updated = matchSubscriptionServers(listOf(first, second), listOf(changed), "subscription")

        assertEquals("incoming", updated.single().id)
    }

    private fun server(id: String, label: String, credential: String) = ServerConfig(
        id = id,
        name = label,
        address = "frankfurt.example",
        port = 443,
        rawUrl = "vless://$credential@frankfurt.example:443#$label",
    )
}
