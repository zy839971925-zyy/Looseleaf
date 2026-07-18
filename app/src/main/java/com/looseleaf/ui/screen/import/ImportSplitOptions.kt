package com.looseleaf.ui.screen.import

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.looseleaf.R
import com.looseleaf.domain.model.SplitMode

/**
 * Split options card with mode selector, threshold controls,
 * markdown header toggle, chinese chapter toggle, deduplicate toggle.
 */
@Composable
internal fun SplitOptionsCard(
    selectedSplitMode: SplitMode,
    onSplitModeChanged: (SplitMode) -> Unit,
    emptyLineThreshold: Int,
    onEmptyLineThresholdChanged: (Int) -> Unit,
    useMarkdownHeaders: Boolean,
    onUseMarkdownHeadersChanged: (Boolean) -> Unit,
    useChineseChapterPattern: Boolean,
    onUseChineseChapterPatternChanged: (Boolean) -> Unit,
    deduplicateEnabled: Boolean,
    onDeduplicateEnabledChanged: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.import_split_options),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))

            SplitModeSelector(selectedSplitMode) { onSplitModeChanged(it) }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedSplitMode == SplitMode.EMPTY_LINES ||
                selectedSplitMode == SplitMode.BOTH) {
                Text(stringResource(R.string.import_empty_line_threshold), style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onEmptyLineThresholdChanged(maxOf(1, emptyLineThreshold - 1)) }) {
                        Icon(Icons.Outlined.Remove, contentDescription = null)
                    }
                    Text("$emptyLineThreshold", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onEmptyLineThresholdChanged(minOf(5, emptyLineThreshold + 1)) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
            }

            if (selectedSplitMode == SplitMode.CHAPTERS ||
                selectedSplitMode == SplitMode.BOTH) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.import_markdown_headers))
                    Switch(checked = useMarkdownHeaders, onCheckedChange = onUseMarkdownHeadersChanged)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.import_chinese_chapters))
                    Switch(checked = useChineseChapterPattern, onCheckedChange = onUseChineseChapterPatternChanged)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.import_deduplicate))
                Switch(checked = deduplicateEnabled, onCheckedChange = onDeduplicateEnabledChanged)
            }
        }
    }
}

@Composable
internal fun SplitModeSelector(
    selected: SplitMode,
    onSelected: (SplitMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SplitMode.values().forEach { mode ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelected(mode) },
                label = {
                    Text(
                        when (mode) {
                            SplitMode.NONE -> stringResource(R.string.import_split_mode_none)
                            SplitMode.EMPTY_LINES -> stringResource(R.string.import_split_mode_empty_lines)
                            SplitMode.CHAPTERS -> stringResource(R.string.import_split_mode_chapters)
                            SplitMode.BOTH -> stringResource(R.string.import_split_mode_both)
                        }
                    )
                }
            )
        }
    }
}
