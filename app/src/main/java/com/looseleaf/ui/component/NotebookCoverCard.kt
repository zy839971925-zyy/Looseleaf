package com.looseleaf.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.looseleaf.R
import com.looseleaf.ui.theme.LooseleafTokens

private val PaperCream = Color(0xFFFFFDF8)

/**
 * Physical binder-style notebook cover: colored spine with ring holes + paper body.
 * No long-press-only path — [onMore] is always a visible control.
 */
@Composable
fun NotebookCoverCard(
    name: String,
    coverColor: Int,
    coverImageUri: String? = null,
    pageCount: Int,
    onOpen: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spineColor = Color(coverColor)
    val bodyUsesPaper = spineColor.luminance() < 0.72f
    val coverBodyColor = if (bodyUsesPaper) {
        PaperCream
    } else {
        // Slightly deepen very light cover colors so the tile still reads as solid.
        spineColor.copy(
            red = (spineColor.red * 0.92f).coerceIn(0f, 1f),
            green = (spineColor.green * 0.92f).coerceIn(0f, 1f),
            blue = (spineColor.blue * 0.92f).coerceIn(0f, 1f)
        )
    }
    val titleColor = if (bodyUsesPaper || coverBodyColor.luminance() > 0.55f) {
        Color(0xFF2C2C2C)
    } else {
        Color.White
    }
    val metaColor = titleColor.copy(alpha = 0.65f)
    val moreTint = if (bodyUsesPaper || coverBodyColor.luminance() > 0.55f) {
        Color(0xFF5A5A5A)
    } else {
        Color.White
    }
    val ringHoleColor = remember(spineColor) {
        Color(
            red = (spineColor.red * 0.55f).coerceIn(0f, 1f),
            green = (spineColor.green * 0.55f).coerceIn(0f, 1f),
            blue = (spineColor.blue * 0.55f).coerceIn(0f, 1f)
        )
    }

    Card(
        modifier = modifier
            .aspectRatio(0.78f)
            .clip(LooseleafTokens.mediumCorner)
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = coverBodyColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = LooseleafTokens.mediumCorner
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Colored binder spine with ring holes (~14% width).
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.14f)
                    .background(spineColor),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ringHoleColor)
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        )
                    }
                }
            }

            // Cover body: paper cream (or muted cover) with optional colored header band.
            Box(
                modifier = Modifier
                    .weight(0.86f)
                    .fillMaxHeight()
                    .background(coverBodyColor)
            ) {
                if (coverImageUri != null) {
                    AsyncImage(
                        model = coverImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f))
                    )
                } else if (bodyUsesPaper) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .align(Alignment.TopCenter)
                            .background(spineColor)
                    )
                }

                // Subtle page-edge lines on the right to suggest stacked sheets.
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 3.dp)
                        .fillMaxHeight()
                        .width(3.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFD8D2C8).copy(alpha = 0.7f))
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = LooseleafTokens.compactSpacing + 4.dp,
                            end = 28.dp,
                            top = LooseleafTokens.contentSpacing,
                            bottom = LooseleafTokens.compactSpacing + 4.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = name,
                        color = titleColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_notebook_pages, pageCount),
                        color = metaColor,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                IconButton(
                    onClick = onMore,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.home_notebook_options),
                        tint = moreTint
                    )
                }
            }
        }
    }
}
