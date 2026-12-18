package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AchievementId
import com.example.data.GameSettings
import com.example.data.LevelCatalog
import com.example.data.PlayerProgressState
import com.example.data.ProtagonistGender
import com.example.data.ProtagonistOutfit
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightScarlet
import com.example.ui.theme.CorridorCharcoal
import com.example.ui.theme.FlickerAmber
import com.example.ui.theme.MutedStone
import com.example.ui.theme.RustSurface
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.VoidBlack

/**
 * 9:16 Portrait Investigative Journalist Selection & Outfit Customization Screen.
 * Preserves Male/Female selection, all 4 unlockable field jackets, and live first-person hand preview.
 */
@Composable
fun ProtagonistSelectScreen(
    settings: GameSettings,
    progress: PlayerProgressState,
    onUpdate: (GameSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val cleared = progress.chaptersClearedCount

    Scaffold(
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("protagonist_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoneWhite)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("JOURNALIST PROFILE", style = MaterialTheme.typography.headlineSmall, color = BoneWhite)
                    Text(
                        "Choose investigator & field jacket sleeve",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = AshGray
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live First-Person Hand & Flashlight Preview
            Card(
                modifier = Modifier.fillMaxWidth().height(190.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0D10)),
                border = BorderStroke(1.dp, MutedStone.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FirstPersonHandPreview(
                        outfit = settings.protagonistOutfit,
                        gender = settings.protagonistGender
                    )
                    Column(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                        Text(
                            text = "LIVE FIRST-PERSON HAND PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlickerAmber
                        )
                        Text(
                            text = "${settings.protagonistGender.journalistName} • ${settings.protagonistOutfit.displayName}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                            color = BoneWhite
                        )
                    }
                }
            }

            // Side-by-side Male / Female Investigator Cards
            Text("SELECT INVESTIGATOR", style = MaterialTheme.typography.labelLarge, color = FlickerAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProtagonistGender.entries.forEach { g ->
                    val selected = settings.protagonistGender == g
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 124.dp)
                            .testTag("gender_${g.name.lowercase()}")
                            .clickable { onUpdate(settings.copy(protagonistGender = g)) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) RustSurface else CorridorCharcoal
                        ),
                        border = BorderStroke(1.5.dp, if (selected) BloodCrimson else MutedStone.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (selected) BrightScarlet else AshGray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(g.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) FlickerAmber else BoneWhite)
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(g.journalistName, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = BoneWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                g.bio,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.5.sp),
                                color = AshGray,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Field Jacket / Outfit Selector
            Text(
                text = "FIELD JACKET & SLEEVE ($cleared/7 CHAPTERS CLEARED)",
                style = MaterialTheme.typography.labelLarge,
                color = FlickerAmber
            )
            ProtagonistOutfit.entries.forEach { outfit ->
                val unlocked = cleared >= outfit.requiredChaptersCleared
                val selected = settings.protagonistOutfit == outfit
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("outfit_${outfit.name.lowercase()}")
                        .clickable(enabled = unlocked) {
                            onUpdate(settings.copy(protagonistOutfit = outfit))
                        },
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) RustSurface else CorridorCharcoal
                    ),
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            selected -> SafeEmerald
                            unlocked -> MutedStone.copy(alpha = 0.45f)
                            else -> MutedStone.copy(alpha = 0.2f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(outfit.sleeveColorHex))
                                    .border(2.dp, Color(outfit.cuffColorHex), CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(outfit.displayName, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = if (unlocked) BoneWhite else AshGray)
                                Text(
                                    if (unlocked) "UNLOCKED" else "REQUIRES: ${outfit.unlockRequirement}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) SafeEmerald else FlickerAmber
                                )
                            }
                        }
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedStone, modifier = Modifier.size(20.dp))
                        } else if (selected) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = SafeEmerald, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun FirstPersonHandPreview(
    outfit: ProtagonistOutfit,
    gender: ProtagonistGender
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Flashlight beam glow cone
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FFF4CC), Color.Transparent),
                center = Offset(size.width * 0.66f, size.height * 0.26f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.66f, size.height * 0.26f)
        )

        val sleeveColor = Color(outfit.sleeveColorHex)
        val cuffColor = Color(outfit.cuffColorHex)
        val skinColor = if (gender == ProtagonistGender.FEMALE) Color(0xFFD6AE96) else Color(0xFFC89B80)
        val skinShadow = if (gender == ProtagonistGender.FEMALE) Color(0xFFA88068) else Color(0xFF9C725A)

        val armW = (size.width * 0.14f).coerceIn(44f, 76f)
        val baseX = size.width * 0.63f
        val baseY = size.height * 0.56f

        // Shaded forearm sleeve
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(sleeveColor.copy(alpha = 0.85f), sleeveColor, Color.Black.copy(alpha = 0.55f)),
                startX = baseX,
                endX = baseX + armW
            ),
            topLeft = Offset(baseX, baseY),
            size = Size(armW, size.height * 0.54f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        // Stitched jacket cuff
        drawRoundRect(
            color = cuffColor,
            topLeft = Offset(baseX - 4f, baseY),
            size = Size(armW + 8f, 16f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Metallic tactical flashlight barrel
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF3E444E), Color(0xFF1E2228), Color(0xFF0E1014)),
                startX = baseX + armW * 0.20f,
                endX = baseX + armW * 0.78f
            ),
            topLeft = Offset(baseX + armW * 0.20f, baseY - 68f),
            size = Size(armW * 0.56f, 62f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Bezel & glowing lens
        drawRoundRect(
            color = Color(0xFF4A525E),
            topLeft = Offset(baseX + armW * 0.14f, baseY - 76f),
            size = Size(armW * 0.68f, 14f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRect(
            color = Color(0xFFFFF6C8),
            topLeft = Offset(baseX + armW * 0.18f, baseY - 79f),
            size = Size(armW * 0.60f, 6f)
        )
        // Hand & curled fingers gripping barrel
        drawCircle(
            color = skinColor,
            radius = armW * 0.44f,
            center = Offset(baseX + armW * 0.48f, baseY - 12f)
        )
        for (i in 0 until 3) {
            drawRoundRect(
                color = if (i % 2 == 0) skinColor else skinShadow,
                topLeft = Offset(baseX + armW * 0.16f, baseY - 34f + i * 10f),
                size = Size(armW * 0.50f, 8f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

/**
 * 9:16 Portrait Blackwood Investigation Archives: Tabbed Case Documents (14) + Achievements (6) + Survival Best.
 */
@Composable
fun ArchivesScreen(
    progress: PlayerProgressState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Case Files, 1 = Achievements

    Scaffold(
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("archives_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoneWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BLACKWOOD ARCHIVES", style = MaterialTheme.typography.headlineSmall, color = BoneWhite)
                        Text(
                            "${progress.collectedDocIds.size}/${LevelCatalog.allDocuments.size} Case Files • ${progress.unlockedAchievements.size}/${AchievementId.entries.size} Achievements",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = AshGray
                        )
                    }
                }

                if (progress.bestSurvivalScore > 0) {
                    Text(
                        text = "SURVIVAL BEST: ${progress.bestSurvivalScore} PTS (${formatTime(progress.bestSurvivalSeconds)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = FlickerAmber,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(RustSurface)
                            .border(1.dp, FlickerAmber.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                // 48dp Portrait 2-Tab Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArchiveTabButton(
                        label = "CASE FILES (${progress.collectedDocIds.size}/${LevelCatalog.allDocuments.size})",
                        selected = selectedTab == 0,
                        accent = FlickerAmber,
                        modifier = Modifier.weight(1f).testTag("archives_tab_files"),
                        onClick = { selectedTab = 0 }
                    )
                    ArchiveTabButton(
                        label = "ACHIEVEMENTS (${progress.unlockedAchievements.size}/${AchievementId.entries.size})",
                        selected = selectedTab == 1,
                        accent = SafeEmerald,
                        modifier = Modifier.weight(1f).testTag("archives_tab_achievements"),
                        onClick = { selectedTab = 1 }
                    )
                }
            }
        }
    ) { padding ->
        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).widthIn(max = 560.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(LevelCatalog.allDocuments) { doc ->
                    val found = doc.id in progress.collectedDocIds
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
                        border = BorderStroke(1.dp, if (found) FlickerAmber.copy(alpha = 0.6f) else MutedStone.copy(alpha = 0.28f))
                    ) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (found) Icons.Filled.Description else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (found) FlickerAmber else MutedStone,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (found) "CH.${doc.chapterNumber} • ${doc.title}" else "CH.${doc.chapterNumber} • UNDISCOVERED FILE",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    color = if (found) BoneWhite else AshGray
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            if (found) {
                                Text(
                                    text = doc.body,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                    color = AshGray
                                )
                            } else {
                                Text(
                                    text = "Search ${doc.location} in Chapter ${doc.chapterNumber} to recover this clue.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = MutedStone
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).widthIn(max = 560.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(AchievementId.entries) { ach ->
                    val unlocked = ach in progress.unlockedAchievements
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (unlocked) RustSurface else CorridorCharcoal),
                        border = BorderStroke(1.dp, if (unlocked) SafeEmerald.copy(alpha = 0.68f) else MutedStone.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (unlocked) FlickerAmber else MutedStone,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(ach.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = if (unlocked) BoneWhite else AshGray)
                                Spacer(Modifier.height(2.dp))
                                Text(ach.description, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = AshGray)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun ArchiveTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else CorridorCharcoal)
            .border(1.2.dp, if (selected) accent else MutedStone.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = if (selected) accent else AshGray,
            maxLines = 1
        )
    }
}
