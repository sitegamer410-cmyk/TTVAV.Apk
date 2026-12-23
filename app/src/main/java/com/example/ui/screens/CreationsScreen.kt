package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DisplayCreation
import com.example.data.model.ProjectSource
import com.example.data.model.ProjectType
import com.example.localization.LocalAppStrings
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorCoral
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class CreationFilter { ALL, STORY, VOICE, VIDEO, FAVORITES }

@Composable
fun CreationsScreen(
    items: List<DisplayCreation>,
    onToggleFavorite: (DisplayCreation) -> Unit,
    onDelete: (DisplayCreation) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CreationFilter.ALL) }
    var selectedItem by remember { mutableStateOf<DisplayCreation?>(null) }
    var pendingDelete by remember { mutableStateOf<DisplayCreation?>(null) }

    val filtered = remember(items, query, filter) {
        items.filter { item ->
            val matchesFilter = when (filter) {
                CreationFilter.ALL -> true
                CreationFilter.STORY -> item.type == ProjectType.STORY
                CreationFilter.VOICE -> item.type == ProjectType.VOICE
                CreationFilter.VIDEO -> item.type == ProjectType.VIDEO
                CreationFilter.FAVORITES -> item.favorite
            }
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.prompt.contains(query, ignoreCase = true) ||
                item.content.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    selectedItem?.let { detail ->
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            containerColor = CosmicSurfaceElevated,
            title = {
                Text(detail.title, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill(
                            text = if (detail.isGuestLocal) s.sourceGuestTag else s.sourceCloudTag,
                            color = if (detail.isGuestLocal) CreatorGold else CreatorEmerald
                        )
                        BadgePill(text = detail.language.nativeLabel, color = ElectricCyan)
                        if (detail.sourceTag == ProjectSource.MIGRATED_GUEST && !detail.isGuestLocal) {
                            BadgePill(text = s.sourceGuestTag, color = CreatorViolet)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(detail.content, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            },
            dismissButton = {
                Row {
                    IconButton(onClick = {
                        copyToClipboard(context, detail.title, detail.content)
                        onShowMessage(s.copiedMsg)
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = s.copyBtn, tint = ElectricCyan)
                    }
                    IconButton(onClick = {
                        shareText(context, detail.title, detail.content)
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = s.shareBtn, tint = ElectricCyan)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedItem = null }) {
                    Text(s.closeBtn, color = ElectricCyan)
                }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CosmicSurfaceElevated,
            title = { Text(s.deleteConfirmTitle, color = TextPrimary) },
            text = { Text(s.deleteConfirmBody, color = TextSecondary) },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(s.cancelBtn, color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    pendingDelete = null
                }) {
                    Text(s.deleteBtn, color = CreatorCoral)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = s.myCreationsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ElectricCyan) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creations_search_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = CosmicCardStroke,
                    focusedContainerColor = CosmicSurfaceElevated,
                    unfocusedContainerColor = CosmicSurfaceElevated,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    CreationFilter.ALL to s.filterAll,
                    CreationFilter.STORY to s.filterStory,
                    CreationFilter.VOICE to s.filterVoice,
                    CreationFilter.VIDEO to s.filterVideo,
                    CreationFilter.FAVORITES to s.filterFavorites
                ).forEach { (f, label) ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = DarkInk,
                            containerColor = CosmicSurfaceElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("creations_filter_${f.name.lowercase()}")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicSurfaceElevated,
                    border = BorderStroke(1.dp, CosmicCardStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.AutoStories, null, tint = ElectricCyan.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(s.emptyCreationsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(s.emptyCreationsSubtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val (icon, tint) = when (item.type) {
                    ProjectType.STORY -> Icons.Rounded.AutoStories to ElectricCyan
                    ProjectType.VOICE -> Icons.Rounded.GraphicEq to CreatorEmerald
                    ProjectType.VIDEO -> Icons.Rounded.MovieCreation to CreatorViolet
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedItem = item }
                        .testTag("creation_card_${item.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardStroke)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tint.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = item.type.name, tint = tint, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isGuestLocal) Icons.Rounded.PhoneAndroid else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (item.isGuestLocal) CreatorGold else CreatorEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (item.isGuestLocal) s.sourceGuestTag else s.sourceCloudTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isGuestLocal) CreatorGold else CreatorEmerald
                                )
                                Text("•", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = item.language.nativeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                        }
                        IconButton(onClick = { onToggleFavorite(item) }) {
                            Icon(
                                imageVector = if (item.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = s.filterFavorites,
                                tint = if (item.favorite) CreatorGold else TextSecondary
                            )
                        }
                        IconButton(onClick = { pendingDelete = item }) {
                            Icon(Icons.Rounded.Delete, contentDescription = s.deleteBtn, tint = CreatorCoral.copy(alpha = 0.85f))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun BadgePill(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
