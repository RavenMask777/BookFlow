package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.FontRoleAction
import app.bookflow.reader.data.FontRoleMappingRecord
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveFontFamilyCssForId
import app.bookflow.reader.style.ReaderStyleEngine
import app.bookflow.reader.webview.FontPreviewSample
import org.json.JSONObject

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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceInput)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
        Surface(
            color = Color(parseHexColorInt(prefs.effectiveBgHex())),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            FontPreviewWebView(
                stylePayload = previewStylePayload,
                samples = remember {
                    listOf(FontPreviewSample("AaBbCc 123 · The quick brown fox jumps over the lazy dog."))
                },
                publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                archive = archive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            )
        }

        BookFontRolesSection(
            prefs = prefs,
            fontManifest = fontManifest,
            bookKey = bookKey,
            bookFontInventory = bookFontInventory,
            previewStylePayload = previewStylePayload,
            archive = archive,
            palette = palette,
            onUpdatePrefs = onUpdatePrefs
        )

        if (prefs.customFonts.isNotEmpty()) {
            Text("Imported Custom Fonts", color = palette.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            prefs.customFonts.forEach { cf ->
                val selected = prefs.fontId == cf.id
                Surface(
                    onClick = { onUpdatePrefs(prefs.copy(fontId = cf.id, followEpubCss = false), true, 0L) },
                    color = if (selected) palette.primarySoft else palette.surfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${cf.name} (Custom)",
                            color = if (selected) palette.primary else palette.text,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (selected) BfCheckIcon(tint = palette.primary, size = 14.dp)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteCustomFont(cf.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                BfTrashIcon(tint = Color(0xFFF87171), size = 13.dp)
                            }
                        }
                    }
                }
            }
        }

        val options = listOf("epub-default" to "EPUB Default (Publisher Font)") +
            fontManifest.map { it.id to "${it.familyName} (${it.category})" }
        options.forEach { (id, label) ->
            val selected = prefs.fontId.equals(id, ignoreCase = true)
            Surface(
                onClick = { onUpdatePrefs(prefs.copy(fontId = id, followEpubCss = false), true, 0L) },
                color = if (selected) palette.primarySoft else palette.surfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = if (selected) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                    if (selected) BfCheckIcon(tint = palette.primary, size = 14.dp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = onImportCustomFontClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier.weight(1f)
            ) {
                BfUploadIcon(tint = palette.onPrimary, size = 14.dp)
                Spacer(modifier = Modifier.width(5.dp))
                Text("Import Font", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenFontLicenses,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.weight(1f)
            ) {
                Text("OFL Licenses", color = palette.textMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun BookFontRolesSection(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    bookKey: String,
    bookFontInventory: EpubBookFontInventory?,
    previewStylePayload: JSONObject,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val roles = bookFontInventory?.roles.orEmpty()
    if (roles.isEmpty() || bookKey.isBlank()) return

    val readingRoles = roles.filterNot { it.isDecorative }
    val orderedRoles = readingRoles + roles.filter { it.isDecorative }
    var expandedRoleKey by remember(bookKey) { mutableStateOf<String?>(null) }
    val pendingRoleMappings = remember(bookKey) { mutableStateMapOf<String, FontRoleMappingRecord>() }
    val savedMappings = prefs.fontRoleMappingsForBook(bookKey)
    val mappingsByKey = savedMappings.associateBy { it.familyKey }

    LaunchedEffect(savedMappings) {
        val staleKeys = pendingRoleMappings.keys.filter { key ->
            val pending = pendingRoleMappings[key]
            val saved = mappingsByKey[key]
            (pending?.action == FontRoleAction.KEEP && saved == null) || pending == saved
        }
        staleKeys.forEach { pendingRoleMappings.remove(it) }
    }

    val hasCustomMappings = savedMappings.isNotEmpty() ||
        pendingRoleMappings.values.any { it.action != FontRoleAction.KEEP }
    val bodyFontCss = resolveFontFamilyCssForId(prefs.fontId, prefs.customFonts, fontManifest)
        ?: bookFontInventory?.bodyFontFamilyCss?.takeIf { it.isNotBlank() }
        ?: readingRoles.firstOrNull { it.isBodyRole }?.rawFontFamily
        ?: readingRoles.firstOrNull()?.rawFontFamily.orEmpty()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Book Font Roles (${orderedRoles.size})", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Map each stylesheet font independently without flattening the rest of the book.",
                color = palette.textMuted,
                fontSize = 9.5.sp
            )
        }
        if (hasCustomMappings) {
            Surface(
                onClick = {
                    expandedRoleKey = null
                    pendingRoleMappings.clear()
                    onUpdatePrefs(prefs.clearFontRoleMappingsForBook(bookKey), true, 0L)
                },
                color = palette.surfaceCard,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Text(
                    "Reset",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    orderedRoles.forEach { role ->
        val isDecorative = role.isDecorative
        val current = if (isDecorative) null else (pendingRoleMappings[role.familyKey] ?: mappingsByKey[role.familyKey])
        val action = if (isDecorative) FontRoleAction.KEEP else (current?.action ?: FontRoleAction.KEEP)
        val repFontId = current?.replacementFontId
        val repLabel = if (action == FontRoleAction.REPLACE && !repFontId.isNullOrBlank()) {
            prefs.customFonts.firstOrNull { it.id == repFontId }?.name
                ?: fontManifest.firstOrNull { it.id.equals(repFontId, ignoreCase = true) }?.familyName
                ?: repFontId
        } else "Change…"
        val effectiveRoleFontCss = if (isDecorative) role.rawFontFamily else when (action) {
            FontRoleAction.KEEP -> role.rawFontFamily
            FontRoleAction.BODY -> bodyFontCss.ifBlank { role.rawFontFamily }
            FontRoleAction.REPLACE -> repFontId?.let { resolveFontFamilyCssForId(it, prefs.customFonts, fontManifest) } ?: role.rawFontFamily
        }
        val selectorSummary = role.selectors.take(3).joinToString(", ") +
            if (role.selectors.size > 3) " +${role.selectors.size - 3}" else ""

        Surface(
            color = palette.surfaceCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (action != FontRoleAction.KEEP) palette.primaryBorder else palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${role.roleLabel} · ${role.familyName}",
                    color = palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    selectorSummary,
                    color = palette.textMuted, fontSize = 9.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = Color(parseHexColorInt(prefs.effectiveBgHex())),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FontPreviewWebView(
                        stylePayload = previewStylePayload,
                        samples = remember(role.sampleText, action, repFontId, effectiveRoleFontCss) {
                            listOf(FontPreviewSample(role.sampleText, effectiveRoleFontCss))
                        },
                        publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                        publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                        archive = archive,
                        paddingHorizontalPx = 8, paddingVerticalPx = 6,
                        maxLines = 2, fontSizeOverridePx = 13f,
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    )
                }
                if (isDecorative) {
                    Text("Decorative glyphs — kept from the book.", color = palette.textMuted, fontSize = 9.5.sp, fontStyle = FontStyle.Italic)
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            FontRoleAction.KEEP to "Book's font",
                            FontRoleAction.BODY to "Use body font",
                            FontRoleAction.REPLACE to repLabel
                        ).forEach { (chipAction, chipText) ->
                            val isSelected = action == chipAction
                            Surface(
                                onClick = {
                                    if (chipAction == FontRoleAction.REPLACE) {
                                        expandedRoleKey = if (expandedRoleKey == role.familyKey) null else role.familyKey
                                    } else {
                                        expandedRoleKey = null
                                        val nextRecord = FontRoleMappingRecord(role.familyKey, chipAction)
                                        pendingRoleMappings[role.familyKey] = nextRecord
                                        onUpdatePrefs(prefs.withFontRoleMapping(bookKey, nextRecord), true, 0L)
                                    }
                                },
                                color = if (isSelected) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (isSelected) palette.primaryBorder else palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = chipText,
                                    color = if (isSelected) palette.primary else palette.textMuted,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (expandedRoleKey == role.familyKey) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surfaceInput, RoundedCornerShape(6.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val choices = prefs.customFonts.map { it.id to "${it.name} (Custom)" } +
                                fontManifest.map { it.id to "${it.familyName} (${it.category})" }
                            choices.forEach { (choiceId, choiceLabel) ->
                                val chosen = action == FontRoleAction.REPLACE && repFontId == choiceId
                                Surface(
                                    onClick = {
                                        expandedRoleKey = null
                                        val nextRecord = FontRoleMappingRecord(role.familyKey, FontRoleAction.REPLACE, choiceId)
                                        pendingRoleMappings[role.familyKey] = nextRecord
                                        onUpdatePrefs(prefs.withFontRoleMapping(bookKey, nextRecord), true, 0L)
                                    },
                                    color = if (chosen) palette.primarySoft else palette.surfaceCard,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (chosen) palette.primaryBorder else palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(choiceLabel, color = if (chosen) palette.primary else palette.text, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (chosen) BfCheckIcon(tint = palette.primary, size = 12.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
}
