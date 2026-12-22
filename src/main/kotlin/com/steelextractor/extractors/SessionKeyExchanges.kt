package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.steelextractor.SteelExtractor
import net.minecraft.SharedConstants
import net.minecraft.server.MinecraftServer
import net.minecraft.util.crypto.PublicPeerInfo
import net.minecraft.util.crypto.SessionCommonInfo
import net.minecraft.util.crypto.SessionKeyExchange
import net.minecraft.util.crypto.StreamCryptoUtils
import java.security.Key
import java.security.KeyPair
import java.security.SecureRandom
import java.security.interfaces.XECPrivateKey
import java.util.HexFormat
import javax.crypto.spec.IvParameterSpec

/** Known-answer vectors for the login key exchange, seen from the server. */
class SessionKeyExchanges : SteelExtractor.Extractor {
    override fun fileName(): String = "steel-crypto/test_assets/session_key_exchanges.json"

    override fun extract(server: MinecraftServer): JsonObject = JsonObject().apply {
        addProperty("minecraft_version", SharedConstants.getCurrentVersion().id())
        add("exchanges", JsonArray().apply {
            add(exchange(1, 0x0123456789ABCDEFL, "Steve", true))
            add(exchange(2, -1L, "Alex", false))
        })
    }

    private fun exchange(seed: Int, salt: Long, clientName: String, authenticate: Boolean): JsonObject {
        val serverName = "server"
        val serverKeys = fixedKeyPair(seed)
        val clientKeys = fixedKeyPair(seed + CLIENT_SEED_OFFSET)
        val protocolVersion = SharedConstants.getCurrentVersion().protocolVersion()

        val sessionKeys = SessionKeyExchange(
            SessionCommonInfo(protocolVersion, salt, authenticate),
            SessionKeyExchange.DEFAULT_SERVER_SIDE,
            serverName,
            serverKeys,
        ).createSessionKeys(PublicPeerInfo(clientKeys.public, clientName))
        val integrityDigest = sessionKeys.computeIntegrityDigest()
        val ivs = StreamCryptoUtils.IVGenerator(integrityDigest).generatePair()

        return JsonObject().apply {
            addProperty("protocol_version", protocolVersion)
            addProperty("salt", salt)
            addProperty("authenticate", authenticate)
            addProperty("server_name", serverName)
            addProperty("client_name", clientName)
            addProperty("server_private_key", hex((serverKeys.private as XECPrivateKey).scalar.orElseThrow()))
            addProperty("server_public_key", hex(serverKeys.public.encoded))
            addProperty("client_public_key", hex(clientKeys.public.encoded))
            addProperty("integrity_digest", hex(integrityDigest))
            addProperty("authentication_digest", sessionKeys.computeKeysAuthenticationDigest())
            add("inbound", stream(sessionKeys.inboundStreamKey(SessionKeyExchange.DEFAULT_SERVER_SIDE), ivs.clientToServer()))
            add("outbound", stream(sessionKeys.outboundStreamKey(SessionKeyExchange.DEFAULT_SERVER_SIDE), ivs.serverToClient()))
        }
    }

    private fun stream(key: Key, iv: IvParameterSpec) = JsonObject().apply {
        addProperty("key", hex(key.encoded))
        addProperty("iv", hex(iv.iv))
    }

    private fun fixedKeyPair(seed: Int): KeyPair = SessionKeyExchange.createKeyPair(object : SecureRandom() {
        override fun nextBytes(bytes: ByteArray) {
            for (index in bytes.indices) bytes[index] = (seed + index).toByte()
        }
    })

    private fun hex(bytes: ByteArray): String = HexFormat.of().formatHex(bytes)

    private companion object {
        const val CLIENT_SEED_OFFSET = 100
    }
}
