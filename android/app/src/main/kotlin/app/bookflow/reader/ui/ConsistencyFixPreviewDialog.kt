package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.epub.ConsistencyConfidence
import app.bookflow.reader.data.GlossaryRuleRecord

/**
 * Pending consistency-check fix shown in [ConsistencyFixPreviewDialog] (CON-6).
 */
internal data class ConsistencyFixDraft(
    val fromTerm: String,
    val fromCount: Int,
    val fromChapterTitle: String,
    val fromSampleSentence: String,
    val toTerm: String,
    val toCount: Int,
    val toChapterTitle: String,
    val toSampleSentence: String,
    val confidence: ConsistencyConfidence,
    val reason: String
)

/**
 * Snapshot of the most recent consistency fix so the user can Undo it cleanly (CON-7).
 */
internal data class LastConsistencyFix(
    val fromTerm: String,
    val toTerm: String,
    val ruleId: String,
    val previousRule: GlossaryRuleRecord?
)

/**
 * Pre-fix confirmation dialog showing sample sentences for both spellings, exact replacement
 * count, direction Swap, Cancel, and Apply Fix (CON-6).
 */
@Composable
internal fun ConsistencyFixPreviewDialog(
    draft: ConsistencyFixDraft,
    palette: ResolvedUiPalette,
    onCancel: () -> Unit,
    onApply: (fromTerm: String, toTerm: String) -> Unit
) {
    var swapped by remember(draft) { mutableStateOf(false) }

    val replaceFrom = if (swapped) draft.toTerm else draft.fromTerm
    val replaceFromCount = if (swapped) draft.toCount else draft.fromCount
    val replaceFromChapter = if (swapped) draft.toChapterTitle else draft.fromChapterTitle
    val replaceFromSample = if (swapped) draft.toSampleSentence else draft.fromSampleSentence

    val replaceTo = if (swapped) draft.fromTerm else draft.toTerm
    val replaceToCount = if (swapped) draft.fromCount else draft.toCount
    val replaceToChapter = if (swapped) draft.fromChapterTitle else draft.toChapterTitle
    val replaceToSample = if (swapped) draft.fromSampleSentence else draft.toSampleSentence

    val occWord = if (replaceFromCount == 1) "occurrence" else "occurrences"

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview Consistency Fix",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${draft.confidence.label} · ${draft.reason}",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { swapped = !swapped },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceInput,
                            contentColor = palette.primary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Swap",
                            color = palette.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = palette.primarySoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.primaryBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Replace $replaceFromCount $occWord of \"$replaceFrom\" → \"$replaceTo\"",
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                ConsistencySampleCard(
                    label = "Replace \"$replaceFrom\" ($replaceFromCount×)",
                    chapterTitle = replaceFromChapter,
                    sampleSentence = replaceFromSample,
                    palette = palette
                )

                ConsistencySampleCard(
                    label = "With \"$replaceTo\" ($replaceToCount×)",
                    chapterTitle = replaceToChapter,
                    sampleSentence = replaceToSample,
                    palette = palette
                )

                HorizontalDivider(color = palette.border)

                Text(
                    text = "Creates a book-only glossary rule. Original EPUB is never changed and you can undo right after.",
                    color = palette.textMuted,
                    fontSize = 12.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCancel,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceInput,
                            contentColor = palette.textMuted
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Cancel", color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApply(replaceFrom, replaceTo) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Apply Fix", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsistencySampleCard(
    label: String,
    chapterTitle: String,
    sampleSentence: String,
    palette: ResolvedUiPalette
) {
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(9.dp),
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
                    text = label,
                    color = palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = chapterTitle,
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (sampleSentence.isNotBlank()) "“$sampleSentence”" else "No sample sentence captured.",
                color = palette.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
