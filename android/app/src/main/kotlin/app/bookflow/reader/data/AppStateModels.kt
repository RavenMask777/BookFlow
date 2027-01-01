package app.bookflow.reader.data

import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.epub.ParagraphReplacementSpec
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.ImageRenderMode
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.core.model.ReaderThemeMode
import app.bookflow.core.model.TapZoneGrid
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

enum class UiStyleMode(val wireId: String, val label: String, val description: String) {
    MATERIAL_YOU("material-you", "Material You", "Expressive rounded corners & soft elevation"),
    TONAL("tonal", "Tonal M3", "Balanced surfaces with gentle tonal depth"),
    CRISP("crisp", "Crisp Compact", "Sharp geometry & tight hairline dividers"),
    AMOLED_FLOAT("amoled-float", "AMOLED Float", "Pitch black ground & floating panels");

    companion object {
        fun fromWire(value: String?): UiStyleMode =
            entries.firstOrNull { it.wireId == value } ?: MATERIAL_YOU
    }
}

data class UiColors(
    val primary: String,
    val onPrimary: String,
    val background: String,
    val surface: String,
    val surfaceCard: String,
    val text: String,
    val textMuted: String,
    val border: String
) {
    fun toJson(): JSONObject = JSONObject()
        .put("primary", primary)
        .put("onPrimary", onPrimary)
        .put("background", background)
        .put("surface", surface)
        .put("surfaceCard", surfaceCard)
        .put("text", text)
        .put("textMuted", textMuted)
        .put("border", border)

    companion object {
        fun fromJson(obj: JSONObject?, fallback: UiColors): UiColors {
            if (obj == null) return fallback
            return UiColors(
                primary = normalizeHex(obj.optString("primary", ""), fallback.primary),
                onPrimary = normalizeHex(obj.optString("onPrimary", ""), fallback.onPrimary),
                background = normalizeHex(obj.optString("background", ""), fallback.background),
                surface = normalizeHex(obj.optString("surface", ""), fallback.surface),
                surfaceCard = normalizeHex(obj.optString("surfaceCard", ""), fallback.surfaceCard),
                text = normalizeHex(obj.optString("text", ""), fallback.text),
                textMuted = normalizeHex(obj.optString("textMuted", ""), fallback.textMuted),
                border = normalizeHex(obj.optString("border", ""), fallback.border)
            )
        }
    }
}

data class MaterialUiPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val isLight: Boolean,
    val colors: UiColors
)

val MATERIAL_UI_PRESETS: List<MaterialUiPreset> = listOf(
    MaterialUiPreset(
        id = "ink-amber-dark",
        name = "Ink & Amber",
        subtitle = "Charcoal & amber",
        isLight = false,
        colors = UiColors(
            primary = "#E3AA64",
            onPrimary = "#1C1306",
            background = "#0F0F0D",
            surface = "#181815",
            surfaceCard = "#262621",
            text = "#F2EEE7",
            textMuted = "#B8B1A6",
            border = "#3E3D35"
        )
    ),
    MaterialUiPreset(
        id = "warm-paper-light",
        name = "Warm Paper",
        subtitle = "Soft cream & sepia ink",
        isLight = true,
        colors = UiColors(
            primary = "#854316",
            onPrimary = "#FFFFFF",
            background = "#E8E1D3",
            surface = "#F3EEE4",
            surfaceCard = "#FFFDF8",
            text = "#1F1A14",
            textMuted = "#564D42",
            border = "#C9BEA9"
        )
    ),
    MaterialUiPreset(
        id = "m3-ocean-dark",
        name = "Material Ocean",
        subtitle = "Deep slate & sky cyan",
        isLight = false,
        colors = UiColors(
            primary = "#4CC9FF",
            onPrimary = "#041624",
            background = "#090B10",
            surface = "#121620",
            surfaceCard = "#1E2534",
            text = "#F4F7FB",
            textMuted = "#AEB9CB",
            border = "#343F54"
        )
    ),
    MaterialUiPreset(
        id = "m3-violet-dark",
        name = "Dynamic Violet",
        subtitle = "Material You lavender",
        isLight = false,
        colors = UiColors(
            primary = "#D6C4FF",
            onPrimary = "#321669",
            background = "#100E14",
            surface = "#1A1721",
            surfaceCard = "#282433",
            text = "#EFEAF3",
            textMuted = "#BEB5CA",
            border = "#443D54"
        )
    ),
    MaterialUiPreset(
        id = "m3-sage-dark",
        name = "Botanical Sage",
        subtitle = "Forest tonal green",
        isLight = false,
        colors = UiColors(
            primary = "#A4DC9D",
            onPrimary = "#0B330D",
            background = "#0D120D",
            surface = "#151D15",
            surfaceCard = "#222E22",
            text = "#ECF3EA",
            textMuted = "#AABFA7",
            border = "#394B38"
        )
    ),
    MaterialUiPreset(
        id = "m3-terracotta-dark",
        name = "Terracotta Clay",
        subtitle = "Warm espresso & coral",
        isLight = false,
        colors = UiColors(
            primary = "#FFBC9E",
            onPrimary = "#4F1A09",
            background = "#120D0B",
            surface = "#1D1613",
            surfaceCard = "#2E231E",
            text = "#F7EAE4",
            textMuted = "#CDB4AA",
            border = "#4B3A33"
        )
    ),
    MaterialUiPreset(
        id = "m3-sakura-dark",
        name = "Rose Blossom",
        subtitle = "Velvet plum & sakura",
        isLight = false,
        colors = UiColors(
            primary = "#FBB8DD",
            onPrimary = "#4F1236",
            background = "#120D10",
            surface = "#1D151A",
            surfaceCard = "#2E222A",
            text = "#F7E9F2",
            textMuted = "#CEB5C4",
            border = "#4A3844"
        )
    ),
    MaterialUiPreset(
        id = "m3-indigo-light",
        name = "Material Daylight",
        subtitle = "Crisp white & indigo",
        isLight = true,
        colors = UiColors(
            primary = "#4338CA",
            onPrimary = "#FFFFFF",
            background = "#E6EAF3",
            surface = "#F1F4FA",
            surfaceCard = "#FFFFFF",
            text = "#131622",
            textMuted = "#4B5368",
            border = "#C2CBE0"
        )
    ),
    MaterialUiPreset(
        id = "m3-emerald-light",
        name = "Mint Paper",
        subtitle = "Clean teal & soft sage",
        isLight = true,
        colors = UiColors(
            primary = "#0D6E66",
            onPrimary = "#FFFFFF",
            background = "#E2ECE8",
            surface = "#EFF5F2",
            surfaceCard = "#FFFFFF",
            text = "#11201C",
            textMuted = "#415A53",
            border = "#B6CEC5"
        )
    ),
    MaterialUiPreset(
        id = "m3-cream-light",
        name = "Warm Sandstone",
        subtitle = "M3 cream & sienna",
        isLight = true,
        colors = UiColors(
            primary = "#8E3E1C",
            onPrimary = "#FFFFFF",
            background = "#ECE3D7",
            surface = "#F6F0E8",
            surfaceCard = "#FFFDF9",
            text = "#211711",
            textMuted = "#58483D",
            border = "#CFC1AF"
        )
    )
)

val DEFAULT_UI_THEME_PRESET: MaterialUiPreset =
    MATERIAL_UI_PRESETS.first { it.id == "ink-amber-dark" }

data class UiThemeConfig(
    val presetId: String = DEFAULT_UI_THEME_PRESET.id,
    val style: UiStyleMode = UiStyleMode.TONAL,
    val colors: UiColors = DEFAULT_UI_THEME_PRESET.colors,
    val useDynamicColor: Boolean = false
) {
    val isLight: Boolean get() = isLightHexColor(colors.background)

    fun toJson(): JSONObject = JSONObject()
        .put("presetId", presetId)
        .put("style", style.wireId)
        .put("colors", colors.toJson())
        .put("useDynamicColor", useDynamicColor)

    companion object {
        fun fromJson(obj: JSONObject?): UiThemeConfig {
            if (obj == null) return UiThemeConfig()
            val presetId = obj.optString("presetId", DEFAULT_UI_THEME_PRESET.id)
            val matched = MATERIAL_UI_PRESETS.firstOrNull { it.id == presetId }
                ?: DEFAULT_UI_THEME_PRESET
            val style = UiStyleMode.fromWire(obj.optString("style", ""))
            val baseColors = if (presetId == "custom") DEFAULT_UI_THEME_PRESET.colors else matched.colors
            return UiThemeConfig(
                presetId = presetId,
                style = style,
                colors = UiColors.fromJson(obj.optJSONObject("colors"), baseColors),
                useDynamicColor = obj.optBoolean("useDynamicColor", false)
            )
        }
    }
}

data class ReaderThemePreset(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bgColor: String,
    val textColor: String,
    val accentColor: String,
    val footerColor: String,
    val surfaceColor: String,
    val borderColor: String,
    val engineFallback: ReaderThemeMode
)

val READER_THEME_PRESETS: List<ReaderThemePreset> = listOf(
    ReaderThemePreset(
        id = "starry-night",
        name = "Starry Night",
        isDark = true,
        bgColor = "#07080B",
        textColor = "#D6DAE2",
        accentColor = "#38BDF8",
        footerColor = "#7B8291",
        surfaceColor = "#13161E",
        borderColor = "#252A36",
        engineFallback = ReaderThemeMode.AMOLED
    ),
    ReaderThemePreset(
        id = "oled-black",
        name = "OLED Pitch",
        isDark = true,
        bgColor = "#000000",
        textColor = "#C8CDD6",
        accentColor = "#60A5FA",
        footerColor = "#6B7280",
        surfaceColor = "#111114",
        borderColor = "#222228",
        engineFallback = ReaderThemeMode.AMOLED
    ),
    ReaderThemePreset(
        id = "obsidian-slate",
        name = "Obsidian",
        isDark = true,
        bgColor = "#161922",
        textColor = "#E2E6EE",
        accentColor = "#38BDF8",
        footerColor = "#8B95A8",
        surfaceColor = "#1E2330",
        borderColor = "#2D3446",
        engineFallback = ReaderThemeMode.DARK
    ),
    ReaderThemePreset(
        id = "warm-sepia",
        name = "Warm Sepia",
        isDark = false,
        bgColor = "#F3EAD7",
        textColor = "#3B2F23",
        accentColor = "#B45309",
        footerColor = "#7A6855",
        surfaceColor = "#FAF3E5",
        borderColor = "#DFD2BA",
        engineFallback = ReaderThemeMode.SEPIA
    ),
    ReaderThemePreset(
        id = "parchment",
        name = "Parchment",
        isDark = false,
        bgColor = "#EAE1CE",
        textColor = "#2C241B",
        accentColor = "#0369A1",
        footerColor = "#6E6253",
        surfaceColor = "#F4EDE0",
        borderColor = "#D6CBB4",
        engineFallback = ReaderThemeMode.SEPIA
    ),
    ReaderThemePreset(
        id = "crisp-paper",
        name = "Crisp Daylight",
        isDark = false,
        bgColor = "#FAFAFA",
        textColor = "#18181B",
        accentColor = "#2563EB",
        footerColor = "#71717A",
        surfaceColor = "#FFFFFF",
        borderColor = "#E4E4E7",
        engineFallback = ReaderThemeMode.LIGHT
    ),
    ReaderThemePreset(
        id = "forest-sage",
        name = "Forest Sage",
        isDark = false,
        bgColor = "#DCE6DC",
        textColor = "#1D2B20",
        accentColor = "#15803D",
        footerColor = "#526856",
        surfaceColor = "#E7EFE7",
        borderColor = "#C2D3C2",
        engineFallback = ReaderThemeMode.LIGHT
    )
)

enum class ReadingRulerStyle(val wireId: String, val label: String) {
    BAND("band", "Band"),
    UNDERLINE("underline", "Line"),
    SPOTLIGHT("spotlight", "Focus"),
    CLASSIC("classic", "Ruler");

    companion object {
        fun fromWire(value: String?): ReadingRulerStyle =
            entries.firstOrNull { it.wireId == value } ?: BAND
    }
}

enum class StatusBarTapAction(val wireId: String, val label: String) {
    NONE("none", "Disabled"),
    BOOK_INFO("bookInfo", "Book Info"),
    BOOKMARKS("bookmarks", "Bookmarks"),
    TOC("toc", "Contents");

    companion object {
        fun fromWire(value: String?): StatusBarTapAction =
            entries.firstOrNull { it.wireId == value } ?: NONE
    }
}

enum class TapZoneChoice(val wireId: String, val label: String, val shortLabel: String) {
    DEFAULT("default", "Default Zone", "Default"),
    PREV_PAGE("prevPage", "Previous Page", "Prev"),
    NEXT_PAGE("nextPage", "Next Page", "Next"),
    TOGGLE_CHROME("toggleChrome", "Toggle Menu", "Menu"),
    NEXT_CHAPTER("nextChapter", "Next Chapter", "Next Ch"),
    PREV_CHAPTER("prevChapter", "Previous Chapter", "Prev Ch"),
    BOOKMARKS("bookmarks", "Bookmarks & TOC", "Bookmarks"),
    TOC("toc", "Table of Contents", "TOC"),
    OPTIONS("options", "Reader Options", "Options"),
    NONE("none", "Disabled", "None");

    companion object {
        fun fromWire(value: String?): TapZoneChoice =
            entries.firstOrNull { it.wireId == value } ?: DEFAULT
    }
}

enum class TapZoneScreenKey(val wireId: String, val label: String, val shortLabel: String) {
    GLOBAL("global", "Global Default", "Global"),
    PAGED("paged", "Horizontal Paged Reading", "Paged"),
    VERTICAL("vertical", "Vertical Scroll Reading", "Vertical");

    companion object {
        fun fromPaginationMode(mode: PaginationMode): TapZoneScreenKey =
            if (mode == PaginationMode.VERTICAL_SCROLL) VERTICAL else PAGED

        fun fromWire(value: String?): TapZoneScreenKey? =
            entries.firstOrNull { it.wireId.equals(value, ignoreCase = true) }
    }
}

val DEFAULT_TAP_ZONES: List<TapZoneChoice> = List(9) { TapZoneChoice.DEFAULT }

fun normalizeTapZonesList(zones: List<TapZoneChoice>?): List<TapZoneChoice> {
    if (zones == null || zones.isEmpty()) return DEFAULT_TAP_ZONES
    return List(9) { idx -> zones.getOrElse(idx) { TapZoneChoice.DEFAULT } }
}

fun swapTapZonesLeftRightGrid(zones: List<TapZoneChoice>): List<TapZoneChoice> {
    val safe = normalizeTapZonesList(zones)
    val swapped = MutableList(9) { TapZoneChoice.DEFAULT }
    for (row in 0..2) {
        val base = row * 3
        swapped[base] = safe[base + 2]
        swapped[base + 1] = safe[base + 1]
        swapped[base + 2] = safe[base]
    }
    return swapped.toList()
}

fun resolveEffectiveTapZoneChoice(choice: TapZoneChoice, cellIndex: Int): TapZoneChoice {
    if (choice != TapZoneChoice.DEFAULT) return choice
    val clamped = cellIndex.coerceIn(0, 8)
    if (clamped == 0) return TapZoneChoice.TOC
    if (clamped == 2) return TapZoneChoice.BOOKMARKS
    return when (clamped % 3) {
        0 -> TapZoneChoice.PREV_PAGE
        1 -> TapZoneChoice.TOGGLE_CHROME
        else -> TapZoneChoice.NEXT_PAGE
    }
}

fun buildEngineTapZoneGrid(tapZones: List<TapZoneChoice>): TapZoneGrid {
    val safe = normalizeTapZonesList(tapZones)
    val mapped = safe.mapIndexed { idx, raw ->
        when (resolveEffectiveTapZoneChoice(raw, idx)) {
            TapZoneChoice.PREV_PAGE -> NineZoneAction.PREV_PAGE
            TapZoneChoice.NEXT_PAGE -> NineZoneAction.NEXT_PAGE
            TapZoneChoice.PREV_CHAPTER -> NineZoneAction.PREV_CHAPTER
            TapZoneChoice.NEXT_CHAPTER -> NineZoneAction.NEXT_CHAPTER
            TapZoneChoice.BOOKMARKS -> NineZoneAction.BOOKMARK
            TapZoneChoice.TOC -> NineZoneAction.TOC
            TapZoneChoice.OPTIONS -> NineZoneAction.OPTIONS
            TapZoneChoice.NONE -> NineZoneAction.NONE
            TapZoneChoice.TOGGLE_CHROME,
            TapZoneChoice.DEFAULT -> NineZoneAction.TOGGLE_MENU
        }
    }
    return TapZoneGrid(mapped)
}

enum class HighlightStyle(val wireId: String, val label: String) {
    FILL("fill", "Fill"),
    UNDERLINE("underline", "Underline"),
    STRIKE("strike", "Strike"),
    WAVY("wavy", "Wavy");

    companion object {
        fun fromWire(value: String?): HighlightStyle =
            entries.firstOrNull { it.wireId.equals(value, ignoreCase = true) } ?: FILL
    }
}

enum class PreferredLookupApp(val wireId: String, val label: String, val packageName: String?) {
    BUILTIN("builtin", "In-App Lookup", null),
    GOLDEN_DICT("goldendict", "GoldenDict", "mobi.goldendict.android"),
    COLORDICT("colordict", "ColorDict", "com.socialnmobile.colordict"),
    MDICT("mdict", "MDict", "cn.mdict"),
    CUSTOM_SHARE("share", "Android Share / Other", null);

    companion object {
        fun fromWire(value: String?): PreferredLookupApp =
            entries.firstOrNull { it.wireId.equals(value, ignoreCase = true) } ?: BUILTIN
    }
}

enum class BackgroundTexturePreset(val wireId: String, val label: String) {
    NONE("none", "None"),
    STARRY("starry", "Starry Night"),
    PAPER("paper", "Warm Paper"),
    LINEN("linen", "Linen"),
    PARCHMENT_GRAIN("parchment-grain", "Parchment"),
    SLATE_MIST("slate-mist", "Slate Mist"),
    CUSTOM("custom", "Custom Image");

    companion object {
        fun fromWire(value: String?): BackgroundTexturePreset =
            entries.firstOrNull { it.wireId.equals(value, ignoreCase = true) } ?: NONE
    }
}

data class CustomThemePreset(
    val id: String,
    val name: String,
    val bgColor: String,
    val textColor: String,
    val accentColor: String,
    val footerColor: String
) {
    val isDark: Boolean get() = !isLightHexColor(bgColor)

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("bgColor", bgColor)
        .put("textColor", textColor)
        .put("accentColor", accentColor)
        .put("footerColor", footerColor)

    companion object {
        fun fromJson(obj: JSONObject): CustomThemePreset {
            val bg = normalizeHex(obj.optString("bgColor", ""), "#1A1B26")
            return CustomThemePreset(
                id = obj.optString("id", "custom-${System.currentTimeMillis()}"),
                name = obj.optString("name", "Custom Theme").ifBlank { "Custom Theme" },
                bgColor = bg,
                textColor = normalizeHex(obj.optString("textColor", ""), "#D8DEE9"),
                accentColor = normalizeHex(obj.optString("accentColor", ""), "#38BDF8"),
                footerColor = normalizeHex(obj.optString("footerColor", ""), "#8892A6")
            )
        }
    }
}

data class CustomFontRecord(
    val id: String,
    val name: String,
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val addedAtMs: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("fileName", fileName)
        .put("localPath", localPath)
        .put("mimeType", mimeType)
        .put("addedAtMs", addedAtMs)

    companion object {
        fun fromJson(obj: JSONObject): CustomFontRecord = CustomFontRecord(
            id = obj.optString("id", ""),
            name = obj.optString("name", "Custom Font"),
            fileName = obj.optString("fileName", "font.ttf"),
            localPath = obj.optString("localPath", ""),
            mimeType = obj.optString("mimeType", "font/ttf"),
            addedAtMs = obj.optLong("addedAtMs", 0L)
        )
    }
}

enum class FontRoleAction(val wireId: String, val label: String) {
    KEEP("keep", "Book's font"),
    BODY("body", "Use body font"),
    REPLACE("replace", "Change…");

    companion object {
        fun fromWire(raw: String?): FontRoleAction =
            entries.firstOrNull { it.wireId.equals(raw, ignoreCase = true) } ?: KEEP
    }
}

data class FontRoleMappingRecord(
    val familyKey: String,
    val action: FontRoleAction = FontRoleAction.KEEP,
    val replacementFontId: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("familyKey", familyKey)
        put("action", action.wireId)
        if (!replacementFontId.isNullOrBlank()) put("replacementFontId", replacementFontId)
    }

    companion object {
        fun fromJson(obj: JSONObject): FontRoleMappingRecord? {
            val key = obj.optString("familyKey", "").trim().lowercase()
            if (key.isEmpty()) return null
            val rep = obj.optString("replacementFontId", "").trim().takeIf { it.isNotEmpty() }
            return FontRoleMappingRecord(
                familyKey = key,
                action = FontRoleAction.fromWire(obj.optString("action", "keep")),
                replacementFontId = rep
            )
        }
    }
}

private val UNSAFE_CSS_FONT_CHARS_REGEX = Regex("""['";{}<>\\\u0000-\u001F]""")

fun sanitizeCssFontFamilyName(rawName: String): String =
    rawName.replace(UNSAFE_CSS_FONT_CHARS_REGEX, "").trim().ifBlank { "CustomFont" }

fun resolveFontFamilyCssForId(
    fontId: String,
    customFonts: List<CustomFontRecord>,
    fontManifest: List<BundledFontFamily>
): String? {
    if (fontId.isBlank() || fontId.equals("epub-default", ignoreCase = true)) return null
    val custom = customFonts.firstOrNull { it.id == fontId }
    if (custom != null) {
        val safeName = sanitizeCssFontFamilyName(custom.name)
        return "'$safeName', serif"
    }
    val bundled = fontManifest.firstOrNull {
        it.id.equals(fontId, ignoreCase = true) || it.familyName.equals(fontId, ignoreCase = true)
    }
    return bundled?.cssStack
}

fun buildFontRoleOverridesJson(
    inventory: EpubBookFontInventory?,
    mappings: List<FontRoleMappingRecord>,
    customFonts: List<CustomFontRecord>,
    fontManifest: List<BundledFontFamily>
): String {
    if (inventory == null || inventory.roles.isEmpty()) return "[]"
    val byKey = mappings.associateBy { it.familyKey.trim().lowercase() }
    val arr = JSONArray()
    val bodyFallback = inventory.bodyFontFamilyCss.orEmpty()
    for (role in inventory.roles) {
        val mapping = if (role.isDecorative) null else byKey[role.familyKey]
        val action = if (role.isDecorative) FontRoleAction.KEEP else (mapping?.action ?: FontRoleAction.KEEP)
        val replacementId = mapping?.replacementFontId
        val replacementCss = if (!role.isDecorative && action == FontRoleAction.REPLACE && !replacementId.isNullOrBlank()) {
            resolveFontFamilyCssForId(replacementId, customFonts, fontManifest).orEmpty()
        } else {
            ""
        }
        val obj = JSONObject()
        obj.put("familyKey", role.familyKey)
        obj.put("selectors", JSONArray(role.selectors))
        obj.put("mode", if (action == FontRoleAction.REPLACE && replacementCss.isBlank()) "keep" else action.wireId)
        obj.put("originalFontFamilyCss", role.rawFontFamily)
        obj.put("isBodyRole", role.isBodyRole)
        if (role.isDecorative) obj.put("isDecorative", true)
        if (replacementCss.isNotBlank()) obj.put("fontFamilyCss", replacementCss)
        if (bodyFallback.isNotBlank()) obj.put("bodyFontFamilyCss", bodyFallback)
        arr.put(obj)
    }
    return arr.toString()
}

data class AnnotationRecord(
    val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int = 0,
    val quoteExact: String,
    val elementPath: String = "root",
    val colorHex: String = "#FACC15",
    val style: HighlightStyle = HighlightStyle.FILL,
    val note: String = "",
    val createdAtMs: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("bookId", bookId)
        .put("chapterIndex", chapterIndex)
        .put("chapterTitle", chapterTitle)
        .put("pageIndex", pageIndex)
        .put("quoteExact", quoteExact)
        .put("elementPath", elementPath)
        .put("colorHex", colorHex)
        .put("style", style.wireId)
        .put("note", note)
        .put("createdAtMs", createdAtMs)

    fun toRuntimeJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("chapterIndex", chapterIndex)
        .put("quoteExact", quoteExact)
        .put("colorHex", colorHex)
        .put("style", style.wireId)
        .put("note", note)

    companion object {
        fun fromJson(obj: JSONObject): AnnotationRecord = AnnotationRecord(
            id = obj.getString("id"),
            bookId = obj.getString("bookId"),
            chapterIndex = obj.optInt("chapterIndex", 0).coerceAtLeast(0),
            chapterTitle = obj.optString("chapterTitle", "Chapter"),
            pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
            quoteExact = obj.optString("quoteExact", ""),
            elementPath = obj.optString("elementPath", "root"),
            colorHex = normalizeHex(obj.optString("colorHex", ""), "#FACC15"),
            style = HighlightStyle.fromWire(obj.optString("style", "fill")),
            note = obj.optString("note", ""),
            createdAtMs = obj.optLong("createdAtMs", 0L)
        )
    }
}

data class GlossaryRuleRecord(
    val id: String,
    val bookId: String?, // null = global rule
    val originalTerm: String,
    val replacementTerm: String,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true,
    val createdAtMs: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("bookId", bookId ?: JSONObject.NULL)
        .put("originalTerm", originalTerm)
        .put("replacementTerm", replacementTerm)
        .put("caseSensitive", caseSensitive)
        .put("wholeWord", wholeWord)
        .put("enabled", enabled)
        .put("createdAtMs", createdAtMs)

    companion object {
        fun fromJson(obj: JSONObject): GlossaryRuleRecord {
            val rawBook = obj.opt("bookId")?.toString()
                ?.takeIf { it != "null" && it.isNotBlank() && it != "__global__" }
            return GlossaryRuleRecord(
                id = obj.getString("id"),
                bookId = rawBook,
                originalTerm = obj.optString("originalTerm", ""),
                replacementTerm = obj.optString("replacementTerm", ""),
                caseSensitive = obj.optBoolean("caseSensitive", false),
                wholeWord = obj.optBoolean("wholeWord", true),
                enabled = obj.optBoolean("enabled", true),
                createdAtMs = obj.optLong("createdAtMs", 0L)
            )
        }
    }
}

enum class ChapterShareFormat(val label: String, val extension: String, val mimeType: String) {
    TXT("Plain Text (.txt)", "txt", "text/plain"),
    MARKDOWN("Markdown (.md)", "md", "text/markdown"),
    HTML("Chapter HTML (.html)", "html", "text/html")
}

data class ParagraphEditRecord(
    val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val chapterHref: String = "",
    val chapterTitle: String = "Chapter",
    val elementPath: String = "root",
    val originalText: String,
    val editedText: String,
    val enabled: Boolean = true,
    val updatedAtMs: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("bookId", bookId)
        .put("chapterIndex", chapterIndex)
        .put("chapterHref", chapterHref)
        .put("chapterTitle", chapterTitle)
        .put("elementPath", elementPath)
        .put("originalText", originalText)
        .put("editedText", editedText)
        .put("enabled", enabled)
        .put("updatedAtMs", updatedAtMs)

    fun toRuntimeJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("elementPath", elementPath)
        .put("originalText", originalText)
        .put("editedText", editedText)
        .put("enabled", enabled)

    fun toExportSpec(resolvedChapterHref: String? = null): ParagraphReplacementSpec = ParagraphReplacementSpec(
        chapterHref = resolvedChapterHref?.takeIf { it.isNotBlank() } ?: chapterHref.takeIf { it.isNotBlank() },
        elementPath = elementPath,
        originalText = originalText,
        editedText = editedText,
        enabled = enabled
    )

    companion object {
        fun fromJson(obj: JSONObject): ParagraphEditRecord = ParagraphEditRecord(
            id = obj.getString("id"),
            bookId = obj.getString("bookId"),
            chapterIndex = obj.optInt("chapterIndex", 0).coerceAtLeast(0),
            chapterHref = obj.optString("chapterHref", ""),
            chapterTitle = obj.optString("chapterTitle", "Chapter"),
            elementPath = obj.optString("elementPath", "root"),
            originalText = obj.optString("originalText", ""),
            editedText = obj.optString("editedText", ""),
            enabled = obj.optBoolean("enabled", true),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }
}

data class StatusBarConfig(
    val visible: Boolean = true,
    val positionTop: Boolean = false,
    val showBatteryTime: Boolean = true,
    val use12Hour: Boolean = true,
    val showProgress: Boolean = true,
    val showChapterProgress: Boolean = false,
    val showChapterPages: Boolean = true,
    val showTotalPages: Boolean = false,
    val showChapterName: Boolean = true,
    val align: String = "center", // "left" | "center" | "right"
    val fontSizeSp: Int = 11,
    val marginDp: Int = 12,
    val tapLeftAction: StatusBarTapAction = StatusBarTapAction.TOC,
    val tapRightAction: StatusBarTapAction = StatusBarTapAction.BOOKMARKS
) {
    fun toJson(): JSONObject = JSONObject()
        .put("visible", visible)
        .put("positionTop", false)
        .put("showBatteryTime", showBatteryTime)
        .put("use12Hour", use12Hour)
        .put("showProgress", showProgress)
        .put("showChapterProgress", showChapterProgress)
        .put("showChapterPages", showChapterPages)
        .put("showTotalPages", showTotalPages)
        .put("showChapterName", showChapterName)
        .put("align", align)
        .put("fontSizeSp", fontSizeSp)
        .put("marginDp", marginDp)
        .put("tapLeftAction", tapLeftAction.wireId)
        .put("tapRightAction", tapRightAction.wireId)

    companion object {
        fun fromJson(obj: JSONObject?): StatusBarConfig {
            if (obj == null) return StatusBarConfig()
            val align = "center"
            return StatusBarConfig(
                visible = obj.optBoolean("visible", true),
                positionTop = false,
                showBatteryTime = obj.optBoolean("showBatteryTime", true),
                use12Hour = obj.optBoolean("use12Hour", true),
                showProgress = obj.optBoolean("showProgress", true),
                showChapterProgress = obj.optBoolean("showChapterProgress", false),
                showChapterPages = obj.optBoolean("showChapterPages", true),
                showTotalPages = obj.optBoolean("showTotalPages", false),
                showChapterName = obj.optBoolean("showChapterName", true),
                align = align,
                fontSizeSp = obj.optInt("fontSizeSp", 11).coerceIn(8, 18),
                marginDp = obj.optInt("marginDp", 12).coerceIn(0, 48),
                tapLeftAction = StatusBarTapAction.fromWire(obj.optString("tapLeftAction", "toc")),
                tapRightAction = StatusBarTapAction.fromWire(obj.optString("tapRightAction", "bookmarks"))
            )
        }
    }
}

data class DetectedEpubCss(
    val hasProse: Boolean = false,
    val fontSizePx: Int = 18,
    val fontWeight: Int = 400,
    val fontItalic: Boolean = false,
    val fontUnderline: Boolean = false,
    val textShadow: Boolean = false,
    val lineHeight: Float = 1.7f,
    val paragraphSpacingEm: Float = 1.15f,
    val letterSpacingEm: Float = 0f,
    val textAlign: String = "epub-default",
    val hyphenation: Boolean = false,
    val zoomScale: Float = 1.0f
)

data class AppReaderPrefs(
    val paginationMode: PaginationMode = PaginationMode.VERTICAL_SCROLL,
    val transitionMode: PageTransitionMode = PageTransitionMode.CURL,
    val animationSpeedMs: Int = 320,
    val themePresetId: String = "starry-night",
    val customBgHex: String? = null,
    val customTextHex: String? = null,
    val customLinkHex: String? = null,
    val customFooterHex: String? = null,
    val customThemes: List<CustomThemePreset> = emptyList(),
    val backgroundTexture: BackgroundTexturePreset = BackgroundTexturePreset.NONE,
    val customTextureImagePath: String? = null,
    val backgroundTextureOpacity: Float = 0.40f,
    val backgroundTextureBlurDp: Int = 0,
    val applyBgToLibrary: Boolean = false,
    val invertImageInDarkMode: Boolean = false,
    val transparentImageBackground: Boolean = false,
    val imageRenderMode: ImageRenderMode = ImageRenderMode.ORIGINAL,
    val imageWhiteDimPercent: Int = 35,
    val fontId: String = "epub-default",
    val customFonts: List<CustomFontRecord> = emptyList(),
    val fontSizePx: Int = 18,
    val fontScale: Float = 1.0f,
    val scaleMarginsWithFont: Boolean = true,
    val fontWeight: Int = 400,
    val fontItalic: Boolean = false,
    val fontUnderline: Boolean = false,
    val textShadow: Boolean = false,
    val fontSmoothing: Boolean = true,
    val fontLigatures: Boolean = true,
    val lineHeight: Float = 1.7f,
    val paragraphSpacingEm: Float = 1.15f,
    val letterSpacingEm: Float = 0f,
    val wordSpacingEm: Float = 0f,
    val condensePercent: Int = 100,
    val panelScalePercent: Int = 100,
    val hangingPunctuation: Boolean = false,
    val dropCapMode: String = "original",
    val textAlign: String = "epub-default",
    val hyphenation: Boolean = false,
    val usePublisherStyles: Boolean = true,
    val followEpubCss: Boolean = true,
    val prefsStyleEpoch: Int = 3,
    val overridePublisherColors: Boolean = true,
    val marginLeftPx: Int = 24,
    val marginRightPx: Int = 24,
    val marginTopPx: Int = 24,
    val marginBottomPx: Int = 24,
    val indentFirstLineEm: Float = 0f,
    val trimBlankLines: Boolean = false,
    val twoColumnOnWide: Boolean = true,
    val bionicReading: Boolean = false,
    val highlightFirstWord: Boolean = false,
    val autoScrollSpeed: Int = 3,
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val defaultHighlightStyle: HighlightStyle = HighlightStyle.FILL,
    val defaultHighlightColorHex: String = "#FACC15",
    val preferredLookupApp: PreferredLookupApp = PreferredLookupApp.BUILTIN,
    val brightnessFraction: Float = -1f,
    val keepScreenOn: Boolean = false,
    val hideNotificationPanel: Boolean = true,
    val bluelightFilter: Int = 0,
    val screenDimmer: Int = 0,
    val readingRuler: Boolean = false,
    val readingRulerStyle: ReadingRulerStyle = ReadingRulerStyle.BAND,
    val readingRulerHeightPx: Int = 62,
    val readingRulerOpacity: Float = 0.25f,
    val leftEdgeBrightness: Boolean = true,
    val rightEdgeFontSize: Boolean = true,
    val volumeKeyPageTurn: Boolean = true,
    val invertVolumeKeys: Boolean = false,
    val pinchToZoomFontSize: Boolean = true,
    val hapticsOnPageTurn: Boolean = false,
    val tapZones: List<TapZoneChoice> = DEFAULT_TAP_ZONES,
    val tapZoneCustomPerMode: Boolean = false,
    val tapZoneProfiles: Map<String, List<TapZoneChoice>> = emptyMap(),
    val shelfFilter: ShelfFilter = ShelfFilter.ALL,
    val shelfSort: ShelfSortOrder = ShelfSortOrder.RECENT,
    val shelfGroupBySeries: Boolean = false,
    val shelfIsGridView: Boolean = true,
    val statusBar: StatusBarConfig = StatusBarConfig(),
    val uiTheme: UiThemeConfig = UiThemeConfig(),
    val bookFontRoleMappings: Map<String, List<FontRoleMappingRecord>> = emptyMap(),
    val dismissedConsistencyPairs: Map<String, Set<String>> = emptyMap(),
    val aiSharePromptPresetId: String = "none",
    val aiShareCustomPrompt: String = "",
    val aiShareCopyPromptOnFile: Boolean = true,
    val developerBenchmarkMode: Boolean = false
) {
    fun dismissedConsistencyPairsForBook(bookKey: String): Set<String> {
        val cleanKey = bookKey.trim().lowercase()
        if (cleanKey.isEmpty()) return emptySet()
        return dismissedConsistencyPairs[cleanKey].orEmpty()
    }

    fun withDismissedConsistencyPair(bookKey: String, pairKey: String): AppReaderPrefs {
        val cleanKey = bookKey.trim().lowercase()
        val cleanPair = pairKey.trim().lowercase()
        if (cleanKey.isEmpty() || cleanPair.isEmpty()) return this
        val nextMap = dismissedConsistencyPairs.toMutableMap()
        val updated = nextMap[cleanKey].orEmpty().toMutableSet()
        updated.add(cleanPair)
        nextMap[cleanKey] = updated.toSet()
        return copy(dismissedConsistencyPairs = nextMap.toMap())
    }

    fun clearDismissedConsistencyPairsForBook(bookKey: String): AppReaderPrefs {
        val cleanKey = bookKey.trim().lowercase()
        if (cleanKey.isEmpty() || !dismissedConsistencyPairs.containsKey(cleanKey)) return this
        val nextMap = dismissedConsistencyPairs.toMutableMap()
        nextMap.remove(cleanKey)
        return copy(dismissedConsistencyPairs = nextMap.toMap())
    }

    fun mergeDismissedConsistencyPairsFrom(other: Map<String, Set<String>>): AppReaderPrefs {
        if (other.isEmpty()) return this
        val merged = dismissedConsistencyPairs.mapValues { it.value.toMutableSet() }.toMutableMap()
        other.forEach { (rawKey, pairs) ->
            val cleanKey = rawKey.trim().lowercase()
            if (cleanKey.isEmpty() || pairs.isEmpty()) return@forEach
            val dest = merged.getOrPut(cleanKey) { mutableSetOf() }
            pairs.forEach { pair ->
                val cleanPair = pair.trim().lowercase()
                if (cleanPair.isNotEmpty()) dest.add(cleanPair)
            }
        }
        return copy(dismissedConsistencyPairs = merged.mapValues { it.value.toSet() })
    }

    fun fontRoleMappingsForBook(bookKey: String): List<FontRoleMappingRecord> {
        val cleanKey = bookKey.trim().lowercase()
        if (cleanKey.isEmpty()) return emptyList()
        return bookFontRoleMappings[cleanKey].orEmpty()
    }

    fun withFontRoleMapping(bookKey: String, mapping: FontRoleMappingRecord): AppReaderPrefs {
        val cleanKey = bookKey.trim().lowercase()
        val roleKey = mapping.familyKey.trim().lowercase()
        if (cleanKey.isEmpty() || roleKey.isEmpty()) return this
        val nextMap = bookFontRoleMappings.toMutableMap()
        val updated = nextMap[cleanKey].orEmpty().filterNot { it.familyKey.equals(roleKey, ignoreCase = true) }.toMutableList()
        if (mapping.action != FontRoleAction.KEEP) {
            updated.add(mapping.copy(familyKey = roleKey))
        }
        if (updated.isEmpty()) {
            nextMap.remove(cleanKey)
        } else {
            nextMap[cleanKey] = updated.toList()
        }
        return copy(bookFontRoleMappings = nextMap.toMap())
    }

    fun clearFontRoleMappingsForBook(bookKey: String): AppReaderPrefs {
        val cleanKey = bookKey.trim().lowercase()
        if (cleanKey.isEmpty() || !bookFontRoleMappings.containsKey(cleanKey)) return this
        val nextMap = bookFontRoleMappings.toMutableMap()
        nextMap.remove(cleanKey)
        return copy(bookFontRoleMappings = nextMap.toMap())
    }
    fun tapZonesForScreen(screen: TapZoneScreenKey): List<TapZoneChoice> {
        if (screen == TapZoneScreenKey.GLOBAL || !tapZoneCustomPerMode) {
            return normalizeTapZonesList(tapZones)
        }
        val profile = tapZoneProfiles[screen.wireId]
        return if (profile != null && profile.size == 9) {
            normalizeTapZonesList(profile)
        } else {
            normalizeTapZonesList(tapZones)
        }
    }

    fun tapZonesForMode(mode: PaginationMode): List<TapZoneChoice> =
        tapZonesForScreen(TapZoneScreenKey.fromPaginationMode(mode))

    fun withTapZonesForScreen(
        screen: TapZoneScreenKey,
        zones: List<TapZoneChoice>
    ): AppReaderPrefs {
        val safe = normalizeTapZonesList(zones)
        if (screen == TapZoneScreenKey.GLOBAL || !tapZoneCustomPerMode) {
            return copy(tapZones = safe)
        }
        val nextProfiles = tapZoneProfiles.toMutableMap()
        if (!nextProfiles.containsKey(TapZoneScreenKey.PAGED.wireId)) {
            nextProfiles[TapZoneScreenKey.PAGED.wireId] = normalizeTapZonesList(tapZones)
        }
        if (!nextProfiles.containsKey(TapZoneScreenKey.VERTICAL.wireId)) {
            nextProfiles[TapZoneScreenKey.VERTICAL.wireId] = normalizeTapZonesList(tapZones)
        }
        nextProfiles[screen.wireId] = safe
        return copy(tapZoneProfiles = nextProfiles.toMap())
    }

    fun withTapZoneCustomPerMode(enabled: Boolean): AppReaderPrefs {
        if (!enabled) return copy(tapZoneCustomPerMode = false)
        val nextProfiles = tapZoneProfiles.toMutableMap()
        if (nextProfiles[TapZoneScreenKey.PAGED.wireId]?.size != 9) {
            nextProfiles[TapZoneScreenKey.PAGED.wireId] = normalizeTapZonesList(tapZones)
        }
        if (nextProfiles[TapZoneScreenKey.VERTICAL.wireId]?.size != 9) {
            nextProfiles[TapZoneScreenKey.VERTICAL.wireId] = normalizeTapZonesList(tapZones)
        }
        return copy(
            tapZoneCustomPerMode = true,
            tapZoneProfiles = nextProfiles.toMap()
        )
    }

    fun activeCustomTheme(): CustomThemePreset? =
        customThemes.firstOrNull { it.id == themePresetId }

    fun activeThemePreset(): ReaderThemePreset =
        READER_THEME_PRESETS.firstOrNull { it.id == themePresetId } ?: READER_THEME_PRESETS[0]

    fun effectiveBgHex(): String = customBgHex ?: activeCustomTheme()?.bgColor ?: activeThemePreset().bgColor
    fun effectiveTextHex(): String = customTextHex ?: activeCustomTheme()?.textColor ?: activeThemePreset().textColor
    fun effectiveLinkHex(): String = customLinkHex ?: activeCustomTheme()?.accentColor ?: activeThemePreset().accentColor
    fun effectiveFooterHex(): String = customFooterHex ?: activeCustomTheme()?.footerColor ?: activeThemePreset().footerColor
    fun isDarkReaderTheme(): Boolean = !isLightHexColor(effectiveBgHex())

    fun effectiveMarginPx(rawPx: Int): Int =
        app.bookflow.core.model.scaleMarginPx(
            rawPx = rawPx.coerceIn(0, 96),
            fontScale = snapScale5Pct(fontScale),
            scaleMarginsWithFont = scaleMarginsWithFont
        )

    fun hasEffectiveMarginChangeFrom(previous: AppReaderPrefs): Boolean {
        val prevH = ((previous.marginLeftPx + previous.marginRightPx) / 2).coerceIn(0, 96)
        val prevV = ((previous.marginTopPx + previous.marginBottomPx) / 2).coerceIn(0, 96)
        val nextH = ((marginLeftPx + marginRightPx) / 2).coerceIn(0, 96)
        val nextV = ((marginTopPx + marginBottomPx) / 2).coerceIn(0, 96)
        return effectiveMarginPx(marginLeftPx) != previous.effectiveMarginPx(previous.marginLeftPx) ||
            effectiveMarginPx(marginRightPx) != previous.effectiveMarginPx(previous.marginRightPx) ||
            effectiveMarginPx(marginTopPx) != previous.effectiveMarginPx(previous.marginTopPx) ||
            effectiveMarginPx(marginBottomPx) != previous.effectiveMarginPx(previous.marginBottomPx) ||
            effectiveMarginPx(nextH) != previous.effectiveMarginPx(prevH) ||
            effectiveMarginPx(nextV) != previous.effectiveMarginPx(prevV)
    }

    fun hasWebViewStyleChangeFrom(previous: AppReaderPrefs): Boolean {
        return paginationMode != previous.paginationMode ||
            themePresetId != previous.themePresetId ||
            customBgHex != previous.customBgHex ||
            customTextHex != previous.customTextHex ||
            customLinkHex != previous.customLinkHex ||
            customThemes != previous.customThemes ||
            fontId != previous.fontId ||
            customFonts != previous.customFonts ||
            fontSizePx != previous.fontSizePx ||
            fontScale != previous.fontScale ||
            hasEffectiveMarginChangeFrom(previous) ||
            fontWeight != previous.fontWeight ||
            fontItalic != previous.fontItalic ||
            fontUnderline != previous.fontUnderline ||
            textShadow != previous.textShadow ||
            fontSmoothing != previous.fontSmoothing ||
            fontLigatures != previous.fontLigatures ||
            lineHeight != previous.lineHeight ||
            paragraphSpacingEm != previous.paragraphSpacingEm ||
            letterSpacingEm != previous.letterSpacingEm ||
            wordSpacingEm != previous.wordSpacingEm ||
            condensePercent != previous.condensePercent ||
            panelScalePercent != previous.panelScalePercent ||
            hangingPunctuation != previous.hangingPunctuation ||
            dropCapMode != previous.dropCapMode ||
            textAlign != previous.textAlign ||
            hyphenation != previous.hyphenation ||
            usePublisherStyles != previous.usePublisherStyles ||
            followEpubCss != previous.followEpubCss ||
            overridePublisherColors != previous.overridePublisherColors ||
            kotlin.math.abs(indentFirstLineEm - previous.indentFirstLineEm) > 0.001f ||
            trimBlankLines != previous.trimBlankLines ||
            twoColumnOnWide != previous.twoColumnOnWide ||
            bionicReading != previous.bionicReading ||
            highlightFirstWord != previous.highlightFirstWord ||
            invertImageInDarkMode != previous.invertImageInDarkMode ||
            transparentImageBackground != previous.transparentImageBackground ||
            imageRenderMode != previous.imageRenderMode ||
            imageWhiteDimPercent != previous.imageWhiteDimPercent ||
            bookFontRoleMappings != previous.bookFontRoleMappings ||
            (backgroundTexture != BackgroundTexturePreset.NONE) != (previous.backgroundTexture != BackgroundTexturePreset.NONE)
    }

    fun toEngineSettings(
        customFontsCss: String = "",
        fontRoleOverridesJson: String = "[]",
        annotationsJson: String = "[]",
        glossaryJson: String = "[]",
        paragraphEditsJson: String = "[]",
        systemFontScale: Float = 1.0f
    ): ReaderSettings {
        val preset = activeThemePreset()
        val matchedCustomFont = customFonts.firstOrNull { it.id == fontId }
        val customFamilyCss = matchedCustomFont?.let { "'${sanitizeCssFontFamilyName(it.name)}', serif" }
        return ReaderSettings(
            paginationMode = paginationMode,
            transitionMode = transitionMode,
            animationSpeedMs = animationSpeedMs.coerceIn(150, 1200),
            themeMode = preset.engineFallback,
            fontId = fontId,
            fontSizePx = fontSizePx.coerceIn(10, 36),
            fontWeight = fontWeight.coerceIn(300, 800),
            lineHeight = lineHeight.coerceIn(1.0f, 3.0f),
            paragraphSpacingEm = paragraphSpacingEm.coerceIn(0f, 3.0f),
            marginHorizontalPx = ((marginLeftPx + marginRightPx) / 2).coerceIn(0, 96),
            marginVerticalPx = ((marginTopPx + marginBottomPx) / 2).coerceIn(0, 96),
            textAlign = textAlign,
            overridePublisherColors = overridePublisherColors,
            hyphenation = hyphenation,
            brightnessFraction = brightnessFraction,
            fontScale = snapScale5Pct(fontScale),
            scaleMarginsWithFont = scaleMarginsWithFont,
            fontItalic = fontItalic,
            fontUnderline = fontUnderline,
            textShadow = textShadow,
            fontSmoothing = fontSmoothing,
            fontLigatures = fontLigatures,
            letterSpacingEm = letterSpacingEm.coerceIn(-0.05f, 0.5f),
            wordSpacingEm = wordSpacingEm.coerceIn(-0.05f, 0.6f),
            condensePercent = app.bookflow.core.model.normalizeCondensePercent(condensePercent),
            panelScalePercent = app.bookflow.core.model.normalizePanelScalePercent(panelScalePercent),
            hangingPunctuation = hangingPunctuation,
            dropCapMode = app.bookflow.core.model.normalizeDropCapMode(dropCapMode),
            indentFirstLineEm = indentFirstLineEm.coerceIn(0f, 3f),
            trimBlankLines = trimBlankLines,
            twoColumnOnWide = twoColumnOnWide,
            usePublisherStyles = usePublisherStyles,
            preservePublisherTypography = followEpubCss && usePublisherStyles,
            systemFontScale = systemFontScale.coerceIn(0.75f, 1.35f),
            marginLeftPx = marginLeftPx.coerceIn(0, 96),
            marginRightPx = marginRightPx.coerceIn(0, 96),
            marginTopPx = marginTopPx.coerceIn(0, 96),
            marginBottomPx = marginBottomPx.coerceIn(0, 96),
            customBgHex = effectiveBgHex(),
            customTextHex = effectiveTextHex(),
            customLinkHex = effectiveLinkHex(),
            isDarkTheme = isDarkReaderTheme(),
            bionicReading = bionicReading,
            highlightFirstWord = highlightFirstWord,
            invertImageInDarkMode = invertImageInDarkMode,
            transparentImageBackground = transparentImageBackground,
            imageRenderMode = imageRenderMode,
            imageWhiteDimPercent = imageWhiteDimPercent.coerceIn(0, 60),
            hasBackgroundTexture = backgroundTexture != BackgroundTexturePreset.NONE,
            customFontsCss = customFontsCss,
            customFontFamilyCss = customFamilyCss,
            fontRoleOverridesJson = fontRoleOverridesJson,
            annotationsJson = annotationsJson,
            glossaryJson = glossaryJson,
            paragraphEditsJson = paragraphEditsJson
        )
    }

    fun withDetectedEpubCss(detected: DetectedEpubCss): AppReaderPrefs {
        if (!detected.hasProse) return this
        return copy(
            fontSizePx = detected.fontSizePx.coerceIn(10, 36),
            fontWeight = ((detected.fontWeight.coerceIn(300, 800) + 50) / 100) * 100,
            fontItalic = detected.fontItalic,
            fontUnderline = detected.fontUnderline,
            lineHeight = snapStep(detected.lineHeight, 0.05f, 1.1f, 2.6f),
            paragraphSpacingEm = snapStep(detected.paragraphSpacingEm, 0.05f, 0f, 2.2f),
            letterSpacingEm = snapStep(detected.letterSpacingEm, 0.01f, -0.04f, 0.24f),
            hyphenation = detected.hyphenation,
            textAlign = "epub-default"
        )
    }

    fun resetTypographyToEpubOriginal(detected: DetectedEpubCss? = null): AppReaderPrefs {
        val base = copy(
            fontId = "epub-default",
            usePublisherStyles = true,
            followEpubCss = true,
            prefsStyleEpoch = 3,
            overridePublisherColors = false,
            textAlign = "epub-default",
            fontSizePx = 18,
            fontScale = 1.0f,
            fontWeight = 400,
            fontItalic = false,
            fontUnderline = false,
            textShadow = false,
            fontSmoothing = true,
            fontLigatures = true,
            hyphenation = false,
            lineHeight = 1.7f,
            paragraphSpacingEm = 1.15f,
            letterSpacingEm = 0f,
            wordSpacingEm = 0f,
            condensePercent = 100,
            panelScalePercent = 100,
            hangingPunctuation = false,
            dropCapMode = "original",
            marginLeftPx = 24,
            marginRightPx = 24,
            marginTopPx = 24,
            marginBottomPx = 24,
            indentFirstLineEm = 0f,
            trimBlankLines = false
        )
        return if (detected != null && detected.hasProse) {
            base.withDetectedEpubCss(detected)
        } else {
            base
        }
    }

    fun resolveTextureOpacityForTheme(
        isTargetDark: Boolean,
        currentOpacity: Float = backgroundTextureOpacity
    ): Float {
        if (isTargetDark) return currentOpacity.coerceIn(0.05f, 0.85f)
        return when {
            kotlin.math.abs(currentOpacity - DEFAULT_DARK_TEXTURE_OPACITY) < 0.001f -> DEFAULT_DAY_TEXTURE_OPACITY
            currentOpacity > MAX_DAY_TEXTURE_OPACITY -> MAX_DAY_TEXTURE_OPACITY
            else -> currentOpacity.coerceIn(0.05f, MAX_DAY_TEXTURE_OPACITY)
        }
    }

    fun toggleDayNight(): AppReaderPrefs {
        val nextDark = !isDarkReaderTheme()
        val nextId = if (nextDark) "starry-night" else "warm-sepia"
        return copy(
            themePresetId = nextId,
            customBgHex = null,
            customTextHex = null,
            customLinkHex = null,
            customFooterHex = null,
            backgroundTextureOpacity = if (!nextDark) {
                resolveTextureOpacityForTheme(isTargetDark = false)
            } else {
                backgroundTextureOpacity
            },
            overridePublisherColors = true
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("paginationMode", paginationMode.wireName)
        put("transitionMode", transitionMode.name)
        put("animationSpeedMs", animationSpeedMs)
        put("themePresetId", themePresetId)
        if (customBgHex != null) put("customBgHex", customBgHex)
        if (customTextHex != null) put("customTextHex", customTextHex)
        if (customLinkHex != null) put("customLinkHex", customLinkHex)
        if (customFooterHex != null) put("customFooterHex", customFooterHex)
        put("customThemes", JSONArray(customThemes.map { it.toJson() }))
        put("backgroundTexture", backgroundTexture.wireId)
        if (customTextureImagePath != null) put("customTextureImagePath", customTextureImagePath)
        put("backgroundTextureOpacity", backgroundTextureOpacity.toDouble())
        put("backgroundTextureBlurDp", backgroundTextureBlurDp)
        put("applyBgToLibrary", applyBgToLibrary)
        put("invertImageInDarkMode", invertImageInDarkMode)
        put("transparentImageBackground", transparentImageBackground)
        put("imageRenderMode", imageRenderMode.wireId)
        put("imageWhiteDimPercent", imageWhiteDimPercent.coerceIn(0, 60))
        put("fontId", fontId)
        put("customFonts", JSONArray(customFonts.map { it.toJson() }))
        put("fontSizePx", fontSizePx)
        put("fontScale", snapScale5Pct(fontScale).toDouble())
        put("scaleMarginsWithFont", scaleMarginsWithFont)
        put("fontWeight", fontWeight)
        put("fontItalic", fontItalic)
        put("fontUnderline", fontUnderline)
        put("textShadow", textShadow)
        put("fontSmoothing", fontSmoothing)
        put("fontLigatures", fontLigatures)
        put("lineHeight", lineHeight.toDouble())
        put("paragraphSpacingEm", paragraphSpacingEm.toDouble())
        put("letterSpacingEm", letterSpacingEm.toDouble())
        put("wordSpacingEm", wordSpacingEm.toDouble())
        put("condensePercent", app.bookflow.core.model.normalizeCondensePercent(condensePercent))
        put("panelScalePercent", app.bookflow.core.model.normalizePanelScalePercent(panelScalePercent))
        put("hangingPunctuation", hangingPunctuation)
        put("dropCapMode", app.bookflow.core.model.normalizeDropCapMode(dropCapMode))
        put("textAlign", textAlign)
        put("hyphenation", hyphenation)
        put("usePublisherStyles", usePublisherStyles)
        put("followEpubCss", followEpubCss)
        put("prefsStyleEpoch", prefsStyleEpoch)
        put("overridePublisherColors", overridePublisherColors)
        put("marginLeftPx", marginLeftPx)
        put("marginRightPx", marginRightPx)
        put("marginTopPx", marginTopPx)
        put("marginBottomPx", marginBottomPx)
        put("indentFirstLineEm", indentFirstLineEm.coerceIn(0f, 3f).toDouble())
        put("trimBlankLines", trimBlankLines)
        put("twoColumnOnWide", twoColumnOnWide)
        put("bionicReading", bionicReading)
        put("highlightFirstWord", highlightFirstWord)
        put("autoScrollSpeed", autoScrollSpeed)
        put("ttsRate", ttsRate.coerceIn(0.5f, 2.0f).toDouble())
        put("ttsPitch", ttsPitch.coerceIn(0.7f, 1.5f).toDouble())
        put("defaultHighlightStyle", defaultHighlightStyle.wireId)
        put("defaultHighlightColorHex", defaultHighlightColorHex)
        put("preferredLookupApp", preferredLookupApp.wireId)
        put("brightnessFraction", brightnessFraction.toDouble())
        put("keepScreenOn", keepScreenOn)
        put("hideNotificationPanel", hideNotificationPanel)
        put("bluelightFilter", bluelightFilter)
        put("screenDimmer", screenDimmer)
        put("readingRuler", readingRuler)
        put("readingRulerStyle", readingRulerStyle.wireId)
        put("readingRulerHeightPx", readingRulerHeightPx)
        put("readingRulerOpacity", readingRulerOpacity.toDouble())
        put("leftEdgeBrightness", leftEdgeBrightness)
        put("rightEdgeFontSize", rightEdgeFontSize)
        put("volumeKeyPageTurn", volumeKeyPageTurn)
        put("invertVolumeKeys", invertVolumeKeys)
        put("pinchToZoomFontSize", pinchToZoomFontSize)
        put("hapticsOnPageTurn", hapticsOnPageTurn)
        put("tapZones", JSONArray(tapZones.map { it.wireId }))
        put("tapZoneCustomPerMode", tapZoneCustomPerMode)
        if (tapZoneProfiles.isNotEmpty()) {
            val profilesObj = JSONObject()
            tapZoneProfiles.forEach { (key, list) ->
                if (list.size == 9) {
                    profilesObj.put(key, JSONArray(list.map { it.wireId }))
                }
            }
            put("tapZoneProfiles", profilesObj)
        }
        put("shelfFilter", shelfFilter.wireId)
        put("shelfSort", shelfSort.wireId)
        put("shelfGroupBySeries", shelfGroupBySeries)
        put("shelfIsGridView", shelfIsGridView)
        put("statusBar", statusBar.toJson())
        put("uiTheme", uiTheme.toJson())
        if (bookFontRoleMappings.isNotEmpty()) {
            val roleMapObj = JSONObject()
            bookFontRoleMappings.forEach { (bookKey, list) ->
                if (bookKey.isNotBlank() && list.isNotEmpty()) {
                    roleMapObj.put(bookKey, JSONArray(list.map { it.toJson() }))
                }
            }
            if (roleMapObj.length() > 0) {
                put("bookFontRoleMappings", roleMapObj)
            }
        }
        if (dismissedConsistencyPairs.isNotEmpty()) {
            val dismissedObj = JSONObject()
            dismissedConsistencyPairs.forEach { (bookKey, set) ->
                if (bookKey.isNotBlank() && set.isNotEmpty()) {
                    dismissedObj.put(bookKey, JSONArray(set.toList().sorted()))
                }
            }
            if (dismissedObj.length() > 0) {
                put("dismissedConsistencyPairs", dismissedObj)
            }
        }
        put("aiSharePromptPresetId", aiSharePromptPresetId)
        if (aiShareCustomPrompt.isNotBlank()) {
            put("aiShareCustomPrompt", aiShareCustomPrompt)
        }
        put("aiShareCopyPromptOnFile", aiShareCopyPromptOnFile)
        put("developerBenchmarkMode", developerBenchmarkMode)
    }

    companion object {
        const val DEFAULT_DARK_TEXTURE_OPACITY = 0.40f
        const val DEFAULT_DAY_TEXTURE_OPACITY = 0.10f
        const val MAX_DAY_TEXTURE_OPACITY = 0.20f

        fun fromJson(obj: JSONObject?): AppReaderPrefs {
            if (obj == null) return AppReaderPrefs()
            val mode = PaginationMode.fromWireName(obj.optString("paginationMode"))
            val transition = PageTransitionMode.fromRaw(
                obj.optString("transitionMode", PageTransitionMode.CURL.name)
            )
            val zonesArr = obj.optJSONArray("tapZones")
            val tapZones = if (zonesArr != null && zonesArr.length() == 9) {
                List(9) { i -> TapZoneChoice.fromWire(zonesArr.optString(i, "default")) }
            } else {
                DEFAULT_TAP_ZONES
            }
            val parsedProfiles = linkedMapOf<String, List<TapZoneChoice>>()
            val profilesObj = obj.optJSONObject("tapZoneProfiles")
            if (profilesObj != null) {
                val keys = profilesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = profilesObj.optJSONArray(key)
                    if (arr != null && arr.length() == 9) {
                        parsedProfiles[key] = List(9) { i ->
                            TapZoneChoice.fromWire(arr.optString(i, "default"))
                        }
                    }
                }
            }
            // Compatibility with optional flat keys
            obj.optJSONArray("pagedTapZones")?.takeIf { it.length() == 9 }?.let { arr ->
                parsedProfiles.putIfAbsent(
                    TapZoneScreenKey.PAGED.wireId,
                    List(9) { i -> TapZoneChoice.fromWire(arr.optString(i, "default")) }
                )
            }
            obj.optJSONArray("verticalTapZones")?.takeIf { it.length() == 9 }?.let { arr ->
                parsedProfiles.putIfAbsent(
                    TapZoneScreenKey.VERTICAL.wireId,
                    List(9) { i -> TapZoneChoice.fromWire(arr.optString(i, "default")) }
                )
            }
            val customThemesArr = obj.optJSONArray("customThemes")
            val customThemes = buildList {
                if (customThemesArr != null) {
                    for (i in 0 until customThemesArr.length()) {
                        customThemesArr.optJSONObject(i)?.let { add(CustomThemePreset.fromJson(it)) }
                    }
                }
            }
            val customFontsArr = obj.optJSONArray("customFonts")
            val customFonts = buildList {
                if (customFontsArr != null) {
                    for (i in 0 until customFontsArr.length()) {
                        customFontsArr.optJSONObject(i)?.let {
                            val rec = CustomFontRecord.fromJson(it)
                            if (rec.id.isNotBlank()) add(rec)
                        }
                    }
                }
            }
            val rawBg = obj.optString("customBgHex", "").takeIf { it.isNotBlank() }
            val rawText = obj.optString("customTextHex", "").takeIf { it.isNotBlank() }
            val rawLink = obj.optString("customLinkHex", "").takeIf { it.isNotBlank() }
            val rawFooter = obj.optString("customFooterHex", "").takeIf { it.isNotBlank() }
            val rawTexImg = obj.optString("customTextureImagePath", "").takeIf { it.isNotBlank() }
            val storedEpoch = obj.optInt("prefsStyleEpoch", 1)
            val resolvedFontId = obj.optString("fontId", "epub-default").ifBlank { "epub-default" }
            val resolvedUsePubStyles = obj.optBoolean("usePublisherStyles", true)
            val upgradedFromLegacyEpoch = storedEpoch < 2
            val upgradedFromShadowBlurEpoch = storedEpoch < 3
            val resolvedTextShadow = if (upgradedFromShadowBlurEpoch) false else obj.optBoolean("textShadow", false)
            val resolvedFontSmoothing = if (upgradedFromLegacyEpoch) true else obj.optBoolean("fontSmoothing", true)
            val resolvedFollowEpubCss = if (upgradedFromLegacyEpoch) {
                resolvedFontId.equals("epub-default", ignoreCase = true) && resolvedUsePubStyles
            } else {
                obj.optBoolean("followEpubCss", resolvedFontId.equals("epub-default", ignoreCase = true) && resolvedUsePubStyles)
            }
            val parsedRoleMappings = linkedMapOf<String, List<FontRoleMappingRecord>>()
            val roleMapObj = obj.optJSONObject("bookFontRoleMappings")
            if (roleMapObj != null) {
                val keys = roleMapObj.keys()
                while (keys.hasNext()) {
                    val bookKey = keys.next().trim().lowercase()
                    val arr = roleMapObj.optJSONArray(bookKey) ?: continue
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { FontRoleMappingRecord.fromJson(it)?.let(::add) }
                        }
                    }
                    if (bookKey.isNotEmpty() && list.isNotEmpty()) {
                        parsedRoleMappings[bookKey] = list
                    }
                }
            }
            val parsedDismissedPairs = linkedMapOf<String, Set<String>>()
            val dismissedObj = obj.optJSONObject("dismissedConsistencyPairs")
            if (dismissedObj != null) {
                val keys = dismissedObj.keys()
                while (keys.hasNext()) {
                    val bookKey = keys.next().trim().lowercase()
                    val arr = dismissedObj.optJSONArray(bookKey) ?: continue
                    val pairs = buildSet {
                        for (i in 0 until arr.length()) {
                            val raw = arr.optString(i, "").trim().lowercase()
                            if (raw.isNotEmpty()) add(raw)
                        }
                    }
                    if (bookKey.isNotEmpty() && pairs.isNotEmpty()) {
                        parsedDismissedPairs[bookKey] = pairs
                    }
                }
            }
            return AppReaderPrefs(
                paginationMode = mode,
                transitionMode = transition,
                animationSpeedMs = obj.optInt("animationSpeedMs", 320).coerceIn(150, 1200),
                themePresetId = obj.optString("themePresetId", "starry-night"),
                customBgHex = rawBg?.let { normalizeHex(it, "#07080B") },
                customTextHex = rawText?.let { normalizeHex(it, "#D6DAE2") },
                customLinkHex = rawLink?.let { normalizeHex(it, "#38BDF8") },
                customFooterHex = rawFooter?.let { normalizeHex(it, "#7B8291") },
                customThemes = customThemes,
                backgroundTexture = BackgroundTexturePreset.fromWire(obj.optString("backgroundTexture", "none")),
                customTextureImagePath = rawTexImg,
                backgroundTextureOpacity = obj.optDouble("backgroundTextureOpacity", 0.40).toFloat().coerceIn(0.05f, 0.85f),
                backgroundTextureBlurDp = obj.optInt("backgroundTextureBlurDp", 0).coerceIn(0, 20),
                applyBgToLibrary = obj.optBoolean("applyBgToLibrary", false),
                invertImageInDarkMode = obj.optBoolean("invertImageInDarkMode", false),
                transparentImageBackground = obj.optBoolean("transparentImageBackground", false),
                imageRenderMode = if (obj.has("imageRenderMode")) {
                    ImageRenderMode.fromWire(obj.optString("imageRenderMode", "original"))
                } else {
                    ImageRenderMode.fromLegacy(
                        transparentBg = obj.optBoolean("transparentImageBackground", false),
                        invertInDark = obj.optBoolean("invertImageInDarkMode", false)
                    )
                },
                imageWhiteDimPercent = obj.optInt("imageWhiteDimPercent", 35).coerceIn(0, 60),
                fontId = resolvedFontId,
                customFonts = customFonts,
                fontSizePx = obj.optInt("fontSizePx", 18).coerceIn(10, 36),
                fontScale = snapScale5Pct(obj.optDouble("fontScale", 1.0).toFloat()),
                scaleMarginsWithFont = obj.optBoolean("scaleMarginsWithFont", false),
                fontWeight = ((obj.optInt("fontWeight", 400).coerceIn(300, 800) + 50) / 100) * 100,
                fontItalic = obj.optBoolean("fontItalic", false),
                fontUnderline = obj.optBoolean("fontUnderline", false),
                textShadow = resolvedTextShadow,
                fontSmoothing = resolvedFontSmoothing,
                fontLigatures = obj.optBoolean("fontLigatures", resolvedFontSmoothing),
                lineHeight = obj.optDouble("lineHeight", 1.7).toFloat().coerceIn(1.0f, 3.0f),
                paragraphSpacingEm = obj.optDouble("paragraphSpacingEm", 1.15).toFloat().coerceIn(0f, 3.0f),
                letterSpacingEm = obj.optDouble("letterSpacingEm", 0.0).toFloat().coerceIn(-0.05f, 0.5f),
                wordSpacingEm = obj.optDouble("wordSpacingEm", 0.0).toFloat().coerceIn(-0.05f, 0.6f),
                condensePercent = app.bookflow.core.model.normalizeCondensePercent(obj.optInt("condensePercent", 100)),
                panelScalePercent = app.bookflow.core.model.normalizePanelScalePercent(obj.optInt("panelScalePercent", 100)),
                hangingPunctuation = obj.optBoolean("hangingPunctuation", false),
                dropCapMode = app.bookflow.core.model.normalizeDropCapMode(obj.optString("dropCapMode", "original")),
                textAlign = obj.optString("textAlign", "epub-default"),
                hyphenation = obj.optBoolean("hyphenation", false),
                usePublisherStyles = resolvedUsePubStyles,
                followEpubCss = resolvedFollowEpubCss,
                prefsStyleEpoch = 3,
                overridePublisherColors = obj.optBoolean("overridePublisherColors", true),
                marginLeftPx = obj.optInt("marginLeftPx", 24).coerceIn(0, 96),
                marginRightPx = obj.optInt("marginRightPx", 24).coerceIn(0, 96),
                marginTopPx = obj.optInt("marginTopPx", 24).coerceIn(0, 96),
                marginBottomPx = obj.optInt("marginBottomPx", 24).coerceIn(0, 96),
                indentFirstLineEm = when {
                    obj.has("indentFirstLineEm") -> obj.optDouble("indentFirstLineEm", 0.0).toFloat().coerceIn(0f, 3f)
                    obj.optBoolean("indentFirstLine", false) -> 1.5f
                    else -> 0f
                },
                trimBlankLines = obj.optBoolean("trimBlankLines", false),
                twoColumnOnWide = obj.optBoolean("twoColumnOnWide", true),
                bionicReading = obj.optBoolean("bionicReading", false),
                highlightFirstWord = obj.optBoolean("highlightFirstWord", false),
                autoScrollSpeed = obj.optInt("autoScrollSpeed", 3).coerceIn(1, 10),
                ttsRate = obj.optDouble("ttsRate", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                ttsPitch = obj.optDouble("ttsPitch", 1.0).toFloat().coerceIn(0.7f, 1.5f),
                defaultHighlightStyle = HighlightStyle.fromWire(obj.optString("defaultHighlightStyle", "fill")),
                defaultHighlightColorHex = normalizeHex(obj.optString("defaultHighlightColorHex", ""), "#FACC15"),
                preferredLookupApp = PreferredLookupApp.fromWire(obj.optString("preferredLookupApp", "builtin")),
                brightnessFraction = obj.optDouble("brightnessFraction", -1.0).toFloat(),
                keepScreenOn = obj.optBoolean("keepScreenOn", false),
                hideNotificationPanel = obj.optBoolean("hideNotificationPanel", true),
                bluelightFilter = obj.optInt("bluelightFilter", 0).coerceIn(0, 60),
                screenDimmer = obj.optInt("screenDimmer", 0).coerceIn(0, 70),
                readingRuler = obj.optBoolean("readingRuler", false),
                readingRulerStyle = ReadingRulerStyle.fromWire(obj.optString("readingRulerStyle", "band")),
                readingRulerHeightPx = obj.optInt("readingRulerHeightPx", 62).coerceIn(20, 140),
                readingRulerOpacity = obj.optDouble("readingRulerOpacity", 0.25).toFloat().coerceIn(0.05f, 0.95f),
                leftEdgeBrightness = obj.optBoolean("leftEdgeBrightness", true),
                rightEdgeFontSize = obj.optBoolean("rightEdgeFontSize", true),
                volumeKeyPageTurn = obj.optBoolean("volumeKeyPageTurn", true),
                invertVolumeKeys = obj.optBoolean("invertVolumeKeys", false),
                pinchToZoomFontSize = obj.optBoolean("pinchToZoomFontSize", true),
                hapticsOnPageTurn = obj.optBoolean("hapticsOnPageTurn", false),
                tapZones = tapZones,
                tapZoneCustomPerMode = obj.optBoolean("tapZoneCustomPerMode", false),
                tapZoneProfiles = parsedProfiles.toMap(),
                shelfFilter = ShelfFilter.fromWire(obj.optString("shelfFilter", "all")),
                shelfSort = ShelfSortOrder.fromWire(obj.optString("shelfSort", "recent")),
                shelfGroupBySeries = obj.optBoolean("shelfGroupBySeries", false),
                shelfIsGridView = obj.optBoolean("shelfIsGridView", true),
                statusBar = StatusBarConfig.fromJson(obj.optJSONObject("statusBar")),
                uiTheme = UiThemeConfig.fromJson(obj.optJSONObject("uiTheme")),
                bookFontRoleMappings = parsedRoleMappings.toMap(),
                dismissedConsistencyPairs = parsedDismissedPairs.toMap(),
                aiSharePromptPresetId = obj.optString("aiSharePromptPresetId", "none").ifBlank { "none" },
                aiShareCustomPrompt = obj.optString("aiShareCustomPrompt", "").take(600),
                aiShareCopyPromptOnFile = obj.optBoolean("aiShareCopyPromptOnFile", true),
                developerBenchmarkMode = obj.optBoolean("developerBenchmarkMode", false)
            )
        }
    }
}

data class LocalBookRecord(
    val id: String,
    val title: String,
    val author: String,
    val description: String = "",
    val language: String = "en",
    val filePath: String,
    val coverPath: String? = null,
    val sourceUri: String? = null,
    val corpusAssetName: String? = null,
    val isBuiltInCorpus: Boolean = false,
    val chapterCount: Int = 1,
    val fileSizeBytes: Long = 0L,
    val addedAtMs: Long = 0L,
    val lastReadAtMs: Long = 0L,
    val lastChapterIndex: Int = 0,
    val lastPageIndex: Int = 0,
    val lastTotalPagesInChapter: Int = 1,
    val lastAnchorPath: String = "",
    val lastAnchorId: String = "",
    val lastChapterProgress: Double = -1.0,
    val overallPercent: Int = 0,
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val readingSeconds: Long = 0L,
    val dailySeconds: Map<String, Long> = emptyMap(),
    val category: String = "",
    val series: String = "",
    val tags: List<String> = emptyList(),
    val fileSha256: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("author", author)
        put("description", description)
        put("language", language)
        put("filePath", filePath)
        if (coverPath != null) put("coverPath", coverPath)
        if (sourceUri != null) put("sourceUri", sourceUri)
        if (corpusAssetName != null) put("corpusAssetName", corpusAssetName)
        put("isBuiltInCorpus", isBuiltInCorpus)
        put("chapterCount", chapterCount)
        put("fileSizeBytes", fileSizeBytes)
        put("addedAtMs", addedAtMs)
        put("lastReadAtMs", lastReadAtMs)
        put("lastChapterIndex", lastChapterIndex)
        put("lastPageIndex", lastPageIndex)
        put("lastTotalPagesInChapter", lastTotalPagesInChapter)
        if (lastAnchorPath.isNotBlank()) put("lastAnchorPath", lastAnchorPath)
        if (lastAnchorId.isNotBlank()) put("lastAnchorId", lastAnchorId)
        if (lastChapterProgress >= 0.0 && lastChapterProgress.isFinite()) {
            put("lastChapterProgress", lastChapterProgress.coerceIn(0.0, 1.0))
        }
        put("overallPercent", overallPercent)
        put("isFavorite", isFavorite)
        put("rating", rating)
        put("readingSeconds", readingSeconds)
        val dailyObj = JSONObject()
        dailySeconds.forEach { (day, sec) -> dailyObj.put(day, sec) }
        put("dailySeconds", dailyObj)
        if (category.isNotBlank()) put("category", category)
        if (series.isNotBlank()) put("series", series)
        if (tags.isNotEmpty()) put("tags", JSONArray(tags))
        if (fileSha256.isNotBlank()) put("fileSha256", fileSha256)
    }

    companion object {
        fun fromJson(obj: JSONObject): LocalBookRecord {
            val dailyObj = obj.optJSONObject("dailySeconds")
            val dailyMap = mutableMapOf<String, Long>()
            if (dailyObj != null) {
                val keys = dailyObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = dailyObj.optLong(k, 0L)
                    if (v > 0L) dailyMap[k] = v
                }
            }
            val tagsArr = obj.optJSONArray("tags")
            val tagsList = buildList {
                if (tagsArr != null) {
                    for (i in 0 until tagsArr.length()) {
                        val t = tagsArr.optString(i, "").trim()
                        if (t.isNotEmpty()) add(t)
                    }
                }
            }
            return LocalBookRecord(
                id = obj.getString("id"),
                title = obj.optString("title", "Untitled Book"),
                author = obj.optString("author", "Unknown Author"),
                description = obj.optString("description", ""),
                language = obj.optString("language", "en"),
                filePath = obj.getString("filePath"),
                coverPath = obj.optString("coverPath", "").takeIf { it.isNotBlank() },
                sourceUri = obj.optString("sourceUri", "").takeIf { it.isNotBlank() },
                corpusAssetName = obj.optString("corpusAssetName", "").takeIf { it.isNotBlank() },
                isBuiltInCorpus = obj.optBoolean("isBuiltInCorpus", false),
                chapterCount = obj.optInt("chapterCount", 1).coerceAtLeast(1),
                fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                addedAtMs = obj.optLong("addedAtMs", 0L),
                lastReadAtMs = obj.optLong("lastReadAtMs", 0L),
                lastChapterIndex = obj.optInt("lastChapterIndex", 0).coerceAtLeast(0),
                lastPageIndex = obj.optInt("lastPageIndex", 0).coerceAtLeast(0),
                lastTotalPagesInChapter = obj.optInt("lastTotalPagesInChapter", 1).coerceAtLeast(1),
                lastAnchorPath = obj.optString("lastAnchorPath", "").trim(),
                lastAnchorId = obj.optString("lastAnchorId", "").trim(),
                lastChapterProgress = if (obj.has("lastChapterProgress")) {
                    obj.optDouble("lastChapterProgress", -1.0).takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: -1.0
                } else {
                    -1.0
                },
                overallPercent = obj.optInt("overallPercent", 0).coerceIn(0, 100),
                isFavorite = obj.optBoolean("isFavorite", false),
                rating = obj.optInt("rating", 0).coerceIn(0, 5),
                readingSeconds = obj.optLong("readingSeconds", 0L).coerceAtLeast(0L),
                dailySeconds = dailyMap,
                category = obj.optString("category", "").trim(),
                series = obj.optString("series", "").trim(),
                tags = tagsList,
                fileSha256 = obj.optString("fileSha256", "").trim()
            )
        }
    }
}

/**
 * Mirrors v1.6.0 resolveStartupBookTarget:
 * - Honors explicit launch targets first when valid & readable
 * - Respects openLibraryOnly when no explicit target is requested
 * - Skips skipBookId when recovering from a previous mid-open crash
 * - Picks the most recently opened book (lastReadAtMs > 0) that is readable
 * - Returns null (graceful fallback to Bookshelf) when no previously opened book is available
 */
fun resolveStartupBookTarget(
    books: List<LocalBookRecord>,
    explicitBookId: String? = null,
    openLibraryOnly: Boolean = false,
    skipBookId: String? = null,
    isBookReadable: (LocalBookRecord) -> Boolean = { true }
): LocalBookRecord? {
    if (books.isEmpty()) return null
    val explicit = explicitBookId?.trim()?.takeIf { it.isNotEmpty() }
    if (explicit != null) {
        val matched = books.firstOrNull { it.id == explicit && isBookReadable(it) }
        if (matched != null) return matched
    }
    if (openLibraryOnly) return null

    return books
        .asSequence()
        .filter { it.id != skipBookId && it.lastReadAtMs > 0L && isBookReadable(it) }
        .maxWithOrNull(
            compareBy<LocalBookRecord> { it.lastReadAtMs }
                .thenBy { it.addedAtMs }
        )
}

data class BookmarkRecord(
    val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val snippet: String,
    val createdAtMs: Long
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("bookId", bookId)
        .put("chapterIndex", chapterIndex)
        .put("chapterTitle", chapterTitle)
        .put("pageIndex", pageIndex)
        .put("snippet", snippet)
        .put("createdAtMs", createdAtMs)

    companion object {
        fun fromJson(obj: JSONObject): BookmarkRecord = BookmarkRecord(
            id = obj.getString("id"),
            bookId = obj.getString("bookId"),
            chapterIndex = obj.optInt("chapterIndex", 0).coerceAtLeast(0),
            chapterTitle = obj.optString("chapterTitle", "Chapter"),
            pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
            snippet = obj.optString("snippet", ""),
            createdAtMs = obj.optLong("createdAtMs", 0L)
        )
    }
}

data class InBookSearchOccurrence(
    val fragmentId: String?,
    val snippet: String,
    val matchStart: Int = 0,
    val matchEnd: Int = 0,
    val structuralPath: String = "",
    val quoteExact: String = ""
)

data class InBookSearchMatch(
    val chapterIndex: Int,
    val chapterTitle: String,
    val fragmentId: String?,
    val snippet: String,
    val matchCount: Int,
    val matchStartInSnippet: Int = 0,
    val matchEndInSnippet: Int = 0,
    val occurrences: List<InBookSearchOccurrence> = emptyList(),
    val firstStructuralPath: String = "",
    val firstQuoteExact: String = ""
)

enum class ShelfFilter(val label: String, val wireId: String) {
    ALL("All", "all"),
    READING("Reading", "reading"),
    FAVORITES("Favorites", "favorites"),
    FINISHED("Finished", "finished");

    companion object {
        fun fromWire(value: String?): ShelfFilter =
            entries.firstOrNull {
                it.wireId.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: ALL
    }
}

enum class ShelfSortOrder(val label: String, val wireId: String) {
    RECENT("Recent", "recent"),
    TITLE("Title", "title"),
    AUTHOR("Author", "author"),
    PROGRESS("Progress", "progress"),
    SERIES("Series", "series");

    companion object {
        fun fromWire(value: String?): ShelfSortOrder =
            entries.firstOrNull {
                it.wireId.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: RECENT
    }
}

data class CorpusDescriptor(
    val id: String,
    val label: String,
    val subtitle: String,
    val assetName: String
)

val BUILT_IN_CORPUS: List<CorpusDescriptor> = listOf(
    CorpusDescriptor(
        id = "corpus-01-latin-ext",
        label = "Corpus I: Latin-Ext & SVG",
        subtitle = "Cyrillic/Latin-Ext, SVG & Code",
        assetName = "01-literary-latin-ext.epub"
    ),
    CorpusDescriptor(
        id = "corpus-02-stress",
        label = "Corpus II: Long Chapter & Table",
        subtitle = "Pagination & Table Stress Test",
        assetName = "02-stress-long-chapter.epub"
    ),
    CorpusDescriptor(
        id = "corpus-03-multiscript",
        label = "Corpus III: RTL · CJK · Ruby",
        subtitle = "Arabic RTL, Japanese Ruby & CJK",
        assetName = "03-rtl-cjk-ruby.epub"
    )
)

