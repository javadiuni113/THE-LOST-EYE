package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.SaveData
import com.example.game.story.StoryRepository
import com.example.ui.l10n
import com.example.ui.localizeCheckpoint
import com.example.ui.theme.AgedParchment
import com.example.ui.theme.AshFog
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonRibbon
import com.example.ui.theme.ManorCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.WeatheredBorder
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    isFa: Boolean,
    savedGame: SaveData?,
    onToggleLanguage: () -> Unit,
    onStartNewGame: (Int) -> Unit,
    onContinueGame: () -> Unit,
    onOpenCompanion: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenAbout: () -> Unit,
    onExitApp: () -> Unit
) {
    var showChapterDialog by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "dustMotes")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_hallway_1798020597209),
            contentDescription = stringResource(id = R.string.cd_menu_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.78f),
                            ObsidianVoid.copy(alpha = 0.42f),
                            ObsidianVoid.copy(alpha = 0.88f),
                            ObsidianVoid.copy(alpha = 0.97f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 22) {
                val seed = i * 37.3f
                val x = ((seed * 19f + sin(drift * 6.28f + i) * 32f) % size.width + size.width) % size.width
                val y = ((seed * 41f - drift * size.height * 0.45f) % size.height + size.height) % size.height
                val alpha = 0.08f + (i % 4) * 0.05f
                drawCircle(
                    color = AgedParchment.copy(alpha = alpha),
                    radius = (1.5f + (i % 3)).dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with quick bilingual FA / EN switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CrimsonRibbon.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, CrimsonRibbon.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = l10n(isFa, "نسخه کامل سه‌بعدی • ۶ مرحله • v2.0", "Full 3D Edition • 6 Chapters • v2.0"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AgedParchment,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                OutlinedButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.height(48.dp).testTag("menu_language_toggle"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ManorCard.copy(alpha = 0.85f),
                        contentColor = TarnishedBrass
                    ),
                    border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "English" else "فارسی",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Gothic Title Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(
                    text = "THE LOST EYE",
                    style = MaterialTheme.typography.displayLarge,
                    color = AgedParchment,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = l10n(isFa, "چشم گمشده", "A Psychological Horror Experience"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TarnishedBrass,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = l10n(
                        isFa,
                        "«بعضی چیزها را فقط با چشمی که از دست داده‌ای می‌توان دید...»",
                        "\"Some things can only be seen through the eye you lost...\""
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshFog,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 360.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Menu Actions
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (savedGame != null) {
                    Button(
                        onClick = onContinueGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("continue_game_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRibbon,
                            contentColor = AgedParchment
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = l10n(isFa, "ادامه بازی", "Continue Game"),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = localizeCheckpoint(isFa, savedGame.checkpointNameFa),
                                style = MaterialTheme.typography.labelSmall,
                                color = AgedParchment.copy(alpha = 0.82f)
                            )
                        }
                    }
                }

                Button(
                    onClick = { onStartNewGame(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_game_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (savedGame == null) CrimsonRibbon else ManorCard.copy(alpha = 0.92f),
                        contentColor = AgedParchment
                    ),
                    border = BorderStroke(1.dp, if (savedGame == null) CrimsonGlow else WeatheredBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        if (savedGame == null) Icons.Filled.PlayArrow else Icons.Filled.Replay,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (savedGame == null) l10n(isFa, "شروع بازی", "Start Game") else l10n(isFa, "شروع بازی جدید", "New Game"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                MenuSecondaryButton(
                    text = l10n(isFa, "انتخاب مرحله (۶ مرحله کامل)", "Chapter Select (All 6 Chapters)"),
                    icon = Icons.Filled.ViewList,
                    testTag = "chapter_select_button",
                    onClick = { showChapterDialog = true }
                )

                OutlinedButton(
                    onClick = onOpenCompanion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("companion_hub_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ManorCard.copy(alpha = 0.86f),
                        contentColor = TarnishedBrass
                    ),
                    border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Filled.Book, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = l10n(isFa, "بخش همراه (THE LOST EYE Companion)", "THE LOST EYE Companion"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                HorizontalDivider(
                    color = WeatheredBorder.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuCompactButton(
                        text = l10n(isFa, "تنظیمات", "Settings"),
                        icon = Icons.Filled.Settings,
                        testTag = "settings_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings
                    )
                    MenuCompactButton(
                        text = l10n(isFa, "راهنمای کنترل‌ها", "Controls"),
                        icon = Icons.Filled.Gamepad,
                        testTag = "controls_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenControls
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuCompactButton(
                        text = l10n(isFa, "درباره بازی", "About"),
                        icon = Icons.Filled.Info,
                        testTag = "about_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAbout
                    )
                    MenuCompactButton(
                        text = l10n(isFa, "خروج", "Exit"),
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        testTag = "exit_button",
                        modifier = Modifier.weight(1f),
                        onClick = onExitApp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = l10n(
                    isFa,
                    "آفلاین • تک‌نفره • دوزبانه (فارسی/EN) • OpenGL ES 3.0",
                    "Offline • Single-Player • Bilingual (EN/FA) • OpenGL ES 3.0"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = AshFog.copy(alpha = 0.8f)
            )
        }
    }

    if (showChapterDialog) {
        AlertDialog(
            onDismissRequest = { showChapterDialog = false },
            containerColor = ManorCard,
            titleContentColor = AgedParchment,
            textContentColor = AgedParchment,
            title = {
                Text(l10n(isFa, "انتخاب مرحله (۱ تا ۶)", "Select Chapter (1–6)"), style = MaterialTheme.typography.headlineMedium)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    StoryRepository.chapters.forEach { chapter ->
                        val isPlayableNow = chapter.playableInSlice
                        Surface(
                            color = if (isPlayableNow) ObsidianVoid.copy(alpha = 0.7f) else ObsidianVoid.copy(alpha = 0.35f),
                            border = BorderStroke(
                                1.dp,
                                if (isPlayableNow) TarnishedBrass.copy(alpha = 0.7f) else WeatheredBorder.copy(alpha = 0.4f)
                            ),
                            shape = MaterialTheme.shapes.small,
                            onClick = {
                                if (isPlayableNow) {
                                    showChapterDialog = false
                                    onStartNewGame(chapter.id)
                                }
                            },
                            enabled = isPlayableNow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chapter.title(isFa),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isPlayableNow) AgedParchment else AshFog
                                    )
                                    Text(
                                        text = chapter.summary(isFa),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AshFog
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isPlayableNow) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                                    contentDescription = if (isPlayableNow) l10n(isFa, "شروع مرحله", "Play chapter") else l10n(isFa, "قفل‌شده", "Locked"),
                                    tint = if (isPlayableNow) TarnishedBrass else AshFog,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChapterDialog = false }) {
                    Text(l10n(isFa, "بستن", "Close"), color = TarnishedBrass, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun MenuSecondaryButton(
    text: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag(testTag),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ManorCard.copy(alpha = 0.78f),
            contentColor = AgedParchment
        ),
        border = BorderStroke(1.dp, WeatheredBorder),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun MenuCompactButton(
    text: String,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ManorCard.copy(alpha = 0.76f),
            contentColor = AgedParchment
        ),
        border = BorderStroke(1.dp, WeatheredBorder.copy(alpha = 0.8f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
