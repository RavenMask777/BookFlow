package app.bookflow.core.epub

import app.bookflow.core.model.FontObfuscationAlgorithm
import java.security.MessageDigest

object FontDeobfuscator {
    private const val IDPF_PREFIX_BYTES = 1040
    private const val ADOBE_PREFIX_BYTES = 1024

    fun deobfuscate(
        bytes: ByteArray,
        algorithm: FontObfuscationAlgorithm?,
        uniqueIdentifier: String?
    ): ByteArray {
        if (algorithm == null || uniqueIdentifier.isNullOrBlank()) return bytes
        return deobfuscateInPlace(bytes.copyOf(), algorithm, uniqueIdentifier)
    }

    fun deobfuscateInPlace(
        bytes: ByteArray,
        algorithm: FontObfuscationAlgorithm?,
        uniqueIdentifier: String?
    ): ByteArray {
        if (algorithm == null || uniqueIdentifier.isNullOrBlank()) return bytes
        val key = when (algorithm) {
            FontObfuscationAlgorithm.IDPF -> deriveIdpfKey(uniqueIdentifier)
            FontObfuscationAlgorithm.ADOBE -> deriveAdobeKey(uniqueIdentifier)
        } ?: return bytes

        val limit = when (algorithm) {
            FontObfuscationAlgorithm.IDPF -> minOf(bytes.size, IDPF_PREFIX_BYTES)
            FontObfuscationAlgorithm.ADOBE -> minOf(bytes.size, ADOBE_PREFIX_BYTES)
        }
        for (i in 0 until limit) {
            bytes[i] = (bytes[i].toInt() xor key[i % key.size].toInt()).toByte()
        }
        return bytes
    }

    fun deriveIdpfKey(uniqueIdentifier: String): ByteArray? {
        val stripped = uniqueIdentifier.filterNot { it.isWhitespace() }
        if (stripped.isEmpty()) return null
        return MessageDigest.getInstance("SHA-1").digest(stripped.toByteArray(Charsets.UTF_8))
    }

    fun deriveAdobeKey(uniqueIdentifier: String): ByteArray? {
        val hex = uniqueIdentifier
            .removePrefix("urn:uuid:")
            .filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (hex.length < 32) return null
        val key = ByteArray(16)
        for (i in 0 until 16) {
            key[i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return key
    }
}
