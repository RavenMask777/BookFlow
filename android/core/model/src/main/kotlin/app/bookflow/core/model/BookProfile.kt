package app.bookflow.core.model

/**
 * Per-book typography, theme, and layout profile keyed by the EPUB's SHA-256 digest.
 * Any `null` property inherits the user's global reader preferences.
 */
data class BookProfile(
    val fileSha256: String,
    val displayName: String = "",
    val fontFamilyId: String? = null,
    val fontSizePx: Int? = null,
    val fontWeight: Int? = null,
    val lineHeight: Float? = null,
    val paragraphSpacingEm: Float? = null,
    val letterSpacingEm: Float? = null,
    val wordSpacingEm: Float? = null,
    val marginHorizontalPx: Int? = null,
    val marginVerticalPx: Int? = null,
    val condensePercent: Int? = null,
    val panelScalePercent: Int? = null,
    val dropCapMode: String? = null,
    val hangingPunctuation: Boolean? = null,
    val fontLigatures: Boolean? = null,
    val themeMode: String? = null,
    val bgHex: String? = null,
    val textHex: String? = null,
    val paginationMode: String? = null,
    val updatedAtMs: Long = 0L
) {
    fun hasAnyOverride(): Boolean =
        fontFamilyId != null ||
            fontSizePx != null ||
            fontWeight != null ||
            lineHeight != null ||
            paragraphSpacingEm != null ||
            letterSpacingEm != null ||
            wordSpacingEm != null ||
            marginHorizontalPx != null ||
            marginVerticalPx != null ||
            condensePercent != null ||
            panelScalePercent != null ||
            dropCapMode != null ||
            hangingPunctuation != null ||
            fontLigatures != null ||
            themeMode != null ||
            bgHex != null ||
            textHex != null ||
            paginationMode != null

    fun resolveFontSizePx(globalDefault: Int): Int =
        (fontSizePx ?: globalDefault).coerceIn(10, 36)

    fun resolveCondensePercent(globalDefault: Int): Int =
        (condensePercent ?: globalDefault).coerceIn(75, 125)

    fun resolvePanelScalePercent(globalDefault: Int): Int =
        normalizePanelScalePercent(panelScalePercent ?: globalDefault)

    fun resolveLineHeight(globalDefault: Float): Float =
        (lineHeight ?: globalDefault).coerceIn(1.0f, 3.0f)

    fun resolveThemeMode(globalDefault: String): String =
        themeMode?.takeIf { it.isNotBlank() } ?: globalDefault

    companion object {
        fun normalizeKey(rawSha256: String): String =
            rawSha256.trim().lowercase()
    }
}
