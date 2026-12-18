package id.web.velxid.play.vnc

import org.junit.Assert.assertEquals
import org.junit.Test

class EndpointNormalizerTest {

    @Test
    fun normalizesBareDomain() {
        assertEquals(
            "wss://demo-game.trycloudflare.com/websockify",
            EndpointNormalizer.normalize("demo-game.trycloudflare.com")
        )
    }

    @Test
    fun normalizesHttpsAndHttpToWss() {
        assertEquals(
            "wss://demo-game.trycloudflare.com/websockify",
            EndpointNormalizer.normalize("https://demo-game.trycloudflare.com")
        )
        assertEquals(
            "wss://demo-game.trycloudflare.com/websockify",
            EndpointNormalizer.normalize("http://demo-game.trycloudflare.com/")
        )
    }

    @Test
    fun preservesWssAndCustomPathAndPort() {
        assertEquals(
            "wss://demo-game.trycloudflare.com/websockify",
            EndpointNormalizer.normalize("wss://demo-game.trycloudflare.com/websockify")
        )
        assertEquals(
            "wss://vnc.velxid.web.id:8443/custom/ws?token=abc",
            EndpointNormalizer.normalize("  https://vnc.velxid.web.id:8443/custom/ws?token=abc  ")
        )
    }

    @Test
    fun preservesExplicitWsScheme() {
        assertEquals(
            "ws://192.168.1.10:6080/websockify",
            EndpointNormalizer.normalize("ws://192.168.1.10:6080")
        )
    }

    @Test
    fun extractsHostLabel() {
        assertEquals(
            "demo-game.trycloudflare.com",
            EndpointNormalizer.extractHostLabel("https://demo-game.trycloudflare.com/websockify")
        )
        assertEquals(
            "127.0.0.1:6080",
            EndpointNormalizer.extractHostLabel("ws://127.0.0.1:6080")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankInput() {
        EndpointNormalizer.normalize("   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedScheme() {
        EndpointNormalizer.normalize("ftp://example.com")
    }
}
