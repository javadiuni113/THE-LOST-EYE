package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.SaveData
import com.example.game.story.StoryRepository
import com.example.ui.l10n
import com.example.ui.localizeCheckpoint
import com.example.ui.theme.AgedParchment
import com.example.ui.theme.AshFog
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonRibbon
import com.example.ui.theme.DeepBloodVelvet
import com.example.ui.theme.DustyIvory
import com.example.ui.theme.ManorCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.WeatheredBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionScreen(
    isFa: Boolean,
    savedGame: SaveData?,
    onBack: () -> Unit,
    onLaunchGame: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var revealSpoilers by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CharcoalSurface,
                    titleContentColor = AgedParchment
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("companion_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = l10n(isFa, "بازگشت", "Back"),
                            tint = AgedParchment
                        )
                    }
                },
                title = {
                    Column {
                        Text("THE LOST EYE Companion", style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                        Text(
                            text = l10n(isFa, "اپلیکیشن همراه و دفترچه اسرار • کاملاً آفلاین", "Companion App & Mystery Codex • 100% Offline"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AshFog
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("companion_settings_button")) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = l10n(isFa, "تنظیمات", "Settings"),
                            tint = AgedParchment
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CharcoalSurface,
                contentColor = AgedParchment
            ) {
                val navItems = listOf(
                    Triple(0, l10n(isFa, "داشبورد", "Dashboard"), Icons.Filled.Dashboard),
                    Triple(1, l10n(isFa, "داستان و شخصیت‌ها", "Story & Cast"), Icons.Filled.People),
                    Triple(2, l10n(isFa, "دفترچه سرنخ‌ها", "Clues"), Icons.Filled.AutoStories),
                    Triple(3, l10n(isFa, "پشت‌صحنه و فنی", "Behind Scenes"), Icons.Filled.Build)
                )
                navItems.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TarnishedBrass,
                            selectedTextColor = TarnishedBrass,
                            indicatorColor = DeepBloodVelvet,
                            unselectedIconColor = AshFog,
                            unselectedTextColor = AshFog
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> CompanionDashboardTab(isFa = isFa, savedGame = savedGame, onLaunchGame = onLaunchGame)
                1 -> CompanionStoryAndCharactersTab(isFa = isFa)
                2 -> CompanionCluesNotebookTab(
                    isFa = isFa,
                    savedGame = savedGame,
                    revealSpoilers = revealSpoilers,
                    onToggleSpoilers = { revealSpoilers = !revealSpoilers }
                )
                3 -> CompanionBehindTheScenesTab(isFa = isFa)
            }
        }
    }
}

@Composable
private fun CompanionDashboardTab(
    isFa: Boolean,
    savedGame: SaveData?,
    onLaunchGame: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(l10n(isFa, "وضعیت پیشرفت محلی شما", "Your Local Progress"), style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    if (savedGame == null) {
                        Text(
                            text = l10n(
                                isFa,
                                "هنوز هیچ ذخیره‌ای ثبت نشده است. برای شروع ماجراجویی الی در عمارت، وارد بخش بازی سه‌بعدی شوید.",
                                "No save data yet. Launch the 3D game to begin Lily's journey inside the manor."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DustyIvory
                        )
                    } else {
                        Text(
                            text = l10n(
                                isFa,
                                "آخرین نقطه ذخیره: ${savedGame.checkpointNameFa}",
                                "Last Checkpoint: ${localizeCheckpoint(false, savedGame.checkpointNameFa)}"
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = AgedParchment
                        )
                        Text(
                            text = l10n(
                                isFa,
                                "مراحل بازشده: ${savedGame.unlockedChapters.size} از ۶ • یادداشت‌های کشف‌شده: ${savedGame.discoveredNotes.size}",
                                "Unlocked Chapters: ${savedGame.unlockedChapters.size} of 6 • Discovered Notes: ${savedGame.discoveredNotes.size}"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshFog
                        )
                    }
                    Button(
                        onClick = onLaunchGame,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("companion_launch_game_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (savedGame != null) {
                                l10n(isFa, "اجرای مستقیم بازی (ادامه ذخیره)", "Launch Game (Continue Save)")
                            } else {
                                l10n(isFa, "اجرای بازی THE LOST EYE", "Launch THE LOST EYE")
                            }
                        )
                    }
                }
            }
        }

        item {
            Text(l10n(isFa, "نقشهٔ شش مرحلهٔ عمارت", "Six Chapters of the Manor"), style = MaterialTheme.typography.titleLarge, color = AgedParchment)
        }

        items(StoryRepository.chapters) { chapter ->
            val unlocked = savedGame?.unlockedChapters?.contains(chapter.id) == true || chapter.id == 1
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, if (chapter.playableInSlice) TarnishedBrass.copy(alpha = 0.45f) else WeatheredBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(chapter.title(isFa), style = MaterialTheme.typography.titleMedium, color = AgedParchment)
                            Surface(
                                color = if (chapter.playableInSlice) DeepBloodVelvet else ObsidianVoid,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = if (chapter.playableInSlice) l10n(isFa, "قابل‌بازی", "Playable") else l10n(isFa, "برنامه‌ریزی‌شده", "Planned"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chapter.playableInSlice) TarnishedBrass else AshFog,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(chapter.summary(isFa), style = MaterialTheme.typography.bodyMedium, color = DustyIvory)
                    }
                    if (!unlocked || !chapter.playableInSlice) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.Lock, contentDescription = l10n(isFa, "قفل", "Locked"), tint = AshFog, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionStoryAndCharactersTab(isFa: Boolean) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, WeatheredBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(l10n(isFa, "معرفی داستان (بدون اسپویل)", "Story Overview (Spoiler-Free)"), style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    Text(
                        text = l10n(
                            isFa,
                            "الی، دختربچه‌ای ۹ ساله، در اتاق خواب خانه‌ای قدیمی و تاریک بیدار می‌شود در حالی که خاطره‌ای از چگونگی آمدنش ندارد. یکی از چشم‌های او درون صورت عروسکی قدیمی به نام «میبل» قرار گرفته است. میبل می‌تواند سخن بگوید، از شکاف‌های باریک عبور کند و نشانه‌هایی را ببیند که چشم عادی نمی‌بیند؛ اما آیا همیشه راست می‌گوید؟",
                            "Lily, a 9-year-old girl, wakes in the darkened bedroom of an old Gothic manor with no clear memory of how she arrived. One of her eyes has been placed inside an antique porcelain doll named Mabel. Mabel can speak, slip through narrow gaps, and perceive hidden symbols—but can she truly be trusted?"
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AgedParchment
                    )
                }
            }
        }

        item {
            Text(l10n(isFa, "شخصیت‌های کلیدی", "Key Characters"), style = MaterialTheme.typography.titleLarge, color = AgedParchment)
        }

        items(StoryRepository.characters) { character ->
            val drawableRes = when (character.id) {
                "lily" -> R.drawable.img_char_lily_1798020597343
                "mabel" -> R.drawable.img_char_mabel_1798020598171
                else -> R.drawable.img_char_watcher_1798020599113
            }
            val cdRes = when (character.id) {
                "lily" -> R.string.cd_character_lily
                "mabel" -> R.string.cd_character_mabel
                else -> R.string.cd_character_watcher
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, WeatheredBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = stringResource(id = cdRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(104.dp)
                            .height(142.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isFa) "${character.nameFa} (${character.nameEn})" else character.nameEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = TarnishedBrass
                        )
                        Text(character.role(isFa), style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                        Text(character.ageOrNature(isFa), style = MaterialTheme.typography.labelSmall, color = AshFog)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(character.summary(isFa), style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        Spacer(modifier = Modifier.height(4.dp))
                        character.traits(isFa).forEach { trait ->
                            Text("• $trait", style = MaterialTheme.typography.labelSmall, color = DustyIvory)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionCluesNotebookTab(
    isFa: Boolean,
    savedGame: SaveData?,
    revealSpoilers: Boolean,
    onToggleSpoilers: () -> Unit
) {
    val discovered = savedGame?.discoveredNotes ?: emptySet()
    val normalNotes = StoryRepository.notes.values.filter { !it.isSpoiler }
    val spoilerNotes = StoryRepository.notes.values.filter { it.isSpoiler }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(l10n(isFa, "دفترچه سرنخ‌ها و یادداشت‌ها", "Clues & Symbols Notebook"), style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
            Text(
                text = l10n(
                    isFa,
                    "یادداشت‌هایی که در حین بازی پیدا می‌کنید به‌صورت خودکار اینجا ثبت می‌شوند.",
                    "Notes discovered during gameplay are automatically archived here."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = AshFog
            )
        }

        items(normalNotes) { note ->
            val isFound = note.id in discovered
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, if (isFound) TarnishedBrass.copy(alpha = 0.6f) else WeatheredBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isFound) note.title(isFa) else l10n(
                                isFa,
                                "سرنخ کشف‌نشده (${note.locationFa})",
                                "Undiscovered Clue (${note.locationEn})"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isFound) TarnishedBrass else AshFog
                        )
                        if (!isFound) {
                            Icon(Icons.Filled.Lock, contentDescription = l10n(isFa, "قفل", "Locked"), tint = AshFog, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (isFound) {
                        Text(note.body(isFa), style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        HorizontalDivider(color = WeatheredBorder.copy(alpha = 0.6f))
                        Text(
                            text = l10n(isFa, "خلاصه سرنخ: ${note.clueSummaryFa}", "Key Clue: ${note.clueSummaryEn}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TarnishedBrass
                        )
                    } else {
                        Text(
                            text = l10n(
                                isFa,
                                "برای باز شدن این صفحه، یادداشت مربوطه را در عمارت پیدا کنید و بخوانید.",
                                "Find and read this note inside the manor to unlock its entry."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshFog
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepBloodVelvet.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, CrimsonRibbon)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonGlow)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = l10n(isFa, "هشدار اسپویل — بایگانی رازها و پایان‌ها", "Spoiler Warning — Endings & Secrets Vault"),
                            style = MaterialTheme.typography.titleMedium,
                            color = CrimsonGlow
                        )
                    }
                    Text(
                        text = l10n(
                            isFa,
                            "این بخش شامل اطلاعاتی درباره ساختار چهار پایان بازی است و به‌صورت پیش‌فرض پنهان نگه داشته شده تا تجربهٔ داستانی شما لو نرود.",
                            "This archive contains information about the four story endings and stays hidden by default to protect your playthrough."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DustyIvory
                    )
                    OutlinedButton(
                        onClick = onToggleSpoilers,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_spoilers_button"),
                        border = BorderStroke(1.dp, CrimsonGlow)
                    ) {
                        Text(
                            text = if (revealSpoilers) {
                                l10n(isFa, "پنهان کردن بخش اسپویل", "Hide Spoiler Archive")
                            } else {
                                l10n(isFa, "نمایش محتوای دارای اسپویل", "Reveal Spoiler Content")
                            },
                            color = AgedParchment
                        )
                    }

                    if (revealSpoilers) {
                        spoilerNotes.forEach { secret ->
                            HorizontalDivider(color = CrimsonRibbon.copy(alpha = 0.5f))
                            Text(secret.title(isFa), style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                            Text(secret.body(isFa), style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionBehindTheScenesTab(isFa: Boolean) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, WeatheredBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = l10n(isFa, "معماری و شفافیت فنی نسخه ۲.۰ (۶ مرحله کامل)", "Architecture & Technical Notes v2.0 (All 6 Chapters)"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TarnishedBrass
                    )
                    Text(
                        text = l10n(
                            isFa,
                            "نسخه کامل ۶ مرحله‌ای با عمارت ۶۲ متری، بافت‌های ۵۱۲×۵۱۲، مش‌های منحنی سه‌بعدی شخصیت‌ها (Sphere/Cylinder/Cone)، نورپردازی پویا با ۳ منبع نور، هوش مصنوعی چندمنطقه‌ای ناظر، ۴ پایان داستانی و رابط دوزبانه فارسی/انگلیسی به‌صورت بومی روی OpenGL ES 3.0 اجرا می‌شود.",
                            "This full 6-chapter edition runs natively on OpenGL ES 3.0 with a 62m interconnected Gothic mansion, 512×512 tiled textures, sculpted curved 3D characters (Sphere/Cylinder/Cone + Fresnel rim lighting), 3-light dynamic shading, multi-zone Watcher AI, 4 playable endings, and bilingual FA/EN UI."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgedParchment
                    )
                    Text(
                        text = l10n(
                            isFa,
                            "دسترسی‌ها: هیچ دسترسی غیرضروری به مخاطبین، مکان، میکروفون یا حافظه درخواست نمی‌شود. اجرای کامل به‌صورت آفلاین است.",
                            "Privacy: Zero unnecessary permissions (no contacts, location, microphone, or storage access). Runs 100% offline."
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = DustyIvory
                    )
                }
            }
        }

        item {
            Text(
                text = l10n(isFa, "فهرست شفاف دارایی‌ها (Placeholder / نهایی)", "Asset Manifest (Placeholder vs Final)"),
                style = MaterialTheme.typography.titleMedium,
                color = AgedParchment
            )
        }

        items(StoryRepository.placeholderAssets) { asset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, WeatheredBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(asset.category(isFa), style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                    Text(l10n(isFa, "فعلی: ${asset.assetName}", "Current: ${asset.assetName}"), style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                    Text(l10n(isFa, "وضعیت: ${asset.currentStatusFa}", "Status: ${asset.currentStatusEn}"), style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                    Text(l10n(isFa, "مسیر جایگزین نهایی: ${asset.targetFileHint}", "Target Production Asset: ${asset.targetFileHint}"), style = MaterialTheme.typography.labelSmall, color = AshFog)
                }
            }
        }
    }
}
