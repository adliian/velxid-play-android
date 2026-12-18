package id.web.velxid.play.vnc

import java.net.URI

object EndpointNormalizer {

    fun normalize(rawInput: String): String {
        val trimmed = rawInput.trim()
        require(trimmed.isNotEmpty()) { "Alamat server tidak boleh kosong" }

        val withScheme = when {
            trimmed.startsWith("wss://", ignoreCase = true) -> trimmed
            trimmed.startsWith("ws://", ignoreCase = true) -> trimmed
            trimmed.startsWith("https://", ignoreCase = true) ->
                "wss://" + trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) ->
                "wss://" + trimmed.substring(7)
            trimmed.contains("://") ->
                throw IllegalArgumentException("Skema URL tidak didukung")
            else -> "wss://$trimmed"
        }

        val uri = try {
            URI(withScheme)
        } catch (e: Exception) {
            throw IllegalArgumentException("Format alamat server tidak valid", e)
        }

        val scheme = uri.scheme?.lowercase()
            ?: throw IllegalArgumentException("Format alamat server tidak valid")
        val host = uri.host?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Host server tidak ditemukan")
        val portPart = if (uri.port != -1) ":${uri.port}" else ""

        val rawPath = uri.rawPath.orEmpty().trimEnd('/')
        val path = if (rawPath.isEmpty()) "/websockify" else rawPath
        val query = uri.rawQuery?.takeIf { it.isNotEmpty() }?.let { "?$it" }.orEmpty()

        return "$scheme://$host$portPart$path$query"
    }

    fun extractHostLabel(rawInput: String): String {
        return runCatching {
            val uri = URI(normalize(rawInput))
            val host = uri.host ?: rawInput.trim()
            if (uri.port != -1) "$host:${uri.port}" else host
        }.getOrElse { rawInput.trim() }
    }
}
