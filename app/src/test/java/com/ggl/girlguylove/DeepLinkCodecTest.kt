package com.ggl.girlguylove

import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkCodecTest {

    @Test
    fun `mission offer with Finnish characters and GPS encodes into fragment and decodes cleanly`() {
        val payload = DeepLinkPayload.MissionOffer(
            id = "m_101",
            from = "Aino",
            title = "Hae paketti K-Marketin automaatista",
            desc = "Koodi on 4821 — älä unohda!",
            lat = 60.1699,
            lng = 24.9384,
            loc = "Kamppi",
            rad = 120
        )

        val url = DeepLinkCodec.encodeToUrl(payload)
        assertTrue(url.contains("#d="))
        val decoded = DeepLinkCodec.decodeFromUri(url)
        assertEquals(payload, decoded)
    }

    @Test
    fun `mission ack, flower request, and flower gift round-trip cleanly`() {
        val payloads = listOf(
            DeepLinkPayload.MissionAck(missionId = "m_101", title = "Hae paketti", by = "Mikko"),
            DeepLinkPayload.FlowerRequest(id = "fr_9", from = "Aino", qty = 7, note = "Päivän piristys!"),
            DeepLinkPayload.FlowerGift(orderId = "GPA.1234-5678", from = "Mikko", qty = 13, note = "Sulle!"),
            DeepLinkPayload.FlowerRequest(id = "pr_2", from = "Ville", qty = 2, note = "Kippis!", kind = "pint"),
            DeepLinkPayload.FlowerGift(orderId = "GPA.9999-1111", from = "Ville", qty = 4, note = "Hyvä treeni!", kind = "pint")
        )

        payloads.forEach { original ->
            val url = DeepLinkCodec.encodeToUrl(original)
            assertEquals(original, DeepLinkCodec.decodeFromUri(url))
        }
    }

    @Test
    fun `malformed links return null safely`() {
        assertNull(DeepLinkCodec.decodeFromUri("https://ggl-app.github.io/ggl/m"))
        assertNull(DeepLinkCodec.decodeFromUri("https://ggl-app.github.io/ggl/m#d=not_valid_base64!!!"))
        assertNull(DeepLinkCodec.decodeFromUri("not a valid uri :::"))
    }
}
