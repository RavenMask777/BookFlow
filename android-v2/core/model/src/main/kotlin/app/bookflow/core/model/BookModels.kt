package app.bookflow.core.model

enum class PaginationMode(val wireName: String, val label: String) {
    PROTO_A_NATIVE_SCROLL("PROTO_A_NATIVE_SCROLL", "Proto A · Native Scroll"),
    PROTO_A_JS_SCROLL("PROTO_A_JS_SCROLL", "Proto A · JS Scroll"),
    PROTO_B_CONTROLLED_LAYOUT("PROTO_B_CONTROLLED_LAYOUT", "Proto B · Controlled"),
    VERTICAL_SCROLL("VERTICAL_SCROLL", "Vertical Scroll")
}

enum class PageTransitionMode(val label: String) {
    INSTANT("Instant"),
    FADE("Fade"),
    SLIDE("Slide")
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
    NONE
}

data class SpineItem(
    val index: Int,
    val id: String,
    val href: String,
    val title: String,
    val mediaType: String = "application/xhtml+xml"
)

data class TocEntry(
    val title: String,
    val href: String,
    val level: Int = 0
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
    val uniqueIdentifier: String? = null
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
    val paginationMode: PaginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
    val transitionMode: PageTransitionMode = PageTransitionMode.SLIDE,
    val themeMode: ReaderThemeMode = ReaderThemeMode.SEPIA,
    val fontId: String = "literata",
    val fontSizePx: Int = 18,
    val fontWeight: Int = 400,
    val lineHeight: Float = 1.55f,
    val paragraphSpacingEm: Float = 0.65f,
    val marginHorizontalPx: Int = 22,
    val marginVerticalPx: Int = 20,
    val textAlign: String = "left",
    val overridePublisherColors: Boolean = true,
    val hyphenation: Boolean = true,
    val brightnessFraction: Float = -1f // -1f uses system brightness
)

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
