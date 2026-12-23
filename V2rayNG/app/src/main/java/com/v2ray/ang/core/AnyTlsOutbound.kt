package com.v2ray.ang.core

import com.v2ray.ang.dto.V2rayConfig.OutboundBean
import com.v2ray.ang.dto.entities.ProfileItem

// TLS is negotiated by AndroidLibXrayLite's native handler, not twice by Xray.
internal fun anyTlsOutbound(profile: ProfileItem, address: String): OutboundBean? {
    val port = profile.serverPort?.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
    if (address.isBlank() || profile.password.isNullOrBlank()) return null
    return OutboundBean(
        protocol = "anytls",
        settings = OutboundBean.OutSettingsBean(
            address = address,
            port = port,
            password = profile.password,
            sni = profile.sni?.takeIf { it.isNotBlank() } ?: profile.server,
            insecure = profile.insecure == true,
            alpn = profile.alpn,
            pin = profile.pinnedCA256
        ),
        streamSettings = OutboundBean.StreamSettingsBean()
    )
}
