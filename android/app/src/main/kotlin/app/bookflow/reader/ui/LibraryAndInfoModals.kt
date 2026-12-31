package app.bookflow.reader.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.common.DiagnosticReportWriter
import app.bookflow.core.common.RetainedReportPair
import app.bookflow.reader.BuildConfig
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.CalendarDayCell
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.UiColors
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.buildAnnualReadingSummary
import app.bookflow.reader.data.buildReadingCalendarMonth
import app.bookflow.reader.data.formatDurationShort
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs


@Composable
fun LibrarySettingsModal(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isDebugBuild: Boolean = false,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onRunLegacyMigration: () -> Unit,
    onToggleDeveloperHud: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BfSettingsIcon(tint = palette.primary, size = 18.dp)
                        Text("Settings", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabelText("Library Backup & Migration", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onExportBackupClick()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Export Reading Backup (.json)", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Save reading progress, ratings, bookmarks & glossary rules", color = palette.textMuted, fontSize = 12.sp)
                            }
                            HorizontalDivider(color = palette.border)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onImportBackupClick()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Restore Backup (.json)", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Merge saved progress, annotations & settings", color = palette.textMuted, fontSize = 12.sp)
                            }
                            HorizontalDivider(color = palette.border)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onRunLegacyMigration()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Migrate v1.6.0 Library & Settings", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Re-check legacy IndexedDB without altering v1.6 data", color = palette.textMuted, fontSize = 12.sp)
                            }
                        }
                    }

                    if (isDebugBuild) {
                        SectionLabelText("Diagnostics (Debug)", palette)
                        OpaqueSectionCard(palette = palette) {
                            SwitchSettingRow(
                                title = "Developer Benchmark HUD",
                                subtitle = "Show frame & page-turn telemetry",
                                checked = prefs.developerBenchmarkMode,
                                onCheckedChange = onToggleDeveloperHud,
                                palette = palette
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomFontsModal(
    customFonts: List<CustomFontRecord>,
    bundledFontCount: Int,
    palette: ResolvedUiPalette,
    onImportFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Fonts", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${customFonts.size} imported · $bundledFontCount bundled offline fonts",
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onImportFontClick,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfUploadIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Font (.ttf, .otf, .woff, .woff2)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    SectionLabelText("Imported Fonts (${customFonts.size})", palette)
                    if (customFonts.isEmpty()) {
                        OpaqueSectionCard(palette = palette) {
                            Text(
                                "No custom fonts imported yet. Import a .ttf, .otf, .woff, or .woff2 file (up to 30 MB).",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        OpaqueSectionCard(palette = palette) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                customFonts.forEachIndexed { idx, cf ->
                                    if (idx > 0) HorizontalDivider(color = palette.border)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                cf.name,
                                                color = palette.text,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                cf.fileName,
                                                color = palette.textMuted,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteCustomFont(cf.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BfTrashIcon(tint = palette.dangerText, size = 16.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenFontLicenses()
                        },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceInput,
                            contentColor = palette.text
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Inspect $bundledFontCount Bundled OFL Fonts", color = palette.text, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutBookFlowModal(
    fontCount: Int,
    palette: ResolvedUiPalette,
    onOpenFontLicenses: () -> Unit,
    isDebugBuild: Boolean = false,
    crashReports: List<RetainedReportPair> = emptyList(),
    lowMemoryExitCount: Int = 0,
    latestHarnessReport: RetainedReportPair? = null,
    isDiagnosticsRunning: Boolean = false,
    diagnosticsSummary: String? = null,
    onRunDiagnostics: (() -> Unit)? = null,
    onShareDiagnosticFile: ((java.io.File, String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BfInfoIcon(tint = palette.primary, size = 18.dp)
                        Text("About BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OpaqueSectionCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = palette.surfaceInput,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    AppLogoMark(modifier = Modifier.size(30.dp), tint = palette.primary)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("v${BuildConfig.VERSION_NAME}", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Offline EPUB reader. No internet permission.",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    SectionLabelText("Typography & Open Licenses", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onOpenFontLicenses()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Bundled fonts ($fontCount, OFL-1.1)",
                                    color = palette.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "View bundled fonts, weights, and licenses",
                                    color = palette.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                            HorizontalDivider(color = palette.border)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "License: GPL-3.0-or-later",
                                    color = palette.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Applies to v2.20.0+. Releases v2.19.0 and earlier remain under Apache-2.0.",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    SectionLabelText("Diagnostics & Crash Reports", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isDebugBuild && onRunDiagnostics != null) {
                                Button(
                                    onClick = onRunDiagnostics,
                                    enabled = !isDiagnosticsRunning,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (isDiagnosticsRunning) "Running Self-Checks..." else "Run Self-Checks (Debug)",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            if (!diagnosticsSummary.isNullOrBlank()) {
                                Text(
                                    text = diagnosticsSummary,
                                    color = palette.text,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            if (latestHarnessReport != null && onShareDiagnosticFile != null) {
                                val target = latestHarnessReport.markdownFile ?: latestHarnessReport.jsonFile
                                Button(
                                    onClick = { onShareDiagnosticFile(target, "BookFlow Diagnostics Report") },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.surfaceInput,
                                        contentColor = palette.text
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Share Latest Diagnostics Report", color = palette.text, fontSize = 12.sp)
                                }
                            }
                            if (crashReports.isEmpty()) {
                                Text(
                                    text = "No crash reports recorded.",
                                    color = palette.textMuted,
                                    fontSize = 12.sp
                                )
                            } else {
                                crashReports.forEachIndexed { idx, pair ->
                                    val shareTarget = pair.markdownFile ?: pair.jsonFile
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = pair.jsonFile.name.removeSuffix(".json"),
                                            color = palette.text,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onShareDiagnosticFile != null) {
                                            Button(
                                                onClick = {
                                                    onShareDiagnosticFile(
                                                        shareTarget,
                                                        "BookFlow Crash Report #${idx + 1}"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.surfaceInput,
                                                    contentColor = palette.primary
                                                ),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                                            ) {
                                                Text("Share", color = palette.primary, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            if (lowMemoryExitCount > 0) {
                                Text(
                                    text = "Low-memory exits recorded: $lowMemoryExitCount",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Text(
                                text = DiagnosticReportWriter.PRIVACY_NOTICE,
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
