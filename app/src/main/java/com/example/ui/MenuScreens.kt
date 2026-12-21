package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Difficulty
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.KillerType
import com.example.data.LevelCatalog
import com.example.data.LevelConfig
import com.example.data.LevelRecord
import com.example.data.PlayerProgressState
import com.example.engine.CustomKillerTextureStore
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightScarlet
import com.example.ui.theme.CorridorCharcoal
import com.example.ui.theme.DeepWine
import com.example.ui.theme.FlickerAmber
import com.example.ui.theme.MutedStone
import com.example.ui.theme.RustSurface
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.VoidBlack

/**
 * Safe universal killer portrait renderer supporting all 10 killers:
 * Custom Photo Picker image -> Bundled Drawable -> Procedural Gritty Horror Artwork.
 */
@Composable
fun KillerPortraitImage(
    killer: KillerType,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = killer.displayName,
    textureVersion: Int = 0
) {
    val context = LocalContext.current
    val imageBitmap = remember(killer.id, textureVersion) {
        CustomKillerTextureStore.loadKillerBitmap(context, killer, isPortrait = true).asImageBitmap()
    }
    Image(
        bitmap = imageBitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

/**
 * 9:16 Vertical Portrait NIGHTMARE HOLLOW: USA — Bodycam Survival Horror Main Menu.
 * Supports all 5 Game Modes (including Custom Nightmare 1-5 killer selector), 4 Difficulties,
 * all 10 iconic horror killers with custom photo uploader, 8 Chapters, and Settings.
 */
@Composable
fun MainMenuScreen(
    settings: GameSettings,
    progress: PlayerProgressState,
    textureVersion: Int = 0,
    onUpdateSettings: (GameSettings) -> Unit,
    onPlayClick: () -> Unit,
    onSelectLevel: (Int) -> Unit = {},
    onProtagonistClick: () -> Unit,
    onChaptersClick: () -> Unit,
    onDossierClick: () -> Unit,
    onArchivesClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val infinite = rememberInfiniteTransition(label = "menu_pulse")
    val flickerAlpha by infinite.animateFloat(
        initialValue = 0.76f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flicker"
    )

    val completedCount = progress.chaptersClearedCount
    val killers = KillerType.entries

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Creepy abandoned USA horror street backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_usa_horror),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.68f)
        )

        // Subtle flickering vertical 3x2 realistic killer portrait collage backdrop
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.22f * flickerAlpha)
        ) {
            for (r in 0 until 3) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 2) {
                        val k = killers[(r * 2 + c) % killers.size]
                        KillerPortraitImage(
                            killer = k,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            textureVersion = textureVersion,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }

        // Dramatic vertical dark horror vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.88f),
                            VoidBlack.copy(alpha = 0.56f),
                            DeepWine.copy(alpha = 0.36f),
                            VoidBlack.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RustSurface.copy(alpha = 0.90f))
                        .border(1.dp, BloodCrimson.copy(alpha = 0.70f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(BrightScarlet))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "USA-SECTOR 4 • $completedCount/${LevelCatalog.levels.size} ESCAPED",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoneWhite,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CorridorCharcoal.copy(alpha = 0.90f))
                        .border(1.dp, FlickerAmber.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .clickable { onProtagonistClick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Survivor", tint = FlickerAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${settings.protagonistGender.journalistName.substringBefore(" ")} • ${settings.graphicsQuality.displayName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = FlickerAmber,
                        maxLines = 1
                    )
                }
            }

            // Hero Title Block
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "BLACKWOOD COAST, USA • 3RD-PERSON SURVIVAL HORROR",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = Color(0xFF5CE1E6),
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "NIGHTMARE PARTY",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 33.sp, lineHeight = 37.sp),
                    color = BoneWhite
                )
                Text(
                    text = "COASTAL & USA HORROR • 12 KILLERS • 3RD & 1ST PERSON",
                    style = MaterialTheme.typography.labelSmall,
                    color = AshGray,
                    letterSpacing = 1.5.sp
                )
            }

            // Primary Play CTA right in comfortable thumb reach
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("play_corridor_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BloodCrimson,
                    contentColor = BoneWhite
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (settings.selectedMode) {
                        GameMode.CUSTOM_NIGHTMARE -> "HUNT • ${settings.customKillerRoster.size} CUSTOM KILLERS"
                        GameMode.SURVIVAL -> "ENTER SURVIVAL NIGHT"
                        else -> if (progress.levelRecords[18]?.completed == true) "CONTINUE 10-EPISODE CAMPAIGN" else "START EPISODE 1: SILENT STALKER"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // ICONIC USA HORROR SCENES (1-TAP VIRAL SHORT MODES — 1-HIT SUDDEN ATTACK!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ICONIC HORROR SCENES (1-TAP • SWIPE →)",
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickerAmber,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "1-HIT SCARE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = BrightScarlet,
                        maxLines = 1
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val scenes = listOf(
                        Triple(15, KillerType.RED_CLOWN, "DRAIN BOAT" to "Slow pull • red eyes = grab!"),
                        Triple(28, KillerType.OLD_MARTHA, "GRANNY HOOK" to "Grab key • strobe chase!"),
                        Triple(18, KillerType.HOLLOW_MASK, "SILENT STALK" to "Alley ambush • 1-hit!"),
                        Triple(21, KillerType.STITCHED_DOLL, "DOLL AMBUSH" to "Fast tiny stalker!"),
                        Triple(29, KillerType.SAW_MIME, "GRAVEYARD" to "4 killers • armed crypt!")
                    )
                    items(scenes) { (lvlNum, killer, textPair) ->
                        val (titleTxt, subTxt) = textPair
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .width(196.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CorridorCharcoal.copy(alpha = 0.94f))
                                .border(1.1.dp, BloodCrimson.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateSettings(
                                        settings.copy(
                                            oneHitJumpscare = true,
                                            selectedMode = if (settings.selectedMode == GameMode.HORROR_SHOOTER) GameMode.STORY else settings.selectedMode
                                        )
                                    )
                                    onSelectLevel(lvlNum)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("scene_card_$lvlNum")
                        ) {
                            KillerPortraitImage(
                                killer = killer,
                                contentDescription = titleTxt,
                                contentScale = ContentScale.Crop,
                                textureVersion = textureVersion,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, FlickerAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = titleTxt,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                    color = BoneWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subTxt,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                    color = FlickerAmber,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 10 MAJOR SURVIVAL HORROR EPISODES (EP. 1–10 QUICK-LAUNCH STRIP)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "10 SURVIVAL HORROR EPISODES (EP. 1–10)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightScarlet,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "SWIPE →",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AshGray,
                        maxLines = 1
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 34.dp)
                    ) {
                        items(LevelCatalog.masterEpisodes) { ep ->
                            val cleared = progress.levelRecords[ep.levelNumber]?.completed == true
                            val epNum = ep.episodeNumber ?: 1
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(66.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (cleared) SafeEmerald.copy(alpha = 0.18f)
                                        else DeepWine.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        1.2.dp,
                                        if (cleared) SafeEmerald else BrightScarlet.copy(alpha = 0.80f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectLevel(ep.levelNumber) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("episode_card_${ep.levelNumber}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "EP. $epNum • ${ep.primaryKiller.displayName}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.2.sp),
                                        color = if (cleared) SafeEmerald else FlickerAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (cleared) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "Cleared",
                                            tint = SafeEmerald,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ep.title.substringAfter(": "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = BoneWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    // Smooth right-edge fade so horizontal scroll peek looks intentional, never cut off
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(34.dp)
                            .height(66.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, VoidBlack.copy(alpha = 0.90f))
                                )
                            )
                    )
                }
            }

            // NIGHTMARE PARTY CAMPAIGN (3 LEVELS QUICK-LAUNCH STRIP)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "NIGHTMARE PARTY CAMPAIGN (3 COASTAL LEVELS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF5CE1E6),
                    letterSpacing = 1.4.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val partyLevels = listOf(
                        Triple(9, "LVL 1", "CRASHED PARTY"),
                        Triple(10, "LVL 2", "LIGHTHOUSE"),
                        Triple(11, "LVL 3", "FINAL GAUNTLET")
                    )
                    partyLevels.forEach { (lvlNum, tagLabel, shortName) ->
                        val cleared = progress.levelRecords[lvlNum]?.completed == true
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (cleared) SafeEmerald.copy(alpha = 0.16f)
                                    else Color(0xFF0B222C).copy(alpha = 0.90f)
                                )
                                .border(
                                    1.2.dp,
                                    if (cleared) SafeEmerald else Color(0xFF5CE1E6).copy(alpha = 0.65f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectLevel(lvlNum) }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("party_level_${lvlNum}_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = tagLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (cleared) SafeEmerald else Color(0xFF5CE1E6)
                                )
                                if (cleared) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Cleared",
                                        tint = SafeEmerald,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = BoneWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // FEATURED: CH. 12 CRIMSON BLOOD STAIRWELL (MULTI-FLOOR B1 / 1F / 2F)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(DeepWine.copy(alpha = 0.92f), CorridorCharcoal.copy(alpha = 0.95f))
                        )
                    )
                    .border(
                        1.3.dp,
                        if (progress.levelRecords[12]?.completed == true) SafeEmerald else BrightScarlet.copy(alpha = 0.85f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectLevel(12) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("terrifier_stairwell_card")
            ) {
                KillerPortraitImage(
                    killer = KillerType.SAW_MIME,
                    contentDescription = "Silent Harlequin",
                    contentScale = ContentScale.Crop,
                    textureVersion = textureVersion,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, FlickerAmber, RoundedCornerShape(6.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NEW • CH. 12",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = VoidBlack,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(FlickerAmber)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                        Text(
                            text = "B1 • 1F • 2F 3D STAIRS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = Color(0xFF5CE1E6)
                        )
                    }
                    Text(
                        text = "CRIMSON BLOOD STAIRWELL",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play Chapter 12", tint = FlickerAmber, modifier = Modifier.size(22.dp))
            }

            // Featured USA Horror Granny Chapter 28 Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF2B1038).copy(alpha = 0.94f), CorridorCharcoal.copy(alpha = 0.95f))
                        )
                    )
                    .border(
                        1.3.dp,
                        if (progress.levelRecords[28]?.completed == true) SafeEmerald else Color(0xFFC084FC).copy(alpha = 0.90f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectLevel(28) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("old_martha_card")
            ) {
                KillerPortraitImage(
                    killer = KillerType.OLD_MARTHA,
                    contentDescription = "Old Martha",
                    contentScale = ContentScale.Crop,
                    textureVersion = textureVersion,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFFC084FC), RoundedCornerShape(6.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NEW • CH. 28",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = VoidBlack,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFC084FC))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                        Text(
                            text = "AMBUSH • MANNEQUIN HALL",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = FlickerAmber
                        )
                    }
                    Text(
                        text = "OLD MARTHA'S HOUSE (GRANNY)",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play Chapter 28", tint = Color(0xFFC084FC), modifier = Modifier.size(22.dp))
            }

            // Featured USA Graveyard & Crypt Chapter 29 Card (Halloween + IT + Harlequin + Granny)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0E1D2E).copy(alpha = 0.95f), CorridorCharcoal.copy(alpha = 0.96f))
                        )
                    )
                    .border(
                        1.3.dp,
                        if (progress.levelRecords[29]?.completed == true) SafeEmerald else Color(0xFF5CE1E6).copy(alpha = 0.88f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectLevel(29) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("graveyard_crypt_card")
            ) {
                KillerPortraitImage(
                    killer = KillerType.RED_CLOWN,
                    contentDescription = "Blackwood Graveyard",
                    contentScale = ContentScale.Crop,
                    textureVersion = textureVersion,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFF5CE1E6), RoundedCornerShape(6.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NEW • CH. 29",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = VoidBlack,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF5CE1E6))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                        Text(
                            text = "GRAVEYARD • BALLOON • CRYPT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = FlickerAmber
                        )
                    }
                    Text(
                        text = "BLACKWOOD GRAVEYARD (4 KILLERS)",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play Chapter 29", tint = Color(0xFF5CE1E6), modifier = Modifier.size(22.dp))
            }

            // 1-Tap Gun Shooter Quick Launch Card (so players never miss shooting mode!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(BloodCrimson.copy(alpha = 0.94f), Color(0xFF38090C).copy(alpha = 0.96f))
                        )
                    )
                    .border(1.4.dp, FlickerAmber, RoundedCornerShape(10.dp))
                    .clickable {
                        onUpdateSettings(settings.copy(selectedMode = GameMode.HORROR_SHOOTER))
                        onSelectLevel(29)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("quick_shooter_card")
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PLAY GUN SHOOTER • KILL ALL HORRORS",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Loaded Shotgun + Flare + Taser • Graveyard Arena",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = FlickerAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Launch Gun Shooter", tint = FlickerAmber, modifier = Modifier.size(22.dp))
            }

            // Game Mode Selector (All 6 Modes across two clean accessible 48dp rows)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("GAME MODE", style = MaterialTheme.typography.labelSmall, color = FlickerAmber, letterSpacing = 1.5.sp)
                val row1 = listOf(GameMode.STORY, GameMode.SURVIVAL, GameMode.CUSTOM_NIGHTMARE)
                val row2 = listOf(GameMode.NIGHTMARE, GameMode.FREE_EXPLORE, GameMode.HORROR_SHOOTER)
                for (rowModes in listOf(row1, row2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowModes.forEach { m ->
                            val active = settings.selectedMode == m
                            val shortLabel = when (m) {
                                GameMode.STORY -> "STORY"
                                GameMode.SURVIVAL -> "SURVIVAL"
                                GameMode.CUSTOM_NIGHTMARE -> "CUSTOM (1-5)"
                                GameMode.NIGHTMARE -> "NIGHTMARE"
                                GameMode.FREE_EXPLORE -> "FREE EXPLORE"
                                GameMode.HORROR_SHOOTER -> "SHOOTER"
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) FlickerAmber else RustSurface.copy(alpha = 0.88f))
                                    .border(1.dp, if (active) FlickerAmber else MutedStone.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdateSettings(settings.copy(selectedMode = m)) }
                                    .testTag("mode_${m.name.lowercase()}")
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                    color = if (active) VoidBlack else BoneWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Custom Nightmare Live Killer Roster Picker (shown when CUSTOM_NIGHTMARE is selected!)
            if (settings.selectedMode == GameMode.CUSTOM_NIGHTMARE) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CorridorCharcoal.copy(alpha = 0.92f)),
                    border = BorderStroke(1.2.dp, BrightScarlet.copy(alpha = 0.78f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "CUSTOM KILLER ROSTER (TAP 1–5)",
                                style = MaterialTheme.typography.labelSmall,
                                color = FlickerAmber
                            )
                            Text(
                                "${settings.customKillerRoster.size}/5 ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightScarlet
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(killers) { k ->
                                val selected = k in settings.customKillerRoster
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) BloodCrimson else RustSurface)
                                        .border(1.dp, if (selected) FlickerAmber else MutedStone.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            val next = settings.customKillerRoster.toMutableSet()
                                            if (selected) {
                                                if (next.size > 1) next.remove(k)
                                            } else if (next.size < 5) {
                                                next.add(k)
                                            }
                                            onUpdateSettings(settings.copy(customKillerRoster = next))
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("custom_roster_chip_${k.id}")
                                ) {
                                    Text(
                                        text = if (selected) "✓ ${k.displayName}" else k.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (selected) BoneWhite else AshGray,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Difficulty Selector (4-pill accessible 48dp row)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DIFFICULTY", style = MaterialTheme.typography.labelSmall, color = AshGray, letterSpacing = 1.5.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Difficulty.entries.forEach { d ->
                        val active = settings.selectedDifficulty == d
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) BloodCrimson else CorridorCharcoal.copy(alpha = 0.88f))
                                .border(1.dp, if (active) BrightScarlet else MutedStone.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .clickable { onUpdateSettings(settings.copy(selectedDifficulty = d)) }
                                .testTag("diff_${d.name.lowercase()}")
                        ) {
                            Text(
                                text = d.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (active) BoneWhite else AshGray,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Horizontal Scrollable 11-Killer Nightmare Roster Portrait Strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "12 NIGHTMARE KILLERS (SWIPE →)",
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickerAmber,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${progress.collectedDocIds.size}/${LevelCatalog.allDocuments.size} CLUES",
                        style = MaterialTheme.typography.labelSmall,
                        color = SafeEmerald,
                        maxLines = 1
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 34.dp)
                    ) {
                        items(killers) { k ->
                            val isCustomImg = remember(k.id, textureVersion) {
                                CustomKillerTextureStore.hasCustomImage(context, k.id)
                            }
                            val inRoster = k in settings.customKillerRoster
                            Box(
                                modifier = Modifier
                                    .width(98.dp)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.3.dp,
                                        if (inRoster) FlickerAmber else BloodCrimson.copy(alpha = 0.72f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onDossierClick() }
                            ) {
                                KillerPortraitImage(
                                    killer = k,
                                    contentDescription = k.displayName,
                                    contentScale = ContentScale.Crop,
                                    textureVersion = textureVersion,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, VoidBlack.copy(alpha = 0.90f))
                                            )
                                        )
                                )
                                if (isCustomImg) {
                                    Text(
                                        text = "PHOTO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = VoidBlack,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(SafeEmerald)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.BottomStart).padding(7.dp)
                                ) {
                                    Text(
                                        text = k.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.0.sp),
                                        color = BoneWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (inRoster) "ROSTER #${k.id}" else "SUBJECT #${k.id}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        color = FlickerAmber
                                    )
                                }
                            }
                        }
                    }
                    // Smooth right-edge fade so horizontal scroll peek never looks broken or sliced
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(34.dp)
                            .height(132.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, VoidBlack.copy(alpha = 0.90f))
                                )
                            )
                    )
                }
            }

            // 2x2 Navigation Grid + Settings Button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuTileButton("CHAPTERS", Icons.Filled.ViewList, Modifier.weight(1f), "chapters_button", onChaptersClick)
                    MenuTileButton("JOURNALIST", Icons.Filled.Person, Modifier.weight(1f), "protagonist_button", onProtagonistClick)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuTileButton("STALKERS", Icons.Filled.MenuBook, Modifier.weight(1f), "dossier_button", onDossierClick)
                    MenuTileButton("CASE FILES", Icons.Filled.Description, Modifier.weight(1f), "archives_button", onArchivesClick)
                }
                OutlinedButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_icon_button"),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MutedStone.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RustSurface.copy(alpha = 0.84f),
                        contentColor = BoneWhite
                    )
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("GRAPHICS, 3D AUDIO & CONTROLS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp).testTag(tag),
        contentPadding = PaddingValues(horizontal = 10.dp),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MutedStone.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RustSurface.copy(alpha = 0.85f),
            contentColor = BoneWhite
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp), maxLines = 1)
    }
}

@Composable
fun ChapterSelectScreen(
    settings: GameSettings,
    progress: PlayerProgressState,
    textureVersion: Int = 0,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showMainEpisodes by remember { mutableStateOf(true) }
    val visibleLevels = if (showMainEpisodes) LevelCatalog.masterEpisodes else LevelCatalog.classicChapters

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
                        modifier = Modifier.size(48.dp).testTag("chapters_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoneWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (showMainEpisodes) "10 MAIN EPISODES (EP. 1–10)" else "CLASSIC & COASTAL (CH. 1–17)",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BoneWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${settings.selectedMode.displayName} • ${settings.selectedDifficulty.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlickerAmber
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showMainEpisodes) BloodCrimson else RustSurface)
                            .border(1.dp, if (showMainEpisodes) FlickerAmber else MutedStone.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable { showMainEpisodes = true }
                            .testTag("tab_master_episodes")
                    ) {
                        Text("10 HORROR EPISODES", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = BoneWhite)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!showMainEpisodes) BloodCrimson else RustSurface)
                            .border(1.dp, if (!showMainEpisodes) FlickerAmber else MutedStone.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable { showMainEpisodes = false }
                            .testTag("tab_classic_chapters")
                    ) {
                        Text("BONUS CH. 1–17", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = BoneWhite)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visibleLevels) { level ->
                ChapterCard(
                    level = level,
                    record = progress.levelRecords[level.levelNumber],
                    textureVersion = textureVersion,
                    onPlay = { onSelectLevel(level.levelNumber) }
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ChapterCard(
    level: LevelConfig,
    record: LevelRecord?,
    textureVersion: Int = 0,
    onPlay: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${level.levelNumber}")
            .clickable { onPlay() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
        border = BorderStroke(
            width = 1.2.dp,
            color = when {
                record?.truthEndingUnlocked == true -> FlickerAmber
                record?.completed == true -> SafeEmerald.copy(alpha = 0.7f)
                else -> BloodCrimson.copy(alpha = 0.55f)
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(82.dp).height(112.dp).clip(RoundedCornerShape(8.dp))
            ) {
                KillerPortraitImage(
                    killer = level.primaryKiller,
                    contentDescription = level.primaryKiller.displayName,
                    contentScale = ContentScale.Crop,
                    textureVersion = textureVersion,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, VoidBlack.copy(alpha = 0.82f))))
                )
                Text(
                    text = if (level.episodeNumber != null) "EP ${level.episodeNumber}" else "CH ${level.levelNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoneWhite,
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = level.difficultyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (level.levelNumber >= 6) BrightScarlet else FlickerAmber,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RustSurface)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    if (level.isMultiFloor) {
                        Text(
                            text = "${level.effectiveFloors.size} FLOORS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF5CE1E6),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0B222C))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (record?.truthEndingUnlocked == true) {
                        Icon(Icons.Filled.Star, contentDescription = "Truth Ending", tint = FlickerAmber, modifier = Modifier.size(15.dp))
                    } else if (record?.completed == true) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Escaped", tint = SafeEmerald, modifier = Modifier.size(15.dp))
                    }
                    record?.bestTimeSeconds?.let {
                        Text(formatTime(it), style = MaterialTheme.typography.labelSmall, color = SafeEmerald)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(level.title, style = MaterialTheme.typography.titleMedium, color = BoneWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${level.subtitle} • ${level.primaryKiller.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightScarlet,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    level.briefing,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = AshGray,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StalkerDossierScreen(
    settings: GameSettings,
    textureVersion: Int = 0,
    onUpdateSettings: (GameSettings) -> Unit,
    onKillerTextureChanged: () -> Unit,
    onHuntKiller: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var pendingUploadKiller by remember { mutableStateOf<KillerType?>(null) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingUploadKiller
        if (uri != null && target != null) {
            if (CustomKillerTextureStore.saveCustomKillerImage(context, target.id, uri)) {
                onKillerTextureChanged()
            }
        }
        pendingUploadKiller = null
    }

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
                    modifier = Modifier.size(48.dp).testTag("dossier_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoneWhite)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("12 KILLERS & CUSTOM LAB", style = MaterialTheme.typography.headlineSmall, color = BoneWhite)
                    Text(
                        "Custom Nightmare (${settings.customKillerRoster.size}/5 active) • Upload your own 3D killer photos",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = FlickerAmber
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(KillerType.entries) { killer ->
                val inRoster = killer in settings.customKillerRoster
                val hasCustomPhoto = remember(killer.id, textureVersion) {
                    CustomKillerTextureStore.hasCustomImage(context, killer.id)
                }
                val playChapter = when (killer) {
                    KillerType.HOLLOW_MASK -> 18
                    KillerType.JASON_VOORHEES -> 19
                    KillerType.FURNACE_CLAW -> 20
                    KillerType.STITCHED_DOLL -> 21
                    KillerType.LEATHERFACE -> 22
                    KillerType.VALAK -> 23
                    KillerType.RED_CLOWN -> 24
                    KillerType.THE_SHROUD -> 25
                    KillerType.SAW_MIME -> 26
                    KillerType.SANTA_MIME -> 14
                    KillerType.ANNABELLE -> 8
                    KillerType.OLD_MARTHA -> 28
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
                    border = BorderStroke(
                        1.2.dp,
                        if (inRoster) FlickerAmber.copy(alpha = 0.85f) else BloodCrimson.copy(alpha = 0.55f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KillerPortraitImage(
                                killer = killer,
                                contentDescription = killer.displayName,
                                contentScale = ContentScale.Crop,
                                textureVersion = textureVersion,
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, BloodCrimson, RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "SUBJECT #${killer.id.toString().padStart(2, '0')} • DOOR DMG ${killer.doorBreakPower.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlickerAmber
                                )
                                Text(killer.displayName, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                Text("Weapon: ${killer.weapon}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = AshGray)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TagChip(if (killer.strobeVulnerable) "STROBE STUN" else "STROBE IMMUNE", if (killer.strobeVulnerable) SafeEmerald else BrightScarlet)
                                    if (hasCustomPhoto) TagChip("CUSTOM 3D", SafeEmerald)
                                    else if (killer.speakAloud) TagChip("VOICED", FlickerAmber)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MutedStone.copy(alpha = 0.25f))
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "\"${killer.spotDialogues.first()}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
                                color = BoneWhite
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = BrightScarlet, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(killer.ambushBehavior, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = AshGray)
                        }
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(killer.survivalTip, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = SafeEmerald)
                        }
                        Spacer(Modifier.height(10.dp))

                        // Custom 3D Photo Uploader + Custom Nightmare Roster Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = settings.customKillerRoster.toMutableSet()
                                    if (inRoster) {
                                        if (next.size > 1) next.remove(killer)
                                    } else if (next.size < 5) {
                                        next.add(killer)
                                    }
                                    onUpdateSettings(settings.copy(customKillerRoster = next))
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("dossier_roster_${killer.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                border = BorderStroke(1.dp, if (inRoster) FlickerAmber else MutedStone),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (inRoster) FlickerAmber.copy(alpha = 0.22f) else RustSurface,
                                    contentColor = if (inRoster) FlickerAmber else BoneWhite
                                )
                            ) {
                                Text(
                                    if (inRoster) "✓ IN CUSTOM (${settings.customKillerRoster.size}/5)" else "+ CUSTOM ROSTER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    pendingUploadKiller = killer
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("dossier_upload_${killer.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                border = BorderStroke(1.dp, SafeEmerald.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = RustSurface,
                                    contentColor = SafeEmerald
                                )
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("UPLOAD PHOTO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), maxLines = 1)
                            }

                            if (hasCustomPhoto) {
                                IconButton(
                                    onClick = {
                                        CustomKillerTextureStore.clearCustomKillerImage(context, killer.id)
                                        onKillerTextureChanged()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DeepWine)
                                        .testTag("dossier_reset_${killer.id}")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset Photo", tint = BoneWhite)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onHuntKiller(playChapter) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dossier_play_${killer.id}"),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepWine)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (killer) {
                                    KillerType.HOLLOW_MASK -> "HUNT IN EPISODE 1 • THE SILENT STALKER"
                                    KillerType.JASON_VOORHEES -> "HUNT IN EPISODE 2 • SUDDEN AMBUSH"
                                    KillerType.FURNACE_CLAW -> "HUNT IN EPISODE 3 • SLOW PURSUIT"
                                    KillerType.STITCHED_DOLL -> "HUNT IN EPISODE 4 • UNEXPECTED"
                                    KillerType.LEATHERFACE -> "HUNT IN EPISODE 5 • DOOR BREAK"
                                    KillerType.VALAK -> "HUNT IN EPISODE 6 • HAUNTED PRESENCE"
                                    KillerType.RED_CLOWN -> "HUNT IN EPISODE 7 • PSYCHOLOGICAL"
                                    KillerType.THE_SHROUD -> "HUNT IN EPISODE 8 • SMART HUNTER"
                                    KillerType.SAW_MIME -> "HUNT IN EPISODE 9 • UNPREDICTABLE"
                                    KillerType.SANTA_MIME -> "HUNT IN FROSTBITE MOTEL (CH. 14)"
                                    KillerType.ANNABELLE -> "HUNT IN NIGHTMARE HOLLOW (CH. 8)"
                                    KillerType.OLD_MARTHA -> "HUNT IN OLD MARTHA'S HOUSE (CH. 28)"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TagChip(label: String, tint: Color) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
        color = tint,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(0.8.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
    onBack: () -> Unit,
    title: String = "SETTINGS"
) {
    BackHandler(onBack = onBack)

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
                    modifier = Modifier.size(48.dp).testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoneWhite)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = BoneWhite)
                    Text("Graphics, 3D Audio & Portrait Controls", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = AshGray)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("GRAPHICS & DISPLAY", style = MaterialTheme.typography.labelLarge, color = FlickerAmber)

            Card(
                colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
                border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("GRAPHICS QUALITY PRESET", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = BoneWhite)
                    Text("Adjusts dynamic point lights, rain/dust particles & shadows", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp), color = AshGray)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val active = settings.graphicsQuality == q
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) FlickerAmber else RustSurface)
                                    .border(1.dp, if (active) FlickerAmber else MutedStone.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdate(settings.copy(graphicsQuality = q)) }
                                    .testTag("gfx_${q.name.lowercase()}")
                            ) {
                                Text(
                                    text = q.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) VoidBlack else BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            SliderSettingCard(
                title = "BRIGHTNESS / GAMMA (${(settings.brightnessBoost * 100).toInt()}%)",
                value = settings.brightnessBoost,
                range = 0.75f..1.85f,
                accent = FlickerAmber,
                onValueChange = { onUpdate(settings.copy(brightnessBoost = it)) }
            )

            Spacer(Modifier.height(4.dp))
            Text("3D AUDIO & VOICE", style = MaterialTheme.typography.labelLarge, color = FlickerAmber)

            SliderSettingCard(
                title = "3D SFX, VOICE & DOOR SIEGE (${(settings.sfxVolume * 100).toInt()}%)",
                value = settings.sfxVolume,
                range = 0f..1f,
                accent = BrightScarlet,
                onValueChange = { onUpdate(settings.copy(sfxVolume = it)) }
            )
            SliderSettingCard(
                title = "AMBIENCE & STORM MUSIC (${(settings.musicVolume * 100).toInt()}%)",
                value = settings.musicVolume,
                range = 0f..1f,
                accent = FlickerAmber,
                onValueChange = { onUpdate(settings.copy(musicVolume = it)) }
            )

            SettingToggleRow(
                title = "MASTER 3D STEREO AUDIO",
                subtitle = "Spatial stereo footsteps, door bangs, screams & heartbeat",
                checked = settings.soundEnabled,
                onCheckedChange = { onUpdate(settings.copy(soundEnabled = it)) },
                tag = "toggle_sound"
            )
            SettingToggleRow(
                title = "KILLER VOICE DIALOGUE",
                subtitle = "Spoken creepy voice lines & horror subtitles",
                checked = settings.voiceDialogueEnabled,
                onCheckedChange = { onUpdate(settings.copy(voiceDialogueEnabled = it)) },
                tag = "toggle_voice"
            )

            Spacer(Modifier.height(4.dp))
            Text("CONTROLS & SCREEN ORIENTATION", style = MaterialTheme.typography.labelLarge, color = FlickerAmber)

            Card(
                colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
                border = BorderStroke(1.dp, FlickerAmber.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("SCREEN ORIENTATION", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = BoneWhite)
                    Text("Play horizontally like Free Fire or vertically one-handed", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp), color = AshGray)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.example.data.ScreenOrientationMode.entries.forEach { mode ->
                            val active = settings.screenOrientation == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) FlickerAmber else RustSurface)
                                    .border(1.dp, if (active) FlickerAmber else MutedStone.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdate(settings.copy(screenOrientation = mode)) }
                                    .testTag("orientation_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) VoidBlack else BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            SliderSettingCard(
                title = "CAMERA LOOK SENSITIVITY (${String.format("%.1fx", settings.lookSensitivity)})",
                value = settings.lookSensitivity,
                range = 0.5f..2.2f,
                accent = BrightScarlet,
                onValueChange = { onUpdate(settings.copy(lookSensitivity = it)) }
            )

            SliderSettingCard(
                title = "TOUCH HUD SCALE (${(settings.controlScale * 100).toInt()}%)",
                value = settings.controlScale,
                range = 0.85f..1.20f,
                accent = SafeEmerald,
                onValueChange = { onUpdate(settings.copy(controlScale = it)) }
            )

            SettingToggleRow(
                title = "1-HIT JUMPSCARE (VIDEO STYLE)",
                subtitle = "One sudden killer grab = instant scream & Game Over (disable for multi-hit)",
                checked = settings.oneHitJumpscare,
                onCheckedChange = { onUpdate(settings.copy(oneHitJumpscare = it)) },
                tag = "toggle_one_hit"
            )
            SettingToggleRow(
                title = "SUBTITLES & POPUP TEXT",
                subtitle = "Hide story captions & killer alerts for a clean full-screen horror view",
                checked = settings.showSubtitles,
                onCheckedChange = { onUpdate(settings.copy(showSubtitles = it)) },
                tag = "toggle_subtitles"
            )
            SettingToggleRow(
                title = "CREATOR MODE (CLEAN REC)",
                subtitle = "Hides buttons & HUD bars, leaving only VHS REC frame for Shorts / Reels",
                checked = settings.creatorMode,
                onCheckedChange = { onUpdate(settings.copy(creatorMode = it)) },
                tag = "toggle_creator_mode"
            )
            SettingToggleRow(
                title = "VHS CAMCORDER HUD",
                subtitle = "Found-footage REC frame, compass & live ECG pulse",
                checked = settings.vhsCameraOverlay,
                onCheckedChange = { onUpdate(settings.copy(vhsCameraOverlay = it)) },
                tag = "toggle_vhs"
            )
            SettingToggleRow(
                title = "BLACKWOOD FLOORPLAN RADAR",
                subtitle = "Shows rooms, doors, clues, keys, lockers & exit gate",
                checked = settings.showMinimapHint,
                onCheckedChange = { onUpdate(settings.copy(showMinimapHint = it)) },
                tag = "toggle_radar"
            )
            SettingToggleRow(
                title = "HAPTIC SHOCK VIBRATION",
                subtitle = "Vibration on door bangs, smashes & killer attacks",
                checked = settings.hapticsEnabled,
                onCheckedChange = { onUpdate(settings.copy(hapticsEnabled = it)) },
                tag = "toggle_haptics"
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SliderSettingCard(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
        border = BorderStroke(1.dp, MutedStone.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = BoneWhite)
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
        border = BorderStroke(1.dp, MutedStone.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), color = BoneWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp), color = AshGray)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag),
                colors = SwitchDefaults.colors(checkedThumbColor = BoneWhite, checkedTrackColor = BloodCrimson)
            )
        }
    }
}

fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
