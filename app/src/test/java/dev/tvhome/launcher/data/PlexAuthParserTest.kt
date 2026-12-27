package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlexAuthParserTest {
    @Test
    fun parsesFourCharacterPinAndPendingAuth() {
        val pin = PlexAuthParser.parsePin(
            """{"id":1157,"code":"X76N","authToken":null,"expiresIn":900}""",
        )
        requireNotNull(pin)
        assertEquals(1157L, pin.id)
        assertEquals("X76N", pin.code)
        assertEquals(4, pin.code.length)
        assertNull(pin.authToken)
        assertEquals(900, pin.expiresIn)
    }

    @Test
    fun parsesCompletedPinAuthToken() {
        val pin = PlexAuthParser.parsePin(
            """{"id":1157,"code":"X76N","authToken":"tok_abc","expiresIn":800}""",
        )
        requireNotNull(pin)
        assertEquals("tok_abc", pin.authToken)
    }

    @Test
    fun prefersOwnedServerAndLocalLanConnection() {
        val servers = PlexAuthParser.parseServers(sampleResources(), accountToken = "account")
        assertEquals(listOf("Friend NAS", "Home PMS"), servers.map { it.name })
        val picked = PlexAuthParser.pickServer(servers)
        requireNotNull(picked)
        assertEquals("Home PMS", picked.name)
        assertEquals("http://192.168.1.8:32400", picked.uri)
        assertEquals("home-token", picked.accessToken)
        assertTrue(DiscoverPills.plexPillAlwaysVisible())
        assertEquals(
            listOf(
                DiscoverFilter.All,
                DiscoverFilter.Netflix,
                DiscoverFilter.Prime,
                DiscoverFilter.AppleTv,
                DiscoverFilter.Plex,
            ),
            DiscoverPills.filters(),
        )
    }

    @Test
    fun sharedServerUsesResourceAccessTokenAndFallsBackWhenBlank() {
        val servers = PlexAuthParser.parseServers(
            """
            [
              {
                "name": "Brother NAS",
                "clientIdentifier": "brother",
                "provides": "server",
                "owned": false,
                "accessToken": "shared-server-token",
                "connections": [
                  {"uri":"https://brother.plex.direct:32400","local":false,"relay":false,"protocol":"https"}
                ]
              },
              {
                "name": "Legacy Share",
                "clientIdentifier": "legacy",
                "provides": "server",
                "owned": false,
                "accessToken": "",
                "connections": [
                  {"uri":"https://legacy.plex.direct:32400","local":false,"relay":false,"protocol":"https"}
                ]
              }
            ]
            """.trimIndent(),
            accountToken = "personal-auth-token",
        )
        assertEquals(2, servers.size)
        assertEquals("shared-server-token", servers[0].accessToken)
        assertFalse(servers[0].owned)
        assertEquals("Brother NAS (Shared)", servers[0].displayName)
        assertEquals("personal-auth-token", servers[1].accessToken)
        val picked = PlexAuthParser.pickServer(servers)
        requireNotNull(picked)
        assertEquals("Brother NAS", picked.name)
        assertEquals("shared-server-token", picked.accessToken)
    }

    @Test
    fun sharedServersPreferRemoteHttpsThenRelayThenLocal() {
        val connections = listOf(
            PlexConnection("http://192.168.1.40:32400", local = true, relay = false, protocol = "http"),
            PlexConnection("https://relay.plex.direct:32400", local = false, relay = true, protocol = "https"),
            PlexConnection("https://brother.plex.direct:32400", local = false, relay = false, protocol = "https"),
        )
        assertEquals(
            listOf(
                "https://brother.plex.direct:32400",
                "https://relay.plex.direct:32400",
                "http://192.168.1.40:32400",
            ),
            PlexAuthParser.orderedConnections(owned = false, connections).map { it.uri },
        )
        assertEquals(
            listOf(
                "http://192.168.1.40:32400",
                "https://brother.plex.direct:32400",
                "https://relay.plex.direct:32400",
            ),
            PlexAuthParser.orderedConnections(owned = true, connections).map { it.uri },
        )
        val shared = PlexAuthParser.parseServers(
            """
            [
              {
                "name": "Brother NAS",
                "clientIdentifier": "brother",
                "provides": "server",
                "owned": false,
                "accessToken": "shared-server-token",
                "connections": [
                  {"uri":"http://192.168.1.40:32400","local":true,"relay":false,"protocol":"http"},
                  {"uri":"https://relay.plex.direct:32400","local":false,"relay":true,"protocol":"https"},
                  {"uri":"https://brother.plex.direct:32400","local":false,"relay":false,"protocol":"https"}
                ]
              }
            ]
            """.trimIndent(),
            accountToken = "personal-auth-token",
        )
        assertEquals("https://brother.plex.direct:32400", shared.single().uri)
    }

    @Test
    fun pickReachablePrefersReachableSharedWhenOwnedIsDown() {
        val owned = PlexServer("Home PMS", "home", owned = true, accessToken = "home", uri = "http://192.168.1.8:32400")
        val shared = PlexServer("Brother NAS", "brother", owned = false, accessToken = "shared", uri = "https://brother.plex.direct:32400")
        val picked = PlexAuthParser.pickReachable(
            listOf(
                PlexResolveResult(owned, reachable = false),
                PlexResolveResult(shared, reachable = true),
            ),
        )
        requireNotNull(picked)
        assertEquals("Brother NAS", picked.name)
        assertEquals("shared", picked.accessToken)
    }

    private fun sampleResources(): String = """
            [
              {
                "name": "Friend NAS",
                "clientIdentifier": "friend",
                "provides": "server",
                "owned": false,
                "accessToken": "friend-token",
                "connections": [
                  {"uri":"https://friend.plex.direct:32400","local":false,"relay":false,"protocol":"https"}
                ]
              },
              {
                "name": "Home PMS",
                "clientIdentifier": "home",
                "provides": "server",
                "owned": true,
                "accessToken": "home-token",
                "connections": [
                  {"uri":"https://relay.plex.direct:32400","local":false,"relay":true,"protocol":"https"},
                  {"uri":"https://home.plex.direct:32400","local":false,"relay":false,"protocol":"https"},
                  {"uri":"http://192.168.1.8:32400","local":true,"relay":false,"protocol":"http"}
                ]
              },
              {
                "name": "Phone",
                "provides": "player",
                "owned": true,
                "connections": [{"uri":"http://192.168.1.9:32500","local":true}]
              }
            ]
    """.trimIndent()
}
