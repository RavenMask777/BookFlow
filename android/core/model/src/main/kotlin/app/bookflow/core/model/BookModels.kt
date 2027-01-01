package app.bookflow.core.model

import kotlin.math.roundToInt

enum class PaginationMode(val wireName: String, val label: String) {
    PROTO_A_NATIVE_SCROLL("PROTO_A_NATIVE_SCROLL", "Proto A · Native Scroll"),
    PROTO_A_JS_SCROLL("PROTO_A_JS_SCROLL", "Proto A · JS Scroll"),
    VERTICAL_SCROLL("VERTICAL_SCROLL", "Vertical Scroll");

    companion object {
        /** Maps retired PROTO_B_CONTROLLED_LAYOUT silently to PROTO_A_NATIVE_SCROLL. */
        fun fromWireName(value: String?): PaginationMode = when (value) {
            "PROTO_B_CONTROLLED_LAYOUT" -> PROTO_A_NATIVE_SCROLL
            else -> entries.firstOrNull { it.wireName == value } ?: VERTICAL_SCROLL
        }
    }
}

enum class PageTransitionMode(val label: String, val wireId: String) {
    CURL("Curl", "curl"),
    SLIDE("Slide", "slide"),
    COVER("Cover", "cover"),
    SHIFT("Shift", "shift"),
    FADE("Fade", "fade"),
    INSTANT("Instant", "none");

    companion object {
        fun fromRaw(value: String?): PageTransitionMode {
            if (value.isNullOrBlank()) return CURL
            val normalized = value.trim()
            return entries.firstOrNull {
                it.name.equals(normalized, ignoreCase = true) ||
                    it.wireId.equals(normalized, ignoreCase = true)
            } ?: when (normalized.lowercase()) {
                "none", "instant" -> INSTANT
                else -> CURL
            }
        }
    }
}

enum class ReaderThemeMode(
    val label: String,
    val backgroundHex: String,
    val textHex: String,
    val linkHex: String
) {
    LIGHT("Light", "#FAFAFA", "#18181B", "#2563EB"),
    SEPIA("Sepia", "#F3EAD7", "#2F251B", "#B45309"),
    DARK("Dark", "#161922", "#E6EAF2", "#60A5FA"),
    AMOLED("AMOLED", "#000000", "#D6DCE6", "#38BDF8")
}

enum class NineZoneAction {
    PREV_PAGE,
    NEXT_PAGE,
    TOGGLE_MENU,
    BOOKMARK,
    NONE,
    NEXT_CHAPTER,
    PREV_CHAPTER,
    TOC,
    OPTIONS
}

data class SpineItem(
    val index: Int,
    val id: String,
    val href: String,
    val title: String,
    val mediaType: String = "application/xhtml+xml",
    val linear: Boolean = true
)

data class TocEntry(
    val title: String,
    val href: String,
    val level: Int = 0
)

data class PageListEntry(
    val label: String,
    val href: String
)

data class BookManifest(
    val bookId: String,
    val title: String,
    val author: String,
    val sourceUri: String?,
    val fileSha256: String,
    val opfDir: String,
    val spine: List<SpineItem>,
    val toc: List<TocEntry>,
    val obfuscatedFonts: Map<String, FontObfuscationAlgorithm> = emptyMap(),
    val uniqueIdentifier: String? = null,
    val coverHref: String? = null,
    val description: String = "",
    val language: String = "en",
    val pageProgressionDirection: String = "ltr",
    val pageList: List<PageListEntry> = emptyList()
)

enum class FontObfuscationAlgorithm {
    IDPF,
    ADOBE
}

data class DurableAnchor(
    val elementPath: String,
    val elementId: String? = null,
    val textOffset: Int = 0,
    val quotePrefix: String = "",
    val quoteExact: String = "",
    val quoteSuffix: String = "",
    val chapterProgress: Double = 0.0
)

data class PageHint(
    val index: Int,
    val pageCount: Int,
    val layoutVersion: Int,
    val viewportWidth: Int,
    val viewportHeight: Int
)

data class ReadingLocation(
    val bookId: String,
    val spineIndex: Int,
    val itemId: String,
    val anchor: DurableAnchor,
    val bookProgress: Double,
    val pageHint: PageHint? = null
)

data class ReaderSettings(
    val paginationMode: PaginationMode = PaginationMode.VERTICAL_SCROLL,
    val transitionMode: PageTransitionMode = PageTransitionMode.CURL,
    val animationSpeedMs: Int = 320,
    val themeMode: ReaderThemeMode = ReaderThemeMode.SEPIA,
    val fontId: String = "epub-default",
    val fontSizePx: Int = 18,
    val fontWeight: Int = 400,
    val lineHeight: Float = 1.7f,
    val paragraphSpacingEm: Float = 1.15f,
    val marginHorizontalPx: Int = 24,
    val marginVerticalPx: Int = 24,
    val textAlign: String = "epub-default",
    val overridePublisherColors: Boolean = true,
    val hyphenation: Boolean = false,
    val brightnessFraction: Float = -1f, // -1f uses system brightness
    val fontScale: Float = 1.0f,
    val scaleMarginsWithFont: Boolean = true,
    val fontItalic: Boolean = false,
    val fontUnderline: Boolean = false,
    val textShadow: Boolean = false,
    val fontSmoothing: Boolean = true,
    val fontLigatures: Boolean = true,
    val letterSpacingEm: Float = 0f,
    val wordSpacingEm: Float = 0f,
    val condensePercent: Int = 100,
    val panelScalePercent: Int = 100,
    val hangingPunctuation: Boolean = false,
    val dropCapMode: String = "original",
    val indentFirstLineEm: Float = 0f,
    val trimBlankLines: Boolean = false,
    val twoColumnOnWide: Boolean = false,
    val usePublisherStyles: Boolean = true,
    val preservePublisherTypography: Boolean = false,
    val systemFontScale: Float = 1.0f,
    val marginLeftPx: Int? = null,
    val marginRightPx: Int? = null,
    val marginTopPx: Int? = null,
    val marginBottomPx: Int? = null,
    val customBgHex: String? = null,
    val customTextHex: String? = null,
    val customLinkHex: String? = null,
    val isDarkTheme: Boolean = false,
    val bionicReading: Boolean = false,
    val highlightFirstWord: Boolean = false,
    val invertImageInDarkMode: Boolean = false,
    val transparentImageBackground: Boolean = false,
    val imageRenderMode: ImageRenderMode = ImageRenderMode.ORIGINAL,
    val imageWhiteDimPercent: Int = 35,
    val hasBackgroundTexture: Boolean = false,
    val customFontsCss: String = "",
    val customFontFamilyCss: String? = null,
    val fontRoleOverridesJson: String = "[]",
    val annotationsJson: String = "[]",
    val glossaryJson: String = "[]",
    val paragraphEditsJson: String = "[]"
)

enum class ImageRenderMode(val wireId: String, val label: String) {
    ORIGINAL("original", "Original"),
    DIM_WHITE("dim_white", "Dim White"),
    KNOCKOUT_EDGES("knockout_edges", "Knockout"),
    MONO_INK("mono_ink", "Mono Ink");

    companion object {
        fun fromWire(value: String?): ImageRenderMode {
            if (value.isNullOrBlank()) return ORIGINAL
            val normalized = value.trim().lowercase()
            return entries.firstOrNull {
                it.wireId == normalized || it.name.equals(normalized, ignoreCase = true)
            } ?: ORIGINAL
        }

        fun fromLegacy(transparentBg: Boolean, invertInDark: Boolean): ImageRenderMode = when {
            transparentBg -> KNOCKOUT_EDGES
            invertInDark -> MONO_INK
            else -> ORIGINAL
        }
    }
}

/**
 * Computes a 256-entry highlight-only exposure LUT (0..255) matching JS computeWhiteDimCurve().
 * Shadows and midtones stay 1:1 while bright whites lower smoothly by dimPercent (0..60%).
 */
fun computeWhiteDimCurveLut(dimPercent: Int): IntArray {
    val dim = dimPercent.coerceIn(0, 60) / 100.0
    val ceiling = 1.0 - dim * 0.6
    val knee = kotlin.math.min(0.78, ceiling - 0.08)
    return IntArray(256) { i ->
        if (dim <= 0.0) {
            i
        } else {
            val x = i / 255.0
            val y = if (x <= knee) x else knee + ((x - knee) / (1.0 - knee)) * (ceiling - knee)
            (y * 255.0).roundToInt().coerceIn(0, 255)
        }
    }
}

/**
 * Computes the effective CSS margin (px) after optional proportional scaling with fontScale.
 * Shared by both preference diffing and WebView style payload construction.
 */
fun scaleMarginPx(rawPx: Int, fontScale: Float, scaleMarginsWithFont: Boolean): Int {
    val marginScale = if (scaleMarginsWithFont) fontScale.coerceIn(0.7f, 2.0f) else 1.0f
    return if (marginScale == 1.0f) rawPx else (rawPx * marginScale).roundToInt().coerceIn(0, 120)
}

/** Clamps horizontal glyph-width scale (G-6 Condense) to 75..125 in 5% steps (default 100). */
fun normalizeCondensePercent(value: Int): Int {
    val clamped = value.coerceIn(75, 125)
    return ((clamped + 2) / 5) * 5
}

/** Clamps independent system-panel & box zoom scale to 60..140 in 5% steps (default 100). */
fun normalizePanelScalePercent(value: Int): Int {
    val clamped = value.coerceIn(60, 140)
    return ((clamped + 2) / 5) * 5
}

/** Normalizes drop-cap rendering mode to "original" | "clamp" | "off". */
fun normalizeDropCapMode(raw: String?): String =
    when (raw?.trim()?.lowercase()) {
        "clamp" -> "clamp"
        "off" -> "off"
        else -> "original"
    }

data class BundledFontFamily(
    val id: String,
    val familyName: String,
    val category: String, // "serif" | "sans" | "rounded" | "mono" | "dyslexia"
    val cssStack: String,
    val licenseId: String,
    val licenseAssetPath: String,
    val sourcePackage: String,
    val woff2Files: List<BundledFontFaceFile>
)

data class BundledFontFaceFile(
    val fileName: String,
    val subset: String,
    val weight: Int,
    val style: String,
    val bytes: Int,
    val sha256: String
)

data class TapZoneGrid(
    val zones: List<NineZoneAction> = defaultGrid()
) {
    init {
        require(zones.size == 9) { "TapZoneGrid requires exactly 9 actions" }
    }

    fun actionAt(col: Int, row: Int): NineZoneAction {
        val safeCol = col.coerceIn(0, 2)
        val safeRow = row.coerceIn(0, 2)
        return zones[safeRow * 3 + safeCol]
    }

    companion object {
        fun defaultGrid(): List<NineZoneAction> = listOf(
            NineZoneAction.PREV_PAGE, NineZoneAction.TOGGLE_MENU, NineZoneAction.NEXT_PAGE,
            NineZoneAction.PREV_PAGE, NineZoneAction.TOGGLE_MENU, NineZoneAction.NEXT_PAGE,
            NineZoneAction.PREV_PAGE, NineZoneAction.TOGGLE_MENU, NineZoneAction.NEXT_PAGE
        )
    }
}
