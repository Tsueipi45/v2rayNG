package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

object AnyTlsFmt {
    private fun decode(value: String) = URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    // URI syntax exceptions can contain the complete share link. Never log them.
    fun parse(text: String): ProfileItem? = try {
        val uri = URI(text.trim().replace(" ", "%20"))
        require(uri.scheme.equals("anytls", true))
        require(uri.rawPath.isNullOrEmpty() || uri.rawPath == "/")
        val host = requireNotNull(uri.host).removeSurrounding("[", "]")
        val secret = decode(requireNotNull(uri.rawUserInfo))
        require(secret.isNotBlank() && secret.none { it.isISOControl() })
        val port = if (uri.port == -1) 443 else uri.port
        require(port in 1..65535 && !uri.rawAuthority.endsWith(":"))
        val params = mutableMapOf<String, String>()
        uri.rawQuery.orEmpty().split('&').filter { it.isNotBlank() }.forEach { pair ->
            val key = decode(pair.substringBefore('=')).lowercase()
            val value = decode(pair.substringAfter('=', ""))
            require(value.none { it.isISOControl() } && params.put(key, value) == null)
        }
        require(params["security"].orEmpty().lowercase() in setOf("", "tls"))
        require(params["type"].orEmpty().lowercase() in setOf("", "tcp", "raw"))
        val insecure = listOfNotNull(params["insecure"], params["allowinsecure"]).map {
            when (it.lowercase()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> error("Invalid TLS flag")
            }
        }.distinct()
        require(insecure.size <= 1)
        val pin = listOfNotNull(params["pinnedpeercertsha256"], params["pinsha256"], params["pin"])
            .map { it.replace(":", "").lowercase() }.distinct()
        require(pin.size <= 1 && pin.all { it.matches(Regex("[0-9a-f]{64}")) })
        ProfileItem(
            configType = EConfigType.ANYTLS,
            remarks = decode(uri.rawFragment.orEmpty()).ifBlank { "AnyTLS" },
            server = host,
            serverPort = port.toString(),
            password = secret,
            network = "tcp",
            security = AppConfig.TLS,
            sni = params["sni"] ?: params["peer"],
            alpn = params["alpn"],
            insecure = insecure.firstOrNull() ?: false,
            pinnedCA256 = pin.firstOrNull()
        )
    } catch (_: Exception) {
        null
    }

    // AngConfigManager prepends the scheme for all formatters.
    fun toUri(config: ProfileItem): String = buildString {
        val host = requireNotNull(config.server).removeSurrounding("[", "]")
        append(encode(requireNotNull(config.password))).append('@')
        append(if (':' in host) "[$host]" else host)
        append(':').append(config.serverPort ?: "443")
        append("?insecure=").append(if (config.insecure == true) "1" else "0")
        config.sni?.takeIf { it.isNotBlank() }?.let { append("&sni=").append(encode(it)) }
        config.alpn?.takeIf { it.isNotBlank() }?.let { append("&alpn=").append(encode(it)) }
        config.pinnedCA256?.takeIf { it.isNotBlank() }?.let { append("&pinSHA256=").append(encode(it)) }
        append('#').append(encode(config.remarks))
    }
}
