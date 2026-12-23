package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DisplayCreation
import com.example.data.model.GUEST_PROJECT_LIMIT
import com.example.data.model.ProjectType
import com.example.localization.LocalAppStrings
import com.example.ui.components.GlowingModuleCard
import com.example.ui.components.TtvavLogoMark
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StoryBlueDeep
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VideoPurpleDeep
import com.example.ui.theme.VoiceGreenDeep

@Composable
fun DashboardScreen(
    displayName: String?,
    isGuest: Boolean,
    recentCreations: List<DisplayCreation>,
    guestCount: Int,
    onOpenStory: (String) -> Unit,
    onOpenVoice: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenCreations: () -> Unit,
    onOpenProfile: () -> Unit,
    onUpgradeGuest: () -> Unit
) {
    val s = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TtvavLogoMark(size = 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuest || displayName.isNullOrBlank()) s.greetingGuest else s.greetingUser(displayName),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.dashboardSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = s.profileTitle, tint = ElectricCyan)
                }
            }
        }

        // Cloud / Guest status pill banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isGuest) { onUpgradeGuest() }
                    .testTag("dashboard_status_banner"),
                shape = RoundedCornerShape(16.dp),
                color = if (isGuest) CreatorGold.copy(alpha = 0.14f) else CreatorEmerald.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (isGuest) CreatorGold.copy(alpha = 0.45f) else CreatorEmerald.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isGuest) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isGuest) CreatorGold else CreatorEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGuest) "${s.guestModeBadge} • ${s.guestQuotaLabel(guestCount, GUEST_PROJECT_LIMIT)}"
                        else s.cloudSyncedBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isGuest) {
                        Text(
                            text = s.upgradeToCloud,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = CreatorGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Hero Banner Showcase Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.ttvav_banner),
                        contentDescription = s.tagline,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        CosmicBackground.copy(alpha = 0.85f),
                                        CosmicBackground.copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .widthIn(max = 230.dp)
                    ) {
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CreatorGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.pillLanguages,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Three iconic TTVAV studio modules
        item {
            GlowingModuleCard(
                title = s.moduleStoryTitle,
                description = s.moduleStoryDesc,
                bullets = s.moduleStoryBullets,
                icon = Icons.Rounded.AutoStories,
                gradientColors = listOf(StudioBlue, StoryBlueDeep),
                accentColor = ElectricCyan,
                onClick = { onOpenStory("") },
                testTag = "module_story_card"
            )
        }

        item {
            GlowingModuleCard(
                title = s.moduleVoiceTitle,
                description = s.moduleVoiceDesc,
                bullets = s.moduleVoiceBullets,
                icon = Icons.Rounded.GraphicEq,
                gradientColors = listOf(Color(0xFF0BB86B), VoiceGreenDeep),
                accentColor = CreatorEmerald,
                onClick = { onOpenVoice("") },
                testTag = "module_voice_card"
            )
        }

        item {
            GlowingModuleCard(
                title = s.moduleVideoTitle,
                description = s.moduleVideoDesc,
                bullets = s.moduleVideoBullets,
                icon = Icons.Rounded.MovieCreation,
                gradientColors = listOf(CreatorViolet, VideoPurpleDeep),
                accentColor = CreatorViolet,
                onClick = { onOpenVideo("") },
                testTag = "module_video_card"
            )
        }

        // Quick Idea Starter Chips
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = CreatorGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.quickIdeaTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(s.quickIdeaSample1, s.quickIdeaSample2, s.quickIdeaSample3).forEachIndexed { idx, sample ->
                        AssistChip(
                            onClick = {
                                when (idx) {
                                    0 -> onOpenVideo(sample)
                                    1 -> onOpenStory(sample)
                                    else -> onOpenVideo(sample)
                                }
                            },
                            label = { Text(sample, maxLines = 1) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = CosmicSurfaceElevated,
                                labelColor = TextPrimary
                            ),
                            border = BorderStroke(1.dp, CosmicCardStroke),
                            modifier = Modifier.testTag("quick_idea_chip_$idx")
                        )
                    }
                }
            }
        }

        // Recent Creations Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.recentCreations,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onOpenCreations,
                    modifier = Modifier.testTag("dashboard_see_all_creations")
                ) {
                    Text(s.seeAll, color = ElectricCyan)
                }
            }
        }

        if (recentCreations.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicSurfaceElevated,
                    border = BorderStroke(1.dp, CosmicCardStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.emptyCreationsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(s.emptyCreationsSubtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        } else {
            items(recentCreations.take(3).size) { index ->
                val item = recentCreations[index]
                CompactCreationRow(item = item, onClick = onOpenCreations)
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CompactCreationRow(
    item: DisplayCreation,
    onClick: () -> Unit
) {
    val (icon, tint) = when (item.type) {
        ProjectType.STORY -> Icons.Rounded.AutoStories to ElectricCyan
        ProjectType.VOICE -> Icons.Rounded.GraphicEq to CreatorEmerald
        ProjectType.VIDEO -> Icons.Rounded.MovieCreation to CreatorViolet
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardStroke)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = item.type.name, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.favorite) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CreatorGold, modifier = Modifier.size(18.dp))
            }
        }
    }
}
