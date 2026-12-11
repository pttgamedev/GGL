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
        val rad: Int = GameRules.DEFAULT_GPS_RADIUS_METERS
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("ma")
    data class MissionAck(
        val missionId: String,
        val title: String,
        val by: String
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("fr")
    data class FlowerRequest(
        val id: String,
        val from: String,
        val qty: Int,
        val note: String = "",
        val kind: String = "flower"
    ) : DeepLinkPayload()

    @Serializable
    @SerialName("fg")
    data class FlowerGift(
        val orderId: String,
        val from: String,
        val qty: Int,
        val note: String = "",
        val kind: String = "flower"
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
        val compressed = Base64.getUrlDecoder().decode(token.trim())
        val rawBytes = inflate(compressed)
        json.decodeFromString<DeepLinkPayload>(String(rawBytes, Charsets.UTF_8))
    }.getOrNull()

    fun decodeFromUri(uriString: String): DeepLinkPayload? = runCatching {
        val uri = URI(uriString.trim())
        val fragmentToken = extractParam(uri.rawFragment, "d")
        val queryToken = extractParam(uri.rawQuery, "d")
        val token = fragmentToken ?: queryToken ?: return null
        decodeToken(token)
    }.getOrNull()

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
