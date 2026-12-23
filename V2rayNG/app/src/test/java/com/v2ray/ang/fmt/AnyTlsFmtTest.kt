package com.v2ray.ang.fmt

import com.google.gson.Gson
import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.anyTlsOutbound
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AnyTlsFmtTest {
    @Test
    fun subscriptionLink() {
        val node = checkNotNull(AnyTlsFmt.parse("anytls://x+y%40a%3Ab%252F@example.org:9443/?sni=test.invalid&insecure=1#%E6%B5%8B%E8%AF%95"))
        assertEquals(EConfigType.ANYTLS, node.configType)
        assertEquals("x+y@a:b%2F", node.password)
        assertEquals("测试", node.remarks)
        assertEquals("9443", node.serverPort)
        assertEquals("test.invalid", node.sni)
        assertEquals(true, node.insecure)
        val back = checkNotNull(AnyTlsFmt.parse(AppConfig.ANYTLS + AnyTlsFmt.toUri(node)))
        assertEquals(node.copy(addedTime = 0), back.copy(addedTime = 0))
    }

    @Test
    fun ipv6AndPin() {
        val pin = "af".repeat(32)
        val node = checkNotNull(AnyTlsFmt.parse("anytls://test@[2001:db8::1]?alpn=h2%2Chttp%2F1.1&pinSHA256=" + pin))
        assertEquals("2001:db8::1", node.server)
        assertEquals("443", node.serverPort)
        assertEquals(false, node.insecure)
        assertEquals("h2,http/1.1", node.alpn)
        assertEquals(pin, node.pinnedCA256)
        assertEquals(node.duplicateIdentity(), AnyTlsFmt.parse(AppConfig.ANYTLS + AnyTlsFmt.toUri(node))?.duplicateIdentity())
    }

    @Test
    fun rejectInvalid() {
        listOf("trojan://test@host", "anytls://host", "anytls://a@host:0", "anytls://a@host:65536",
            "anytls://%GG@host", "anytls://x@host?insecure=true&allowInsecure=0",
            "anytls://x@host?pinSHA256=abc", "anytls://x@host?security=none").forEach {
            assertNull(AnyTlsFmt.parse(it))
        }
    }

    @Test
    fun buildNativeOutbound() {
        val profile = checkNotNull(AnyTlsFmt.parse("anytls://test-only@test.invalid:1234?insecure=1"))
        assertNull(anyTlsOutbound(profile.copy(serverPort = "65536"), "127.0.0.1"))
        assertNull(anyTlsOutbound(profile.copy(password = ""), "127.0.0.1"))
        assertNull(anyTlsOutbound(profile, ""))
        val out = checkNotNull(anyTlsOutbound(profile, "127.0.0.1"))
        assertEquals("anytls", out.protocol)
        assertEquals("127.0.0.1", out.settings?.address)
        assertEquals("test.invalid", out.settings?.sni)
        assertEquals(true, out.settings?.insecure)
        assertEquals(false, out.mux?.enabled)
        assertNull(out.streamSettings?.security)
        val settings = Gson().toJsonTree(out.settings).asJsonObject
        assertEquals(setOf("address", "port", "password", "insecure", "sni"), settings.keySet())
    }
}
