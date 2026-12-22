package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.MAX_SAVED_POSTERS
import com.example.ai.PosterFilter
import com.example.ai.PosterGalleryItem
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary

@Composable
fun PosterGalleryStrip(
    posters: List<PosterGalleryItem>,
    selectedPosterId: String?,
    enabled: Boolean,
    onSelectPoster: (PosterGalleryItem) -> Unit,
    onDeletePoster: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeFilter: PosterFilter = PosterFilter.ALL,
    onSelectFilter: (PosterFilter) -> Unit = {},
    totalPosterCount: Int = posters.size
) {
    val selectedItem = posters.firstOrNull { it.id == selectedPosterId }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("poster_gallery_strip"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.poster_gallery_title, totalPosterCount, MAX_SAVED_POSTERS),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selectedItem != null) {
                IconButton(
                    onClick = { onDeletePoster(selectedItem.id) },
                    enabled = enabled,
                    modifier = Modifier.testTag("poster_gallery_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.poster_delete_cd),
                        tint = if (enabled) CrimsonStrike else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                val filterLabel = when (filter) {
                    PosterFilter.ALL -> stringResource(R.string.poster_filter_all)
                    PosterFilter.S_RANK -> stringResource(R.string.poster_filter_s_rank)
                    PosterFilter.ARCADE -> stringResource(R.string.poster_filter_arcade)
                    PosterFilter.SURVIVAL -> stringResource(R.string.poster_filter_survival)
                    PosterFilter.VERSUS -> stringResource(R.string.poster_filter_versus)
                }
                Surface(
                    color = if (selected) AetherCyan.copy(alpha = 0.24f) else ObsidianElevated.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (selected) AetherCyan else ObsidianOutline),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .menuFocusableCard(accent = AetherCyan, shape = RoundedCornerShape(6.dp))
                        .testTag("poster_filter_${filter.name.lowercase()}")
                        .clickable(enabled = enabled) { onSelectFilter(filter) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = filterLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (selected) AetherCyan else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (posters.isEmpty()) {
            Surface(
                color = ObsidianElevated.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                val emptyText = if (activeFilter == PosterFilter.ALL) {
                    stringResource(R.string.poster_gallery_empty)
                } else {
                    stringResource(R.string.poster_filter_empty, activeFilter.label)
                }
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(posters, key = { _, item -> item.id }) { idx, item ->
                    val isSelected = item.id == selectedPosterId
                    val meta = item.metadata
                    val displayLabel = meta?.matchupLabel ?: item.label
                    val cd = stringResource(R.string.poster_gallery_item_cd, displayLabel)
                    Surface(
                        color = ObsidianVoid,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) SolarGold else ObsidianOutline
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .width(116.dp)
                            .height(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .menuFocusableCard(accent = SolarGold, shape = MaterialTheme.shapes.small)
                            .semantics { contentDescription = cd }
                            .testTag("poster_gallery_item_$idx")
                            .clickable(enabled = enabled) { onSelectPoster(item) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = item.thumbnail.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (meta != null) {
                                Surface(
                                    color = ObsidianVoid.copy(alpha = 0.80f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (meta.grade.equals("S", ignoreCase = true)) SolarGold else AetherCyan.copy(alpha = 0.65f)
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                ) {
                                    Text(
                                        text = meta.grade,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (meta.grade.equals("S", ignoreCase = true)) SolarGold else AetherCyan,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(ObsidianVoid.copy(alpha = 0.78f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) SolarGold else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
