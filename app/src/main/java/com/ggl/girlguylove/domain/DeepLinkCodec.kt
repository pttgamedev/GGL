package com.ggl.girlguylove.domain

import com.ggl.girlguylove.config.AppConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

@Serializable
sealed class DeepLinkPayload {
    @Serializable
    @SerialName("mo")
    data class MissionOffer(
        val id: String,
        val from: String,
        val title: String,
        val desc: String = "",
        val lat: Double? = null,
        val lng: Double? = null,
        val loc: String? = null,
        val rad: Int = GameRules.DEFAULT_GPS_RADIUS_METERS,
        val relId: String? = null
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("ma")
    data class MissionAck(
        val missionId: String,
        val title: String,
        val by: String,
        val relId: String? = null
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("fr")
    data class FlowerRequest(
        val id: String,
        val from: String,
        val qty: Int,
        val note: String = "",
        val kind: String = "flower",
        val relId: String? = null
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("fg")
    data class FlowerGift(
        val orderId: String,
        val from: String,
        val qty: Int,
        val note: String = "",
        val kind: String = "flower",
        val relId: String? = null
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("pi")
    data class PairInvite(
        val relId: String,
        val from: String,
        val fromRole: String = "GIRL",
        val relKind: String = "PARTNER",
        val fromFamilyRole: String = "NONE"
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("pa")
    data class PairAccept(
        val relId: String,
        val from: String,
        val fromRole: String = "GUY",
        val relKind: String = "PARTNER",
        val fromFamilyRole: String = "NONE"
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("jg")
    data class JewelryGift(
        val orderId: String,
        val relId: String? = null,
        val from: String,
        val tier: String,
        val note: String = ""
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("er")
    data class EndRelationshipRequest(
        val relId: String,
        val from: String
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("ec")
    data class EndRelationshipConfirm(
        val relId: String,
        val from: String
    ) : DeepLinkPayload()
}

/**
 * Encodes and decodes compact Deflate + Base64URL payloads inside the URL fragment (#d=...).
 * Using the fragment ensures mission and flower payloads never leave the device in HTTP requests.
 */
object DeepLinkCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        classDiscriminator = "k"
    }

    private const val MAX_TOKEN_CHARS = 8_192
    private const val MAX_COMPRESSED_BYTES = 6_144
    private const val MAX_ID_LEN = 64
    private const val MAX_NAME_LEN = 80
    private const val MAX_TITLE_LEN = 160
    private const val MAX_BODY_LEN = 400

    fun encodeToken(payload: DeepLinkPayload): String {
        val rawBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val compressed = deflate(rawBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
    }

    fun encodeToUrl(
        payload: DeepLinkPayload,
        baseUrl: String = AppConfig.DEEP_LINK_BASE_URL
    ): String {
        val token = encodeToken(payload)
        return "$baseUrl#d=$token"
    }

    fun decodeToken(token: String): DeepLinkPayload? = runCatching {
        val trimmed = token.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TOKEN_CHARS) return null
        val compressed = Base64.getUrlDecoder().decode(trimmed)
        if (compressed.isEmpty() || compressed.size > MAX_COMPRESSED_BYTES) return null
        val rawBytes = inflate(compressed)
        val decoded = json.decodeFromString<DeepLinkPayload>(String(rawBytes, Charsets.UTF_8))
        validatePayload(decoded)
    }.getOrNull()

    fun decodeFromUri(uriString: String): DeepLinkPayload? = runCatching {
        val trimmed = uriString.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TOKEN_CHARS + 256) return null
        val uri = URI(trimmed)
        val fragmentToken = extractParam(uri.rawFragment, "d")
        val queryToken = extractParam(uri.rawQuery, "d")
        val token = fragmentToken ?: queryToken ?: return null
        decodeToken(token)
    }.getOrNull()

    fun validatePayload(payload: DeepLinkPayload): DeepLinkPayload? {
        return when (payload) {
        is DeepLinkPayload.MissionOffer -> {
            val cleanId = payload.id.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            val cleanTitle = payload.title.trim().takeIf { it.isNotEmpty() && it.length <= MAX_TITLE_LEN } ?: return null
            val lat = payload.lat
            val lng = payload.lng
            if ((lat == null) != (lng == null)) return null
            if (lat != null && (!lat.isFinite() || lat !in -90.0..90.0)) return null
            if (lng != null && (!lng.isFinite() || lng !in -180.0..180.0)) return null
            val safeRadius = payload.rad.coerceIn(GameRules.MIN_GPS_RADIUS_METERS, 5_000)
            payload.copy(
                id = cleanId,
                from = cleanFrom,
                title = cleanTitle,
                desc = payload.desc.trim().take(MAX_BODY_LEN),
                loc = payload.loc?.trim()?.take(MAX_TITLE_LEN)?.takeIf { it.isNotEmpty() },
                rad = safeRadius,
                relId = payload.relId?.trim()?.take(MAX_ID_LEN)?.takeIf { it.isNotEmpty() }
            )
        }
        is DeepLinkPayload.MissionAck -> {
            val cleanId = payload.missionId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanTitle = payload.title.trim().takeIf { it.isNotEmpty() && it.length <= MAX_TITLE_LEN } ?: return null
            val cleanBy = payload.by.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            payload.copy(
                missionId = cleanId,
                title = cleanTitle,
                by = cleanBy,
                relId = payload.relId?.trim()?.take(MAX_ID_LEN)?.takeIf { it.isNotEmpty() }
            )
        }
        is DeepLinkPayload.FlowerRequest -> {
            val cleanId = payload.id.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            if (payload.qty !in 1..GameRules.MAX_FLOWER_QUANTITY_PER_ORDER) return null
            val safeKind = if (payload.kind == "pint") "pint" else "flower"
            payload.copy(
                id = cleanId,
                from = cleanFrom,
                kind = safeKind,
                note = payload.note.trim().take(MAX_BODY_LEN),
                relId = payload.relId?.trim()?.take(MAX_ID_LEN)?.takeIf { it.isNotEmpty() }
            )
        }
        is DeepLinkPayload.FlowerGift -> {
            val cleanOrder = payload.orderId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            if (payload.qty !in 1..GameRules.MAX_FLOWER_QUANTITY_PER_ORDER) return null
            val safeKind = if (payload.kind == "pint") "pint" else "flower"
            payload.copy(
                orderId = cleanOrder,
                from = cleanFrom,
                kind = safeKind,
                note = payload.note.trim().take(MAX_BODY_LEN),
                relId = payload.relId?.trim()?.take(MAX_ID_LEN)?.takeIf { it.isNotEmpty() }
            )
        }
        is DeepLinkPayload.PairInvite -> {
            val cleanRel = payload.relId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            payload.copy(relId = cleanRel, from = cleanFrom)
        }
        is DeepLinkPayload.PairAccept -> {
            val cleanRel = payload.relId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            payload.copy(relId = cleanRel, from = cleanFrom)
        }
        is DeepLinkPayload.JewelryGift -> {
            val cleanOrder = payload.orderId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            runCatching { JewelryTier.valueOf(payload.tier) }.getOrNull() ?: return null
            payload.copy(
                orderId = cleanOrder,
                from = cleanFrom,
                note = payload.note.trim().take(MAX_BODY_LEN),
                relId = payload.relId?.trim()?.take(MAX_ID_LEN)?.takeIf { it.isNotEmpty() }
            )
        }
        is DeepLinkPayload.EndRelationshipRequest -> {
            val cleanRel = payload.relId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            payload.copy(relId = cleanRel, from = cleanFrom)
        }
        is DeepLinkPayload.EndRelationshipConfirm -> {
            val cleanRel = payload.relId.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID_LEN } ?: return null
            val cleanFrom = payload.from.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME_LEN } ?: return null
            payload.copy(relId = cleanRel, from = cleanFrom)
        }
        }
    }

    private fun extractParam(rawPart: String?, key: String): String? {
        if (rawPart.isNullOrBlank()) return null
        return rawPart.split("&")
            .firstOrNull { it.startsWith("$key=") }
            ?.substringAfter("$key=")
            ?.takeIf { it.isNotBlank() }
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buffer = ByteArray(256)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            if (count == 0) break
            out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflate(input: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input)
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(256)
        var total = 0
        val maxOutputBytes = 16 * 1024
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            } else {
                total += count
                require(total <= maxOutputBytes) { "Payload exceeds maximum size" }
                out.write(buffer, 0, count)
            }
        }
        inflater.end()
        return out.toByteArray()
    }
}
