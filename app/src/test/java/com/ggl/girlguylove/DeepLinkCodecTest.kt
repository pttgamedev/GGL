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
    fun `all supported link schemes and payload types round-trip cleanly`() {
        val payloads = listOf(
            DeepLinkPayload.MissionOffer(id = "m_102", from = "Aino", title = "Tuo suklaata", relId = "rel_abc1"),
            DeepLinkPayload.MissionAck(missionId = "m_101", title = "Hae paketti", by = "Mikko", relId = "rel_abc1"),
            DeepLinkPayload.FlowerRequest(id = "fr_9", from = "Aino", qty = 7, note = "Päivän piristys!", relId = "rel_abc1"),
            DeepLinkPayload.FlowerGift(orderId = "GPA.1234-5678", from = "Mikko", qty = 13, note = "Sulle!", relId = "rel_abc1"),
            DeepLinkPayload.FlowerRequest(id = "pr_2", from = "Ville", qty = 2, note = "Kippis!", kind = "pint"),
            DeepLinkPayload.FlowerGift(orderId = "GPA.9999-1111", from = "Ville", qty = 4, note = "Hyvä treeni!", kind = "pint"),
            DeepLinkPayload.PairInvite(relId = "rel_partner1", from = "Aino", fromRole = "GIRL", relKind = "PARTNER", fromFamilyRole = "NONE"),
            DeepLinkPayload.PairInvite(relId = "rel_step1", from = "Matti", fromRole = "FAMILY", relKind = "STEPPARENT", fromFamilyRole = "STEPDAD"),
            DeepLinkPayload.PairAccept(relId = "rel_step1", from = "Onni", fromRole = "FAMILY", relKind = "STEPPARENT", fromFamilyRole = "CHILD"),
            DeepLinkPayload.JewelryGift(orderId = "jew_001", relId = "rel_partner1", from = "Mikko", tier = "GOLD_RING", note = "60 pv!"),
            DeepLinkPayload.EndRelationshipRequest(relId = "rel_partner1", from = "Mikko"),
            DeepLinkPayload.EndRelationshipConfirm(relId = "rel_partner1", from = "Noora")
        )

        payloads.forEach { original ->
            val token = DeepLinkCodec.encodeToken(original)
            assertEquals(original, DeepLinkCodec.decodeFromUri("https://pttgamedev.github.io/GGL/m/#d=$token"))
            assertEquals(original, DeepLinkCodec.decodeFromUri("https://pttgamedev.github.io/GGL/m#d=$token"))
            assertEquals(original, DeepLinkCodec.decodeFromUri("ggl://open#d=$token"))
            assertEquals(original, DeepLinkCodec.decodeFromUri("ggl://open?d=$token"))
        }
    }

    @Test
    fun `malformed, out-of-range GPS, invalid quantities, and blank payloads are rejected`() {
        assertNull(DeepLinkCodec.decodeFromUri("https://pttgamedev.github.io/GGL/m"))
        assertNull(DeepLinkCodec.decodeFromUri("https://pttgamedev.github.io/GGL/m#d=not_valid_base64!!!"))
        assertNull(DeepLinkCodec.decodeFromUri("not a valid uri :::"))

        // Invalid GPS coordinates
        val badLat = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.MissionOffer(id = "m1", from = "A", title = "T", lat = 120.0, lng = 24.0)
        )
        assertNull(DeepLinkCodec.decodeFromUri(badLat))

        // Partial GPS (lat without lng)
        val halfGps = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.MissionOffer(id = "m2", from = "A", title = "T", lat = 60.1, lng = null)
        )
        assertNull(DeepLinkCodec.decodeFromUri(halfGps))

        // Blank title
        val blankTitle = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.MissionOffer(id = "m3", from = "A", title = "   ")
        )
        assertNull(DeepLinkCodec.decodeFromUri(blankTitle))

        // Excessive or zero gift quantity
        val badGift = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.FlowerGift(orderId = "o1", from = "A", qty = 500)
        )
        assertNull(DeepLinkCodec.decodeFromUri(badGift))
        val zeroGift = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.FlowerGift(orderId = "o2", from = "A", qty = 0)
        )
        assertNull(DeepLinkCodec.decodeFromUri(zeroGift))

        // Oversized token rejected before decode
        assertNull(DeepLinkCodec.decodeToken("A".repeat(9000)))
    }
}
