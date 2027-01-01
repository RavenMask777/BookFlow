package app.bookflow.reader.data

import app.bookflow.core.model.BookProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Atomic, backup-protected store for per-book [BookProfile] records keyed by `fileSha256`.
 * Zero network usage; stored locally inside the app's private files directory.
 */
class BookProfileStore(private val baseDir: File) {
    private val primaryFile = File(baseDir, "book_profiles_v1.json")
    private val backupFile = File(baseDir, "book_profiles_v1.json.bak")

    fun loadAll(): Map<String, BookProfile> {
        val loaded = readProfilesFile(primaryFile)
        if (loaded != null) return loaded
        if (primaryFile.isFile) {
            runCatching {
                val quarantine = File(baseDir, "${primaryFile.name}.corrupt-${System.currentTimeMillis()}")
                primaryFile.renameTo(quarantine)
            }
        }
        return readProfilesFile(backupFile).orEmpty()
    }

    fun get(fileSha256: String): BookProfile? {
        val key = BookProfile.normalizeKey(fileSha256)
        if (key.isEmpty()) return null
        return loadAll()[key]
    }

    fun upsert(profile: BookProfile): Map<String, BookProfile> {
        val key = BookProfile.normalizeKey(profile.fileSha256)
        if (key.isEmpty()) return loadAll()
        val current = loadAll().toMutableMap()
        if (!profile.hasAnyOverride()) {
            current.remove(key)
        } else {
            current[key] = profile.copy(fileSha256 = key)
        }
        saveAll(current)
        return current
    }

    fun remove(fileSha256: String): Map<String, BookProfile> {
        val key = BookProfile.normalizeKey(fileSha256)
        val current = loadAll().toMutableMap()
        if (current.remove(key) != null) {
            saveAll(current)
        }
        return current
    }

    fun exportJsonArray(): JSONArray {
        val arr = JSONArray()
        loadAll().entries
            .sortedBy { it.key }
            .forEach { (_, p) -> arr.put(p.toJson()) }
        return arr
    }

    fun mergeFromJsonArray(arr: JSONArray?): Int {
        if (arr == null || arr.length() == 0) return 0
        val current = loadAll().toMutableMap()
        var mergedCount = 0
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val incoming = obj.toBookProfile() ?: continue
            if (!incoming.hasAnyOverride()) continue
            val existing = current[incoming.fileSha256]
            if (existing == null || incoming.updatedAtMs >= existing.updatedAtMs) {
                current[incoming.fileSha256] = incoming
                mergedCount++
            }
        }
        if (mergedCount > 0) {
            saveAll(current)
        }
        return mergedCount
    }

    fun saveAll(profiles: Map<String, BookProfile>) {
        baseDir.mkdirs()
        val arr = JSONArray()
        profiles.entries
            .sortedBy { it.key }
            .forEach { (_, p) -> arr.put(p.toJson()) }
        val payload = arr.toString(2).toByteArray(Charsets.UTF_8)
        val tmp = File(baseDir, "${primaryFile.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(payload)
            out.flush()
            runCatching { out.fd.sync() }
        }
        if (primaryFile.isFile && primaryFile.length() > 0L) {
            runCatching {
                primaryFile.copyTo(backupFile, overwrite = true)
            }
        }
        try {
            Files.move(
                tmp.toPath(),
                primaryFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                tmp.toPath(),
                primaryFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }

    private fun readProfilesFile(file: File): Map<String, BookProfile>? {
        if (!file.isFile) return null
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = LinkedHashMap<String, BookProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val p = obj.toBookProfile() ?: continue
                out[p.fileSha256] = p
            }
            out
        }.getOrNull()
    }
}

private fun BookProfile.toJson(): JSONObject = JSONObject().apply {
    put("fileSha256", fileSha256)
    put("displayName", displayName)
    fontFamilyId?.let { put("fontFamilyId", it) }
    fontSizePx?.let { put("fontSizePx", it) }
    fontWeight?.let { put("fontWeight", it) }
    lineHeight?.let { put("lineHeight", it.toDouble()) }
    paragraphSpacingEm?.let { put("paragraphSpacingEm", it.toDouble()) }
    letterSpacingEm?.let { put("letterSpacingEm", it.toDouble()) }
    wordSpacingEm?.let { put("wordSpacingEm", it.toDouble()) }
    marginHorizontalPx?.let { put("marginHorizontalPx", it) }
    marginVerticalPx?.let { put("marginVerticalPx", it) }
    condensePercent?.let { put("condensePercent", it) }
    panelScalePercent?.let { put("panelScalePercent", it) }
    dropCapMode?.let { put("dropCapMode", it) }
    hangingPunctuation?.let { put("hangingPunctuation", it) }
    fontLigatures?.let { put("fontLigatures", it) }
    themeMode?.let { put("themeMode", it) }
    bgHex?.let { put("bgHex", it) }
    textHex?.let { put("textHex", it) }
    paginationMode?.let { put("paginationMode", it) }
    put("updatedAtMs", updatedAtMs)
}

private fun JSONObject.toBookProfile(): BookProfile? {
    val rawKey = optString("fileSha256", "")
    val key = BookProfile.normalizeKey(rawKey)
    if (key.isEmpty()) return null
    fun optStr(name: String): String? = if (has(name) && !isNull(name)) optString(name) else null
    fun optIntOrNull(name: String): Int? = if (has(name) && !isNull(name)) optInt(name) else null
    fun optFloatOrNull(name: String): Float? = if (has(name) && !isNull(name)) optDouble(name).takeIf { it.isFinite() }?.toFloat() else null
    fun optBoolOrNull(name: String): Boolean? = if (has(name) && !isNull(name)) optBoolean(name) else null
    return BookProfile(
        fileSha256 = key,
        displayName = optString("displayName", ""),
        fontFamilyId = optStr("fontFamilyId"),
        fontSizePx = optIntOrNull("fontSizePx"),
        fontWeight = optIntOrNull("fontWeight"),
        lineHeight = optFloatOrNull("lineHeight"),
        paragraphSpacingEm = optFloatOrNull("paragraphSpacingEm"),
        letterSpacingEm = optFloatOrNull("letterSpacingEm"),
        wordSpacingEm = optFloatOrNull("wordSpacingEm"),
        marginHorizontalPx = optIntOrNull("marginHorizontalPx"),
        marginVerticalPx = optIntOrNull("marginVerticalPx"),
        condensePercent = optIntOrNull("condensePercent"),
        panelScalePercent = optIntOrNull("panelScalePercent"),
        dropCapMode = optStr("dropCapMode"),
        hangingPunctuation = optBoolOrNull("hangingPunctuation"),
        fontLigatures = optBoolOrNull("fontLigatures"),
        themeMode = optStr("themeMode"),
        bgHex = optStr("bgHex"),
        textHex = optStr("textHex"),
        paginationMode = optStr("paginationMode"),
        updatedAtMs = optLong("updatedAtMs", 0L)
    )
}
