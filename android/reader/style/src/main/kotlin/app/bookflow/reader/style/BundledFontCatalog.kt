package app.bookflow.reader.style

import android.content.Context
import app.bookflow.core.model.BundledFontFaceFile
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.ReaderSettings
import org.json.JSONArray
import org.json.JSONObject

data class LegacyFontMigrationResult(
    val sourceFontName: String,
    val resolvedFontId: String,
    val resolvedFamilyName: String,
    val isEpubDefault: Boolean,
    val exactMatch: Boolean,
    val fallbackCategory: String
)

object BundledFontCatalog {

    val bundledFamilies: List<BundledFontFamily> = listOf(
        BundledFontFamily(
            id = "literata",
            familyName = "Literata",
            category = "serif",
            cssStack = "'Literata', 'Noto Serif', Georgia, 'Noto Serif CJK SC', 'Noto Serif CJK JP', serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/literata-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/literata@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("literata-latin-wght-normal.woff2", "latin", 400, "normal", 52496, ""),
                BundledFontFaceFile("literata-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 42656, ""),
                BundledFontFaceFile("literata-latin-wght-italic.woff2", "latin", 400, "italic", 53728, ""),
                BundledFontFaceFile("literata-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 43256, "")
            )
        ),
        BundledFontFamily(
            id = "source-serif-4",
            familyName = "Source Serif 4",
            category = "serif",
            cssStack = "'Source Serif 4', 'Noto Serif', Georgia, 'Noto Serif CJK SC', 'Noto Serif CJK JP', serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/source-serif-4-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/source-serif-4@5.3.2",
            woff2Files = listOf(
                BundledFontFaceFile("source-serif-4-latin-wght-normal.woff2", "latin", 400, "normal", 50936, ""),
                BundledFontFaceFile("source-serif-4-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 42212, ""),
                BundledFontFaceFile("source-serif-4-latin-wght-italic.woff2", "latin", 400, "italic", 51576, ""),
                BundledFontFaceFile("source-serif-4-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 44420, "")
            )
        ),
        BundledFontFamily(
            id = "eb-garamond",
            familyName = "EB Garamond",
            category = "serif",
            cssStack = "'EB Garamond', 'Noto Serif', Georgia, 'Noto Serif CJK SC', 'Noto Serif CJK JP', serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/eb-garamond-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/eb-garamond@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("eb-garamond-latin-wght-normal.woff2", "latin", 400, "normal", 44336, ""),
                BundledFontFaceFile("eb-garamond-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 113928, ""),
                BundledFontFaceFile("eb-garamond-latin-wght-italic.woff2", "latin", 400, "italic", 47940, ""),
                BundledFontFaceFile("eb-garamond-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 88576, "")
            )
        ),
        BundledFontFamily(
            id = "lora",
            familyName = "Lora",
            category = "serif",
            cssStack = "'Lora', 'Noto Serif', Georgia, 'Noto Serif CJK SC', 'Noto Serif CJK JP', serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/lora-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/lora@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("lora-latin-wght-normal.woff2", "latin", 400, "normal", 37788, ""),
                BundledFontFaceFile("lora-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 20088, ""),
                BundledFontFaceFile("lora-latin-wght-italic.woff2", "latin", 400, "italic", 40772, ""),
                BundledFontFaceFile("lora-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 21128, "")
            )
        ),
        BundledFontFamily(
            id = "inter",
            familyName = "Inter",
            category = "sans",
            cssStack = "'Inter', 'Roboto', 'Noto Sans', 'Noto Sans CJK SC', 'Noto Sans CJK JP', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/inter-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/inter@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("inter-latin-wght-normal.woff2", "latin", 400, "normal", 48256, ""),
                BundledFontFaceFile("inter-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 85068, ""),
                BundledFontFaceFile("inter-latin-wght-italic.woff2", "latin", 400, "italic", 51832, ""),
                BundledFontFaceFile("inter-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 91900, "")
            )
        ),
        BundledFontFamily(
            id = "noto-sans",
            familyName = "Noto Sans",
            category = "sans",
            cssStack = "'Noto Sans', 'Roboto', 'Noto Sans CJK SC', 'Noto Sans CJK JP', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/noto-sans-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/noto-sans@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("noto-sans-latin-wght-normal.woff2", "latin", 400, "normal", 35820, ""),
                BundledFontFaceFile("noto-sans-latin-wght-italic.woff2", "latin", 400, "italic", 39520, "")
            )
        ),
        BundledFontFamily(
            id = "roboto",
            familyName = "Roboto",
            category = "sans",
            cssStack = "'Roboto', 'Noto Sans', 'Noto Sans CJK SC', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/roboto-OFL-1.1.txt",
            sourcePackage = "@fontsource/roboto@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("roboto-latin-400-normal.woff2", "latin", 400, "normal", 21884, ""),
                BundledFontFaceFile("roboto-latin-ext-400-normal.woff2", "latin-ext", 400, "normal", 15040, ""),
                BundledFontFaceFile("roboto-latin-400-italic.woff2", "latin", 400, "italic", 23672, ""),
                BundledFontFaceFile("roboto-latin-ext-400-italic.woff2", "latin-ext", 400, "italic", 16068, ""),
                BundledFontFaceFile("roboto-latin-500-normal.woff2", "latin", 500, "normal", 22200, ""),
                BundledFontFaceFile("roboto-latin-ext-500-normal.woff2", "latin-ext", 500, "normal", 15160, ""),
                BundledFontFaceFile("roboto-latin-700-normal.woff2", "latin", 700, "normal", 22240, ""),
                BundledFontFaceFile("roboto-latin-ext-700-normal.woff2", "latin-ext", 700, "normal", 15196, ""),
                BundledFontFaceFile("roboto-latin-700-italic.woff2", "latin", 700, "italic", 23988, ""),
                BundledFontFaceFile("roboto-latin-ext-700-italic.woff2", "latin-ext", 700, "italic", 16384, "")
            )
        ),
        BundledFontFamily(
            id = "atkinson-hyperlegible",
            familyName = "Atkinson Hyperlegible",
            category = "sans",
            cssStack = "'Atkinson Hyperlegible', 'Roboto', 'Noto Sans', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/atkinson-hyperlegible-OFL-1.1.txt",
            sourcePackage = "@fontsource/atkinson-hyperlegible@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("atkinson-hyperlegible-latin-400-normal.woff2", "latin", 400, "normal", 17208, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-ext-400-normal.woff2", "latin-ext", 400, "normal", 9384, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-400-italic.woff2", "latin", 400, "italic", 18292, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-ext-400-italic.woff2", "latin-ext", 400, "italic", 9796, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-700-normal.woff2", "latin", 700, "normal", 17524, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-ext-700-normal.woff2", "latin-ext", 700, "normal", 9372, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-700-italic.woff2", "latin", 700, "italic", 18484, ""),
                BundledFontFaceFile("atkinson-hyperlegible-latin-ext-700-italic.woff2", "latin-ext", 700, "italic", 9920, "")
            )
        ),
        BundledFontFamily(
            id = "nunito",
            familyName = "Nunito",
            category = "rounded",
            cssStack = "'Nunito', 'Roboto', 'Noto Sans', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/nunito-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/nunito@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("nunito-latin-wght-normal.woff2", "latin", 400, "normal", 39128, ""),
                BundledFontFaceFile("nunito-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 35588, ""),
                BundledFontFaceFile("nunito-latin-wght-italic.woff2", "latin", 400, "italic", 41760, ""),
                BundledFontFaceFile("nunito-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 39072, "")
            )
        ),
        BundledFontFamily(
            id = "jetbrains-mono",
            familyName = "JetBrains Mono",
            category = "mono",
            cssStack = "'JetBrains Mono', monospace",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/jetbrains-mono-OFL-1.1.txt",
            sourcePackage = "@fontsource-variable/jetbrains-mono@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("jetbrains-mono-latin-wght-normal.woff2", "latin", 400, "normal", 40404, ""),
                BundledFontFaceFile("jetbrains-mono-latin-ext-wght-normal.woff2", "latin-ext", 400, "normal", 15196, ""),
                BundledFontFaceFile("jetbrains-mono-latin-wght-italic.woff2", "latin", 400, "italic", 42964, ""),
                BundledFontFaceFile("jetbrains-mono-latin-ext-wght-italic.woff2", "latin-ext", 400, "italic", 16520, "")
            )
        ),
        BundledFontFamily(
            id = "opendyslexic",
            familyName = "OpenDyslexic",
            category = "dyslexia",
            cssStack = "'OpenDyslexic', 'Atkinson Hyperlegible', sans-serif",
            licenseId = "OFL-1.1",
            licenseAssetPath = "licenses/fonts/opendyslexic-OFL-1.1.txt",
            sourcePackage = "@fontsource/opendyslexic@5.3.1",
            woff2Files = listOf(
                BundledFontFaceFile("opendyslexic-latin-400-normal.woff2", "latin", 400, "normal", 115280, ""),
                BundledFontFaceFile("opendyslexic-latin-700-normal.woff2", "latin", 700, "normal", 120356, "")
            )
        )
    )

    private val byId = bundledFamilies.associateBy { it.id.lowercase() }
    private val byName = bundledFamilies.associateBy { it.familyName.lowercase() }

    /**
     * Explicit 1:1 migration map from all 27 v1.6.0 CURATED_READING_FONTS (+ System/Mono aliases)
     * preserving typography category: sans -> sans, serif -> serif, rounded -> rounded, mono -> mono.
     */
    private val legacyFontMap: Map<String, Pair<String, String>> = mapOf(
        // A. Sans-serif (12)
        "helvetica" to ("inter" to "sans"),
        "inter" to ("inter" to "sans"),
        "roboto" to ("roboto" to "sans"),
        "noto sans" to ("noto-sans" to "sans"),
        "open sans" to ("noto-sans" to "sans"),
        "lato" to ("inter" to "sans"),
        "source sans 3" to ("noto-sans" to "sans"),
        "nunito sans" to ("noto-sans" to "sans"),
        "atkinson hyperlegible" to ("atkinson-hyperlegible" to "sans"),
        "ibm plex sans" to ("inter" to "sans"),
        "work sans" to ("inter" to "sans"),
        "manrope" to ("inter" to "sans"),
        // B. Serif (10)
        "literata" to ("literata" to "serif"),
        "source serif 4" to ("source-serif-4" to "serif"),
        "lora" to ("lora" to "serif"),
        "merriweather" to ("source-serif-4" to "serif"),
        "noto serif" to ("source-serif-4" to "serif"),
        "libre baskerville" to ("eb-garamond" to "serif"),
        "crimson pro" to ("eb-garamond" to "serif"),
        "charter" to ("source-serif-4" to "serif"),
        "bitter" to ("literata" to "serif"),
        "eb garamond" to ("eb-garamond" to "serif"),
        // C. Rounded (5)
        "nunito" to ("nunito" to "rounded"),
        "quicksand" to ("nunito" to "rounded"),
        "rubik" to ("nunito" to "rounded"),
        "varela round" to ("nunito" to "rounded"),
        "comfortaa" to ("nunito" to "rounded"),
        // D. Monospace & Dyslexia aliases
        "monospace" to ("jetbrains-mono" to "mono"),
        "jetbrains mono" to ("jetbrains-mono" to "mono"),
        "fira code" to ("jetbrains-mono" to "mono"),
        "opendyslexic" to ("opendyslexic" to "dyslexia")
    )

    fun findByIdOrName(idOrName: String?): BundledFontFamily? {
        val key = idOrName?.trim()?.lowercase().orEmpty()
        return byId[key] ?: byName[key]
    }

    fun mapLegacyFontChoice(rawFontFamily: String?): LegacyFontMigrationResult {
        val cleaned = rawFontFamily?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned.equals("epub-default", ignoreCase = true)) {
            val defaultSerif = byId.getValue("literata")
            return LegacyFontMigrationResult(
                sourceFontName = cleaned.ifEmpty { "epub-default" },
                resolvedFontId = defaultSerif.id,
                resolvedFamilyName = defaultSerif.familyName,
                isEpubDefault = true,
                exactMatch = true,
                fallbackCategory = "serif"
            )
        }

        val direct = findByIdOrName(cleaned)
        if (direct != null) {
            return LegacyFontMigrationResult(
                sourceFontName = cleaned,
                resolvedFontId = direct.id,
                resolvedFamilyName = direct.familyName,
                isEpubDefault = false,
                exactMatch = true,
                fallbackCategory = direct.category
            )
        }

        val mapped = legacyFontMap[cleaned.lowercase()]
        if (mapped != null) {
            val target = byId.getValue(mapped.first)
            return LegacyFontMigrationResult(
                sourceFontName = cleaned,
                resolvedFontId = target.id,
                resolvedFamilyName = target.familyName,
                isEpubDefault = false,
                exactMatch = target.familyName.equals(cleaned, ignoreCase = true),
                fallbackCategory = target.category
            )
        }

        // Sensible guaranteed non-missing fallback
        val safeFallback = byId.getValue("inter")
        return LegacyFontMigrationResult(
            sourceFontName = cleaned,
            resolvedFontId = safeFallback.id,
            resolvedFamilyName = safeFallback.familyName,
            isEpubDefault = false,
            exactMatch = false,
            fallbackCategory = safeFallback.category
        )
    }

    @Volatile
    private var cachedManifestFamilies: List<BundledFontFamily>? = null
    private val cachedLicenseTexts = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun loadManifestFromAssets(context: Context): List<BundledFontFamily> {
        cachedManifestFamilies?.let { return it }
        return try {
            val jsonText = context.assets.open("licenses/fonts/font-manifest.json")
                .bufferedReader()
                .use { it.readText() }
            parseManifestJson(jsonText).also { cachedManifestFamilies = it }
        } catch (_: Throwable) {
            bundledFamilies
        }
    }

    fun readLicenseText(context: Context, family: BundledFontFamily): String {
        cachedLicenseTexts[family.licenseAssetPath]?.let { return it }
        return try {
            context.assets.open(family.licenseAssetPath).bufferedReader().use { it.readText() }.also {
                cachedLicenseTexts[family.licenseAssetPath] = it
            }
        } catch (_: Throwable) {
            "SIL Open Font License 1.1 (${family.familyName})"
        }
    }

    fun parseManifestJson(jsonText: String): List<BundledFontFamily> {
        val root = JSONObject(jsonText)
        val familiesArr: JSONArray = root.getJSONArray("families")
        val list = mutableListOf<BundledFontFamily>()
        for (i in 0 until familiesArr.length()) {
            val obj = familiesArr.getJSONObject(i)
            val id = obj.getString("id")
            val preset = byId[id]
            val filesArr = obj.getJSONArray("files")
            val files = mutableListOf<BundledFontFaceFile>()
            for (j in 0 until filesArr.length()) {
                val f = filesArr.getJSONObject(j)
                files.add(
                    BundledFontFaceFile(
                        fileName = f.getString("file"),
                        subset = f.getString("subset"),
                        weight = f.getInt("weight"),
                        style = f.getString("style"),
                        bytes = f.getInt("bytes"),
                        sha256 = f.getString("sha256")
                    )
                )
            }
            list.add(
                BundledFontFamily(
                    id = id,
                    familyName = obj.getString("family"),
                    category = obj.getString("category"),
                    cssStack = preset?.cssStack ?: "'${obj.getString("family")}', serif",
                    licenseId = obj.getString("license"),
                    licenseAssetPath = obj.getString("licenseFile"),
                    sourcePackage = obj.getString("sourcePackage"),
                    woff2Files = files
                )
            )
        }
        return list
    }
}

object ReaderStyleEngine {

    @Volatile
    private var cachedDefaultFontFaceCss: String? = null

    /**
     * Generates @font-face declarations referencing only the virtual origin `/_app/fonts/...`
     * so offline WOFF2 typography never triggers any external network request.
     */
    fun buildFontFaceCss(families: List<BundledFontFamily> = BundledFontCatalog.bundledFamilies): String {
        if (families === BundledFontCatalog.bundledFamilies) {
            cachedDefaultFontFaceCss?.let { return it }
        }
        val sb = StringBuilder()
        for (family in families) {
            for (face in family.woff2Files) {
                val weightRange = if (face.fileName.contains("-wght-")) "100 900" else face.weight.toString()
                val unicodeRange = if (face.subset == "latin-ext") {
                    "U+0100-02BA, U+02BD-02C5, U+02C7-02CC, U+02D8-02DD, U+02DF, U+02E5-02FF, U+0300-036F, U+1E00-1EFF, U+2020, U+20A0-20AB, U+20AD-20C0, U+2113, U+2C60-2C7F, U+A720-A7FF"
                } else {
                    "U+0000-00FF, U+0131, U+0152-0153, U+02BB-02BC, U+02C6, U+02DA, U+02DC, U+0304, U+0308, U+0329, U+2000-206F, U+20AC, U+2122, U+2191, U+2193, U+2212, U+FEFF, U+FFFD"
                }
                sb.append("@font-face { ")
                sb.append("font-family: '").append(family.familyName).append("'; ")
                sb.append("font-style: ").append(face.style).append("; ")
                sb.append("font-weight: ").append(weightRange).append("; ")
                sb.append("font-display: block; ")
                sb.append("src: url('/_app/fonts/").append(face.fileName).append("') format('woff2'); ")
                if (family.woff2Files.any { it.subset == "latin-ext" }) {
                    sb.append("unicode-range: ").append(unicodeRange).append("; ")
                }
                sb.append("}\n")
            }
        }
        return sb.toString().also {
            if (families === BundledFontCatalog.bundledFamilies) {
                cachedDefaultFontFaceCss = it
            }
        }
    }

    fun buildApplyStylePayload(
        settings: ReaderSettings,
        styleVersion: Int,
        targetPage: Int? = null,
        scrollToEnd: Boolean = false
    ): JSONObject {
        val isEpubDefault = settings.fontId.equals("epub-default", ignoreCase = true)
        val font = BundledFontCatalog.findByIdOrName(settings.fontId)
            ?: BundledFontCatalog.bundledFamilies.first()
        val resolvedFontCss = settings.customFontFamilyCss?.takeIf { it.isNotBlank() } ?: font.cssStack
        val payload = JSONObject()
        payload.put("styleVersion", styleVersion)
        payload.put("mode", settings.paginationMode.wireName)
        payload.put("animationSpeedMs", settings.animationSpeedMs.coerceIn(150, 1200))
        payload.put("isEpubDefault", isEpubDefault)
        payload.put("usePublisherStyles", settings.usePublisherStyles)
        payload.put("preservePublisherTypography", settings.preservePublisherTypography)
        payload.put("systemFontScale", settings.systemFontScale.coerceIn(0.75f, 1.35f).toDouble())
        payload.put("fontFamilyCss", resolvedFontCss)
        payload.put("customFontsCss", settings.customFontsCss)
        payload.put("fontRoleOverridesJson", settings.fontRoleOverridesJson)
        payload.put("fontSizePx", settings.fontSizePx)
        payload.put("fontScale", settings.fontScale.toDouble())
        payload.put("fontWeight", settings.fontWeight)
        payload.put("fontItalic", settings.fontItalic)
        payload.put("fontUnderline", settings.fontUnderline)
        payload.put("textShadow", settings.textShadow)
        payload.put("fontSmoothing", settings.fontSmoothing)
        payload.put("fontLigatures", settings.fontLigatures)
        payload.put("lineHeight", settings.lineHeight.toDouble())
        payload.put("paragraphSpacingEm", settings.paragraphSpacingEm.toDouble())
        payload.put("letterSpacingEm", settings.letterSpacingEm.toDouble())
        payload.put("wordSpacingEm", settings.wordSpacingEm.coerceIn(-0.05f, 0.6f).toDouble())
        payload.put("condensePercent", app.bookflow.core.model.normalizeCondensePercent(settings.condensePercent))
        payload.put("panelScalePercent", app.bookflow.core.model.normalizePanelScalePercent(settings.panelScalePercent))
        payload.put("hangingPunctuation", settings.hangingPunctuation)
        payload.put("dropCapMode", app.bookflow.core.model.normalizeDropCapMode(settings.dropCapMode))
        fun scaleMargin(rawPx: Int): Int =
            app.bookflow.core.model.scaleMarginPx(rawPx, settings.fontScale, settings.scaleMarginsWithFont)
        payload.put("marginHorizontalPx", scaleMargin(settings.marginHorizontalPx))
        payload.put("marginVerticalPx", scaleMargin(settings.marginVerticalPx))
        payload.put("marginLeftPx", scaleMargin(settings.marginLeftPx ?: settings.marginHorizontalPx))
        payload.put("marginRightPx", scaleMargin(settings.marginRightPx ?: settings.marginHorizontalPx))
        payload.put("marginTopPx", scaleMargin(settings.marginTopPx ?: settings.marginVerticalPx))
        payload.put("marginBottomPx", scaleMargin(settings.marginBottomPx ?: settings.marginVerticalPx))
        payload.put("textAlign", settings.textAlign)
        payload.put("backgroundColor", settings.customBgHex ?: settings.themeMode.backgroundHex)
        payload.put("textColor", settings.customTextHex ?: settings.themeMode.textHex)
        payload.put("linkColor", settings.customLinkHex ?: settings.themeMode.linkHex)
        payload.put("isDarkTheme", settings.isDarkTheme)
        payload.put("overridePublisherColors", settings.overridePublisherColors)
        payload.put("hyphenation", settings.hyphenation)
        payload.put("indentFirstLineEm", settings.indentFirstLineEm.coerceIn(0f, 3f).toDouble())
        payload.put("trimBlankLines", settings.trimBlankLines)
        payload.put("twoColumnOnWide", settings.twoColumnOnWide)
        payload.put("bionicReading", settings.bionicReading)
        payload.put("highlightFirstWord", settings.highlightFirstWord)
        payload.put("invertImageInDarkMode", settings.invertImageInDarkMode)
        payload.put("transparentImageBackground", settings.transparentImageBackground)
        payload.put("imageRenderMode", settings.imageRenderMode.wireId)
        payload.put("imageWhiteDimPercent", settings.imageWhiteDimPercent.coerceIn(0, 60))
        payload.put("hasBackgroundTexture", settings.hasBackgroundTexture)
        payload.put("annotationsJson", settings.annotationsJson)
        payload.put("glossaryJson", settings.glossaryJson)
        payload.put("paragraphEditsJson", settings.paragraphEditsJson)
        if (targetPage != null) {
            payload.put("targetPage", targetPage)
        }
        if (scrollToEnd) {
            payload.put("scrollToEnd", true)
        }
        return payload
    }
}
