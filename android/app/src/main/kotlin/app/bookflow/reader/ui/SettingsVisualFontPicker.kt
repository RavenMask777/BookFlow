package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.epub.EpubFontRole
import app.bookflow.core.epub.EpubFontRoleParser
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.FontRoleAction
import app.bookflow.reader.data.FontRoleMappingRecord
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveFontFamilyCssForId
import app.bookflow.reader.style.ReaderStyleEngine
import app.bookflow.reader.webview.FontPreviewSample
import org.json.JSONObject

private val CURATED_PICKER_ORDER = listOf(
    "atkinson-hyperlegible",
    "eb-garamond",
    "lora",
    "inter"
)

private fun plainDescriptionForFontId(fontId: String, category: String): String =
    when (fontId.lowercase()) {
        "atkinson-hyperlegible" -> "Easier to read"
        "eb-garamond" -> "Classic novel"
        "lora" -> "Soft and bookish"
        "inter" -> "Clean and modern"
        "literata" -> "Crisp book serif"
        "source-serif-4" -> "Balanced classic"
        "noto-sans" -> "Simple and neutral"
        "roboto" -> "Familiar everyday"
        "nunito" -> "Rounded and friendly"
        "jetbrains-mono" -> "Even-spaced code"
        "opendyslexic" -> "Dyslexia friendly"
        else -> when (category.lowercase()) {
            "serif" -> "Classic serif"
            "sans" -> "Clean sans"
            "rounded" -> "Rounded style"
            "mono" -> "Even-spaced code"
            "dyslexia" -> "Dyslexia friendly"
            else -> "Reading font"
        }
    }

private data class FontPickerTargetRole(
    val familyKey: String,
    val displayName: String,
    val originalFontName: String,
    val originalFontCss: String,
    val sampleText: String,
    val isFallbackGlobalStoryRole: Boolean = false
)

@Composable
internal fun FontSizeWheelPickerRow(
    fontSizePx: Int,
    palette: ResolvedUiPalette,
    onSelectFontSize: (Int) -> Unit
) {
    val sizes = remember { (10..36).toList() }
    val listState = rememberLazyListState()

    LaunchedEffect(fontSizePx) {
        val idx = (fontSizePx - 10).coerceIn(0, sizes.lastIndex)
        listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Font Size", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallStepButton("-", palette = palette) { onSelectFontSize(fontSizePx - 1) }
                Text(
                    "$fontSizePx px",
                    color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.width(52.dp)
                )
                SmallStepButton("+", palette = palette) { onSelectFontSize(fontSizePx + 1) }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            color = palette.surfaceInput,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(sizes, key = { it }) { sz ->
                    val selected = sz == fontSizePx
                    Surface(
                        onClick = { onSelectFontSize(sz) },
                        color = if (selected) palette.primary else Color.Transparent,
                        shape = RoundedCornerShape(7.dp),
                        border = if (selected) BorderStroke(1.dp, palette.primaryBorder) else null
                    ) {
                        Text(
                            text = "$sz",
                            color = if (selected) palette.onPrimary else palette.textMuted,
                            fontSize = if (selected) 13.sp else 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(34.dp).padding(vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Redesigned two-screen font experience following BookFlow_Font_Design.md:
 * - Screen 1 ("Fonts in this book"): Keep the book's layout switch (on by default), plain-English
 *   cards for Story text, Chapter titles, and Chapter numbers, collapsible Other text, no CSS
 *   selectors or class names, and "Use all original fonts".
 * - Screen 2 (Choose a font): Single preview WebView with Original / New font toggle, plain font
 *   descriptions, preview-only selection until "Use this font", Back discards unsaved changes.
 *
 * Strictly presentation-only: never alters `buildFontRoleOverridesJson`, `followEpubCss` when
 * swapping fonts, or per-book persistence keyed by `fileSha256`.
 */
@Composable
internal fun FontFamilyPickerPanel(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    bookKey: String,
    bookFontInventory: EpubBookFontInventory?,
    customFontsCss: String,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val previewStylePayload = remember(
        prefs.fontId, prefs.fontSizePx, prefs.fontScale, prefs.fontWeight,
        prefs.fontItalic, prefs.fontUnderline, prefs.textShadow, prefs.fontSmoothing,
        prefs.letterSpacingEm, prefs.condensePercent, prefs.lineHeight,
        prefs.themePresetId, prefs.customBgHex, prefs.customTextHex,
        prefs.customLinkHex, prefs.customFonts, customFontsCss
    ) {
        ReaderStyleEngine.buildApplyStylePayload(
            settings = prefs.toEngineSettings(customFontsCss = customFontsCss),
            styleVersion = 0
        )
    }

    var activeRoleTarget by remember(bookKey) { mutableStateOf<FontPickerTargetRole?>(null) }
    var showOtherRoles by remember(bookKey) { mutableStateOf(false) }

    val target = activeRoleTarget
    if (target != null) {
        ChooseFontSubScreen(
            target = target,
            prefs = prefs,
            fontManifest = fontManifest,
            bookKey = bookKey,
            bookFontInventory = bookFontInventory,
            previewStylePayload = previewStylePayload,
            archive = archive,
            palette = palette,
            onBack = { activeRoleTarget = null },
            onSaveFontSelection = { chosenFontId ->
                val nextPrefs = if (target.isFallbackGlobalStoryRole || bookKey.isBlank()) {
                    // Do not flip followEpubCss; only change the font family.
                    prefs.copy(fontId = chosenFontId ?: "epub-default")
                } else {
                    val record = if (chosenFontId == null) {
                        FontRoleMappingRecord(target.familyKey, FontRoleAction.KEEP)
                    } else {
                        FontRoleMappingRecord(target.familyKey, FontRoleAction.REPLACE, chosenFontId)
                    }
                    prefs.withFontRoleMapping(bookKey, record)
                }
                onUpdatePrefs(nextPrefs, true, 0L)
                activeRoleTarget = null
            },
            onImportCustomFontClick = onImportCustomFontClick,
            onDeleteCustomFont = onDeleteCustomFont,
            onOpenFontLicenses = onOpenFontLicenses
        )
        return
    }

    val savedMappings = prefs.fontRoleMappingsForBook(bookKey)
    val mappingsByKey = savedMappings.associateBy { it.familyKey }
    val roles = bookFontInventory?.roles.orEmpty()
    val nonDecorativeRoles = roles.filterNot { it.isDecorative }
    val hasDecorativeRoles = roles.any { it.isDecorative }

    val primaryRoles = nonDecorativeRoles.filter { EpubFontRoleParser.isPrimaryFontRole(it) }
    val otherRoles = nonDecorativeRoles.filterNot { EpubFontRoleParser.isPrimaryFontRole(it) }

    val fallbackSample = remember(nonDecorativeRoles, bookFontInventory) {
        nonDecorativeRoles.firstOrNull { it.isBodyRole }?.sampleText
            ?: nonDecorativeRoles.firstOrNull()?.sampleText
            ?: "Reader preview"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceInput)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Fonts in this book",
                color = palette.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Keep the original, or pick your own",
                color = palette.textMuted,
                fontSize = 12.sp
            )
        }

        // Control 1: Keep the book's layout (only switch that changes layout)
        Surface(
            color = palette.surfaceCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Keep the book's layout",
                        color = palette.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Spacing and alignment stay as published",
                        color = palette.textMuted,
                        fontSize = 11.5.sp
                    )
                }
                Surface(
                    onClick = { onUpdatePrefs(prefs.copy(followEpubCss = !prefs.followEpubCss), true, 0L) },
                    color = if (prefs.followEpubCss) palette.primary else palette.surfaceInput,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (prefs.followEpubCss) palette.primary else palette.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = "Keep the book's layout"
                            selected = prefs.followEpubCss
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (prefs.followEpubCss) "On" else "Off",
                            color = if (prefs.followEpubCss) palette.onPrimary else palette.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Role Cards
        if (nonDecorativeRoles.isEmpty()) {
            // Book has no declared CSS font roles (e.g. converted TXT/FB2 or unstyled EPUB).
            val chosenFontId = prefs.fontId.takeUnless { it.equals("epub-default", ignoreCase = true) }
            val chosenName = chosenFontId?.let { id ->
                prefs.customFonts.firstOrNull { it.id == id }?.name
                    ?: fontManifest.firstOrNull { it.id.equals(id, ignoreCase = true) }?.familyName
            }
            val effectiveCss = chosenFontId?.let {
                resolveFontFamilyCssForId(it, prefs.customFonts, fontManifest)
            } ?: bookFontInventory?.bodyFontFamilyCss.orEmpty().ifBlank { "serif" }

            BookFontRoleCard(
                displayName = "Story text",
                originalFontName = bookFontInventory?.bodyFamilyName ?: "Publisher default",
                sampleText = fallbackSample,
                sampleFontCss = effectiveCss,
                isUsingOriginal = chosenFontId == null,
                changeButtonLabel = chosenName ?: "Change",
                prefs = prefs,
                previewStylePayload = previewStylePayload,
                bookFontInventory = bookFontInventory,
                archive = archive,
                palette = palette,
                onSelectOriginal = {
                    onUpdatePrefs(prefs.copy(fontId = "epub-default"), true, 0L)
                },
                onClickChange = {
                    activeRoleTarget = FontPickerTargetRole(
                        familyKey = "__global_story__",
                        displayName = "Story text",
                        originalFontName = bookFontInventory?.bodyFamilyName ?: "Publisher default",
                        originalFontCss = bookFontInventory?.bodyFontFamilyCss.orEmpty().ifBlank { "serif" },
                        sampleText = fallbackSample,
                        isFallbackGlobalStoryRole = true
                    )
                }
            )
        } else {
            val cardsToShow = primaryRoles.ifEmpty { nonDecorativeRoles.take(3) }
            val hiddenRoles = if (primaryRoles.isEmpty()) nonDecorativeRoles.drop(3) else otherRoles

            cardsToShow.forEach { role ->
                val targetItem = role.toPickerTarget()
                val mapping = mappingsByKey[role.familyKey]
                val action = mapping?.action ?: FontRoleAction.KEEP
                val repId = mapping?.replacementFontId
                val repLabel = resolveFontDisplayName(repId, prefs, fontManifest)
                val effectiveCss = resolveEffectiveRoleCss(role, action, repId, prefs, fontManifest, bookFontInventory)

                BookFontRoleCard(
                    displayName = targetItem.displayName,
                    originalFontName = targetItem.originalFontName,
                    sampleText = targetItem.sampleText,
                    sampleFontCss = effectiveCss,
                    isUsingOriginal = action == FontRoleAction.KEEP,
                    changeButtonLabel = if (action == FontRoleAction.REPLACE && repLabel != null) repLabel else "Change",
                    prefs = prefs,
                    previewStylePayload = previewStylePayload,
                    bookFontInventory = bookFontInventory,
                    archive = archive,
                    palette = palette,
                    onSelectOriginal = {
                        onUpdatePrefs(
                            prefs.withFontRoleMapping(bookKey, FontRoleMappingRecord(role.familyKey, FontRoleAction.KEEP)),
                            true,
                            0L
                        )
                    },
                    onClickChange = { activeRoleTarget = targetItem }
                )
            }

            if (hiddenRoles.isNotEmpty()) {
                Surface(
                    onClick = { showOtherRoles = !showOtherRoles },
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Other text (${hiddenRoles.size})",
                            color = palette.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (showOtherRoles) "Hide" else "Show ›",
                            color = palette.textMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (showOtherRoles) {
                    hiddenRoles.forEach { role ->
                        val targetItem = role.toPickerTarget()
                        val mapping = mappingsByKey[role.familyKey]
                        val action = mapping?.action ?: FontRoleAction.KEEP
                        val repId = mapping?.replacementFontId
                        val repLabel = resolveFontDisplayName(repId, prefs, fontManifest)
                        val effectiveCss = resolveEffectiveRoleCss(role, action, repId, prefs, fontManifest, bookFontInventory)

                        BookFontRoleCard(
                            displayName = targetItem.displayName,
                            originalFontName = targetItem.originalFontName,
                            sampleText = targetItem.sampleText,
                            sampleFontCss = effectiveCss,
                            isUsingOriginal = action == FontRoleAction.KEEP,
                            changeButtonLabel = if (action == FontRoleAction.REPLACE && repLabel != null) repLabel else "Change",
                            prefs = prefs,
                            previewStylePayload = previewStylePayload,
                            bookFontInventory = bookFontInventory,
                            archive = archive,
                            palette = palette,
                            onSelectOriginal = {
                                onUpdatePrefs(
                                    prefs.withFontRoleMapping(bookKey, FontRoleMappingRecord(role.familyKey, FontRoleAction.KEEP)),
                                    true,
                                    0L
                                )
                            },
                            onClickChange = { activeRoleTarget = targetItem }
                        )
                    }
                }
            }
        }

        if (hasDecorativeRoles) {
            Text(
                text = "Decorative symbols always stay as published.",
                color = palette.textMuted,
                fontSize = 11.5.sp
            )
        }

        // Reset ONLY this book's fonts (keeps size, colors, and spacing untouched)
        OutlinedButton(
            onClick = {
                val cleared = if (nonDecorativeRoles.isEmpty()) {
                    prefs.copy(fontId = "epub-default")
                } else {
                    prefs.clearFontRoleMappingsForBook(bookKey)
                }
                onUpdatePrefs(cleared, true, 0L)
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = "Use all original fonts",
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BookFontRoleCard(
    displayName: String,
    originalFontName: String,
    sampleText: String,
    sampleFontCss: String,
    isUsingOriginal: Boolean,
    changeButtonLabel: String,
    prefs: AppReaderPrefs,
    previewStylePayload: JSONObject,
    bookFontInventory: EpubBookFontInventory?,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    onSelectOriginal: () -> Unit,
    onClickChange: () -> Unit
) {
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (!isUsingOriginal) palette.primaryBorder else palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayName,
                    color = palette.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Original: $originalFontName",
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = Color(parseHexColorInt(prefs.effectiveBgHex())),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                FontPreviewWebView(
                    stylePayload = previewStylePayload,
                    samples = remember(sampleText, sampleFontCss) {
                        listOf(FontPreviewSample(sampleText, sampleFontCss))
                    },
                    publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                    publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                    archive = archive,
                    paddingHorizontalPx = 12,
                    paddingVerticalPx = 10,
                    maxLines = 2,
                    fontSizeOverridePx = 15f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onSelectOriginal,
                    color = if (isUsingOriginal) palette.primary else palette.surfaceInput,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isUsingOriginal) palette.primary else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { selected = isUsingOriginal }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "Original",
                            color = if (isUsingOriginal) palette.onPrimary else palette.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onClickChange,
                    color = if (!isUsingOriginal) palette.primary else palette.surfaceInput,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (!isUsingOriginal) palette.primary else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { selected = !isUsingOriginal }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = changeButtonLabel,
                            color = if (!isUsingOriginal) palette.onPrimary else palette.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChooseFontSubScreen(
    target: FontPickerTargetRole,
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    bookKey: String,
    bookFontInventory: EpubBookFontInventory?,
    previewStylePayload: JSONObject,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    onBack: () -> Unit,
    onSaveFontSelection: (String?) -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit
) {
    val savedReplacementId = remember(target.familyKey, bookKey, prefs.bookFontRoleMappings, prefs.fontId) {
        if (target.isFallbackGlobalStoryRole) {
            prefs.fontId.takeUnless { it.equals("epub-default", ignoreCase = true) }
        } else {
            prefs.fontRoleMappingsForBook(bookKey)
                .firstOrNull { it.familyKey == target.familyKey && it.action == FontRoleAction.REPLACE }
                ?.replacementFontId
        }
    }

    var draftFontId by remember(target.familyKey, savedReplacementId) { mutableStateOf(savedReplacementId) }
    var showOriginalPreview by remember(target.familyKey) { mutableStateOf(savedReplacementId == null) }
    var showMoreFonts by remember(target.familyKey) { mutableStateOf(false) }

    val previewCss = remember(draftFontId, showOriginalPreview, target.originalFontCss, prefs.customFonts, fontManifest) {
        val currentDraftId = draftFontId
        if (showOriginalPreview || currentDraftId == null) {
            target.originalFontCss
        } else {
            resolveFontFamilyCssForId(currentDraftId, prefs.customFonts, fontManifest) ?: target.originalFontCss
        }
    }

    val curatedFonts = remember(fontManifest) {
        val byId = fontManifest.associateBy { it.id.lowercase() }
        CURATED_PICKER_ORDER.mapNotNull { byId[it] }
    }
    val extraFonts = remember(fontManifest) {
        val curatedSet = CURATED_PICKER_ORDER.toSet()
        fontManifest.filterNot { it.id.lowercase() in curatedSet }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceInput)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Back navigation (discards unsaved draft)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onBack)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BfBackIcon(tint = palette.textMuted, size = 16.dp)
            Text(
                text = "Fonts in this book",
                color = palette.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Text(
            text = target.displayName,
            color = palette.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        // Single preview card with Original / New font toggle
        Surface(
            color = palette.surfaceCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showOriginalPreview = true },
                        color = if (showOriginalPreview) palette.primary else palette.surfaceInput,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (showOriginalPreview) palette.primary else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = showOriginalPreview }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Original",
                                color = if (showOriginalPreview) palette.onPrimary else palette.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        onClick = { showOriginalPreview = false },
                        color = if (!showOriginalPreview) palette.primary else palette.surfaceInput,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (!showOriginalPreview) palette.primary else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = !showOriginalPreview }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "New font",
                                color = if (!showOriginalPreview) palette.onPrimary else palette.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    color = Color(parseHexColorInt(prefs.effectiveBgHex())),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FontPreviewWebView(
                        stylePayload = previewStylePayload,
                        samples = remember(target.sampleText, previewCss) {
                            listOf(FontPreviewSample(target.sampleText, previewCss))
                        },
                        publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                        publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                        archive = archive,
                        paddingHorizontalPx = 14,
                        paddingVerticalPx = 12,
                        maxLines = 4,
                        fontSizeOverridePx = 17f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    )
                }
            }
        }

        // The book's own
        FontOptionCard(
            title = "The book's own",
            subtitle = target.originalFontName,
            selected = draftFontId == null,
            palette = palette,
            onClick = {
                draftFontId = null
                showOriginalPreview = true
            }
        )

        // Curated plain-description options
        curatedFonts.forEach { family ->
            FontOptionCard(
                title = plainDescriptionForFontId(family.id, family.category),
                subtitle = family.familyName,
                selected = draftFontId.equals(family.id, ignoreCase = true),
                palette = palette,
                onClick = {
                    draftFontId = family.id
                    showOriginalPreview = false
                }
            )
        }

        // Imported custom fonts
        prefs.customFonts.forEach { cf ->
            FontOptionCard(
                title = "My font",
                subtitle = "${cf.name}, added by you",
                selected = draftFontId == cf.id,
                palette = palette,
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (draftFontId == cf.id) {
                                    draftFontId = null
                                    showOriginalPreview = true
                                }
                                onDeleteCustomFont(cf.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BfTrashIcon(tint = Color(0xFFF87171), size = 15.dp)
                    }
                },
                onClick = {
                    draftFontId = cf.id
                    showOriginalPreview = false
                }
            )
        }

        // More fonts and import
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { showMoreFonts = !showMoreFonts }
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (showMoreFonts) "Fewer fonts" else "More fonts and import ›",
                color = palette.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (showMoreFonts) {
            extraFonts.forEach { family ->
                FontOptionCard(
                    title = plainDescriptionForFontId(family.id, family.category),
                    subtitle = family.familyName,
                    selected = draftFontId.equals(family.id, ignoreCase = true),
                    palette = palette,
                    onClick = {
                        draftFontId = family.id
                        showOriginalPreview = false
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportCustomFontClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    BfUploadIcon(tint = palette.text, size = 15.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import font", color = palette.text, fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = onOpenFontLicenses,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Font licenses", color = palette.textMuted, fontSize = 12.5.sp)
                }
            }
        }

        // Primary Save CTA
        Button(
            onClick = { onSaveFontSelection(draftFontId) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = "Use this font",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FontOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    palette: ResolvedUiPalette,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) palette.primarySoft else palette.surfaceCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) palette.primary else palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    BfCheckIcon(tint = palette.primary, size = 18.dp)
                }
                trailingContent?.invoke()
            }
        }
    }
}

private fun EpubFontRole.toPickerTarget(): FontPickerTargetRole = FontPickerTargetRole(
    familyKey = familyKey,
    displayName = EpubFontRoleParser.displayNameForRole(this),
    originalFontName = familyName,
    originalFontCss = rawFontFamily,
    sampleText = sampleText,
    isFallbackGlobalStoryRole = false
)

private fun resolveFontDisplayName(
    fontId: String?,
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>
): String? {
    if (fontId.isNullOrBlank()) return null
    return prefs.customFonts.firstOrNull { it.id == fontId }?.name
        ?: fontManifest.firstOrNull { it.id.equals(fontId, ignoreCase = true) }?.familyName
        ?: fontId
}

private fun resolveEffectiveRoleCss(
    role: EpubFontRole,
    action: FontRoleAction,
    replacementFontId: String?,
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    bookFontInventory: EpubBookFontInventory?
): String {
    if (role.isDecorative) return role.rawFontFamily
    return when (action) {
        FontRoleAction.KEEP -> role.rawFontFamily
        FontRoleAction.BODY -> resolveFontFamilyCssForId(prefs.fontId, prefs.customFonts, fontManifest)
            ?: bookFontInventory?.bodyFontFamilyCss?.takeIf { it.isNotBlank() }
            ?: role.rawFontFamily
        FontRoleAction.REPLACE -> replacementFontId
            ?.let { resolveFontFamilyCssForId(it, prefs.customFonts, fontManifest) }
            ?: role.rawFontFamily
    }
}
