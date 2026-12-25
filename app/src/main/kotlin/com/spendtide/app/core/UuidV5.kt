package com.spendtide.app.core

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID

internal object UuidV5 {
    private const val HASH_LENGTH = 20
    private const val UUID_LENGTH = 16
    private const val VERSION_5 = 0x50
    private const val VERSION_MASK = 0x0f
    private const val VARIANT_RFC4122 = 0x80
    private const val VARIANT_MASK = 0x3f
    private const val VERSION_BYTE_INDEX = 6
    private const val VARIANT_BYTE_INDEX = 8
    private const val LONG_BYTES = 8

    fun generate(
        namespace: UUID,
        name: String,
    ): UUID {
        val namespaceBytes =
            ByteBuffer
                .allocate(UUID_LENGTH)
                .putLong(namespace.mostSignificantBits)
                .putLong(namespace.leastSignificantBits)
                .array()
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update(namespaceBytes)
        digest.update(name.toByteArray(Charsets.UTF_8))
        val hash = digest.digest()
        check(hash.size == HASH_LENGTH)

        val bytes = hash.copyOf(UUID_LENGTH)
        bytes[VERSION_BYTE_INDEX] =
            ((bytes[VERSION_BYTE_INDEX].toInt() and VERSION_MASK) or VERSION_5).toByte()
        bytes[VARIANT_BYTE_INDEX] =
            ((bytes[VARIANT_BYTE_INDEX].toInt() and VARIANT_MASK) or VARIANT_RFC4122).toByte()
        val mostSignificantBits = ByteBuffer.wrap(bytes, 0, LONG_BYTES).long
        val leastSignificantBits = ByteBuffer.wrap(bytes, LONG_BYTES, LONG_BYTES).long
        return UUID(mostSignificantBits, leastSignificantBits)
    }
}
