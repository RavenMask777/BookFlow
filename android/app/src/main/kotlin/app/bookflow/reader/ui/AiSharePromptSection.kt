package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.book.AiSharePromptBuilder
import app.bookflow.core.book.AiSharePromptPreset
import app.bookflow.reader.ChapterSharePreview
import app.bookflow.reader.data.ChapterShareFormat

/**
 * Compact prompt preset strip for sending selections or full chapters to external AI apps.
 */
@Composable
internal fun AiSharePromptSelector(
    selectedPreset: AiSharePromptPreset,
    customPrompt: String,
    isChapterMode: Boolean,
    copyPromptOnFile: Boolean,
    palette: ResolvedUiPalette,
    onSelectPreset: (AiSharePromptPreset) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onCopyPromptOnFileChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabelText("AI Prompt Preset", palette)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiSharePromptPreset.entries.forEach { preset ->
                val selected = preset == selectedPreset
                Surface(
                    onClick = { onSelectPreset(preset) },
                    color = if (selected) palette.primarySoft else palette.surfaceCard,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                ) {
                    Text(
                        text = preset.label,
                        color = if (selected) palette.primary else palette.textMuted,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (selectedPreset == AiSharePromptPreset.CUSTOM) {
            Surface(
                color = palette.surfaceInput,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp, max = 96.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (customPrompt.isEmpty()) {
                        Text(
                            text = "Write an instruction for the AI app…",
                            color = palette.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    BasicTextField(
                        value = customPrompt,
                        onValueChange = { onCustomPromptChange(it.take(600)) },
                        textStyle = TextStyle(color = palette.text, fontSize = 12.sp, lineHeight = 16.sp),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (selectedPreset != AiSharePromptPreset.NONE) {
            val previewInstruction = AiSharePromptBuilder.resolveInstruction(
                preset = selectedPreset,
                isChapter = isChapterMode,
                customPrompt = customPrompt
            )
            if (previewInstruction.isNotEmpty()) {
                Text(
                    text = previewInstruction,
                    color = palette.textMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isChapterMode && selectedPreset != AiSharePromptPreset.NONE) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = copyPromptOnFile,
                    onCheckedChange = onCopyPromptOnFileChange
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "Copy prompt to clipboard when attaching file",
                    color = palette.textMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 * Displays chapter word count, approximate tokens, file size, and active edit count before sharing.
 */
@Composable
internal fun ChapterSharePreviewCard(
    chapterTitle: String?,
    format: ChapterShareFormat,
    preview: ChapterSharePreview?,
    isLoading: Boolean,
    palette: ResolvedUiPalette
) {
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = chapterTitle?.takeIf { it.isNotBlank() } ?: "Current Chapter",
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (preview != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AiSharePromptBuilder.formatByteSize(preview.estimatedBytes),
                        color = palette.primary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = when {
                    isLoading -> "Calculating word count & active edits…"
                    preview != null -> AiSharePromptBuilder.formatChapterShareSummary(
                        wordCount = preview.wordCount,
                        approxTokens = preview.approxTokens,
                        paragraphEdits = preview.paragraphEdits,
                        termReplacements = preview.termReplacements
                    )
                    else -> "Exports the full chapter as ${format.label} with saved edits & glossary applied."
                },
                color = palette.textMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}
