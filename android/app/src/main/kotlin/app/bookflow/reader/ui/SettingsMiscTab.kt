package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.BuildConfig
import app.bookflow.reader.data.AppReaderPrefs

/**
 * Callbacks owned by the new Miscellaneous tab (backups, migration, About, diagnostics).
 */
data class ReaderSettingsMiscActions(
    val onExportBackupClick: () -> Unit = {},
    val onImportBackupClick: () -> Unit = {},
    val onRunLegacyMigration: () -> Unit = {},
    val onOpenAbout: () -> Unit = {}
)

@Composable
internal fun MiscSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isBenchmarkRunning: Boolean,
    showDeveloperSection: Boolean,
    miscActions: ReaderSettingsMiscActions,
    onToggleDeveloperSection: () -> Unit,
    onImportCustomFontClick: () -> Unit,
    onOpenFontLicenses: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit,
    onDismissSheet: () -> Unit
) {
    // 1. Backups & Import/Export
    SectionLabelText("Backups & Import", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            MiscActionRow(
                title = "Export Reading Backup (.json)",
                subtitle = "Save progress, bookmarks, annotations & glossary rules",
                palette = palette,
                onClick = {
                    onDismissSheet()
                    miscActions.onExportBackupClick()
                }
            )
            HorizontalDivider(color = palette.border)
            MiscActionRow(
                title = "Restore Backup (.json)",
                subtitle = "Merge saved progress, annotations & settings",
                palette = palette,
                onClick = {
                    onDismissSheet()
                    miscActions.onImportBackupClick()
                }
            )
            HorizontalDivider(color = palette.border)
            MiscActionRow(
                title = "Import Custom Font",
                subtitle = "Add .ttf, .otf, or .woff2 typeface offline",
                palette = palette,
                onClick = onImportCustomFontClick
            )
            HorizontalDivider(color = palette.border)
            MiscActionRow(
                title = "Migrate v1.6.0 Library & Settings",
                subtitle = "Re-check legacy IndexedDB without altering v1.6 data",
                palette = palette,
                onClick = {
                    onDismissSheet()
                    miscActions.onRunLegacyMigration()
                }
            )
        }
    }

    // 2. Diagnostics & Benchmark (moved out of Focus)
    SectionLabelText("Diagnostics & Benchmark", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            MiscActionRow(
                title = "Diagnostics & Crash Reports",
                subtitle = "Run self-checks and inspect offline reports",
                palette = palette,
                onClick = {
                    onDismissSheet()
                    miscActions.onOpenAbout()
                }
            )
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleDeveloperSection)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Developer Benchmark Tools", color = palette.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
            }
            if (showDeveloperSection) {
                HorizontalDivider(color = palette.border)
                SwitchSettingRow(
                    title = "Show Telemetry HUD",
                    checked = prefs.developerBenchmarkMode,
                    onCheckedChange = { onUpdatePrefs(prefs.copy(developerBenchmarkMode = it), true, 0L) },
                    palette = palette
                )
                HorizontalDivider(color = palette.border)
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val modeSummary = if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) {
                        "Active engine: ${prefs.paginationMode.label} (change in Visual)"
                    } else {
                        "Active engine: ${prefs.paginationMode.label} · ${prefs.transitionMode.label} (${prefs.animationSpeedMs} ms)"
                    }
                    Text(modeSummary, color = palette.textMuted, fontSize = 10.5.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onRunBenchmark,
                            enabled = !isBenchmarkRunning,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isBenchmarkRunning) "Running..." else "Run 25-Turn Bench", fontSize = 10.5.sp)
                        }
                        OutlinedButton(
                            onClick = onCopyBenchmarkJson,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy Bench JSON", color = palette.text, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
    }

    // 3. About & Licenses
    SectionLabelText("About & Licenses", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            MiscActionRow(
                title = "About BookFlow",
                subtitle = "Version ${BuildConfig.VERSION_NAME} · Offline-first, zero network permissions",
                palette = palette,
                onClick = {
                    onDismissSheet()
                    miscActions.onOpenAbout()
                }
            )
            HorizontalDivider(color = palette.border)
            MiscActionRow(
                title = "OFL-1.1 Font Licenses",
                subtitle = "Inspect bundled font families and open licenses",
                palette = palette,
                onClick = onOpenFontLicenses
            )
        }
    }
}

@Composable
private fun MiscActionRow(
    title: String,
    subtitle: String,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textMuted, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
    }
}
