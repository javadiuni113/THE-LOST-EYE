package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = AgedParchment)
                    }
                },
                title = {
                    Column {
                        Text("THE LOST EYE Companion", style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                        Text("اپلیکیشن همراه و دفترچه اسرار • کاملاً آفلاین", style = MaterialTheme.typography.labelSmall, color = AshFog)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("companion_settings_button")) {
                        Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = AgedParchment)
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
                    Triple(0, "داشبورد", Icons.Filled.Dashboard),
                    Triple(1, "داستان و شخصیت‌ها", Icons.Filled.People),
                    Triple(2, "دفترچه سرنخ‌ها", Icons.Filled.AutoStories),
                    Triple(3, "پشت‌صحنه و فنی", Icons.Filled.Build)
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
                0 -> CompanionDashboardTab(savedGame = savedGame, onLaunchGame = onLaunchGame)
                1 -> CompanionStoryAndCharactersTab()
                2 -> CompanionCluesNotebookTab(
                    savedGame = savedGame,
                    revealSpoilers = revealSpoilers,
                    onToggleSpoilers = { revealSpoilers = !revealSpoilers }
                )
                3 -> CompanionBehindTheScenesTab()
            }
        }
    }
}

@Composable
private fun CompanionDashboardTab(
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
                    Text("وضعیت پیشرفت محلی شما", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    if (savedGame == null) {
                        Text(
                            text = "هنوز هیچ ذخیره‌ای ثبت نشده است. برای شروع ماجراجویی الی در عمارت، وارد بخش بازی سه‌بعدی شوید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DustyIvory
                        )
                    } else {
                        Text("آخرین نقطه ذخیره: ${savedGame.checkpointNameFa}", style = MaterialTheme.typography.bodyLarge, color = AgedParchment)
                        Text(
                            text = "مراحل بازشده: ${savedGame.unlockedChapters.size} از ۶ • یادداشت‌های کشف‌شده: ${savedGame.discoveredNotes.size}",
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
                        Text(if (savedGame != null) "اجرای مستقیم بازی (ادامه ذخیره)" else "اجرای بازی THE LOST EYE")
                    }
                }
            }
        }

        item {
            Text("نقشهٔ شش مرحلهٔ عمارت", style = MaterialTheme.typography.titleLarge, color = AgedParchment)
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
                            Text(chapter.titleFa, style = MaterialTheme.typography.titleMedium, color = AgedParchment)
                            Surface(
                                color = if (chapter.playableInSlice) DeepBloodVelvet else ObsidianVoid,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = if (chapter.playableInSlice) "قابل‌بازی" else "برنامه‌ریزی‌شده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chapter.playableInSlice) TarnishedBrass else AshFog,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(chapter.summaryFa, style = MaterialTheme.typography.bodyMedium, color = DustyIvory)
                    }
                    if (!unlocked || !chapter.playableInSlice) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.Lock, contentDescription = "قفل", tint = AshFog, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionStoryAndCharactersTab() {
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
                    Text("معرفی داستان (بدون اسپویل)", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    Text(
                        text = "الی، دختربچه‌ای ۹ ساله، در اتاق خواب خانه‌ای قدیمی و تاریک بیدار می‌شود در حالی که خاطره‌ای از چگونگی آمدنش ندارد. یکی از چشم‌های او درون صورت عروسکی قدیمی به نام «میبل» قرار گرفته است. میبل می‌تواند سخن بگوید، از شکاف‌های باریک عبور کند و نشانه‌هایی را ببیند که چشم عادی نمی‌بیند؛ اما آیا همیشه راست می‌گوید؟",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AgedParchment
                    )
                }
            }
        }

        item {
            Text("شخصیت‌های کلیدی", style = MaterialTheme.typography.titleLarge, color = AgedParchment)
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
                        Text("${character.nameFa} (${character.nameEn})", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                        Text(character.roleFa, style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                        Text(character.ageOrNatureFa, style = MaterialTheme.typography.labelSmall, color = AshFog)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(character.summaryFa, style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        Spacer(modifier = Modifier.height(4.dp))
                        character.traitsFa.forEach { trait ->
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
            Text("دفترچه سرنخ‌ها و یادداشت‌ها", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
            Text(
                text = "یادداشت‌هایی که در حین بازی پیدا می‌کنید به‌صورت خودکار اینجا ثبت می‌شوند.",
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
                            text = if (isFound) note.titleFa else "سرنخ کشف‌نشده (${note.locationFa})",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isFound) TarnishedBrass else AshFog
                        )
                        if (!isFound) {
                            Icon(Icons.Filled.Lock, contentDescription = "قفل", tint = AshFog, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (isFound) {
                        Text(note.bodyFa, style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        HorizontalDivider(color = WeatheredBorder.copy(alpha = 0.6f))
                        Text("خلاصه سرنخ: ${note.clueSummaryFa}", style = MaterialTheme.typography.labelMedium, color = TarnishedBrass)
                    } else {
                        Text("برای باز شدن این صفحه، یادداشت مربوطه را در عمارت پیدا کنید و بخوانید.", style = MaterialTheme.typography.bodyMedium, color = AshFog)
                    }
                }
            }
        }

        // Explicitly Gated Spoiler Vault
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
                        Text("هشدار اسپویل — بایگانی رازها و پایان‌ها", style = MaterialTheme.typography.titleMedium, color = CrimsonGlow)
                    }
                    Text(
                        text = "این بخش شامل اطلاعاتی درباره ساختار چهار پایان بازی است و به‌صورت پیش‌فرض پنهان نگه داشته شده تا تجربهٔ داستانی شما لو نرود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DustyIvory
                    )
                    OutlinedButton(
                        onClick = onToggleSpoilers,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_spoilers_button"),
                        border = BorderStroke(1.dp, CrimsonGlow)
                    ) {
                        Text(if (revealSpoilers) "پنهان کردن بخش اسپویل" else "نمایش محتوای دارای اسپویل", color = AgedParchment)
                    }

                    if (revealSpoilers) {
                        spoilerNotes.forEach { secret ->
                            HorizontalDivider(color = CrimsonRibbon.copy(alpha = 0.5f))
                            Text(secret.titleFa, style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                            Text(secret.bodyFa, style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionBehindTheScenesTab() {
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
                    Text("معماری و شفافیت فنی نسخه ۱.۰", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    Text(
                        text = "به دلیل محدودیت محیط Android Studio بدون موتور Unity Editor، نسخه قابل‌بازی فاز ۱ (Vertical Slice) به‌صورت بومی با Kotlin، OpenGL ES 3.0 (شیدر نور چراغ‌قوه، مه گوتیک و دید چشم میبل)، AudioTrack سنتز صدای زنده و Jetpack Compose ساخته شده تا بلافاصله روی اندروید اجرا شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgedParchment
                    )
                    Text(
                        text = "دسترسی‌ها: هیچ دسترسی غیرضروری به مخاطبین، مکان، میکروفون یا حافظه درخواست نمی‌شود. اجرای کامل به‌صورت آفلاین است.",
                        style = MaterialTheme.typography.labelMedium,
                        color = DustyIvory
                    )
                }
            }
        }

        item {
            Text("فهرست شفاف دارایی‌ها (Placeholder / نهایی)", style = MaterialTheme.typography.titleMedium, color = AgedParchment)
        }

        items(StoryRepository.placeholderAssets) { asset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, WeatheredBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(asset.categoryFa, style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                    Text("فعلی: ${asset.assetName}", style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                    Text("وضعیت: ${asset.currentStatusFa}", style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                    Text("مسیر جایگزین نهایی: ${asset.targetFileHint}", style = MaterialTheme.typography.labelSmall, color = AshFog)
                }
            }
        }
    }
}
