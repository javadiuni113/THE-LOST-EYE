package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.ui.l10n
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
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResetSave: () -> Unit,
    onBack: () -> Unit
) {
    val isFa = settings.languageFa
    var confirmResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = l10n(isFa, "بازگشت", "Back"),
                            tint = AgedParchment
                        )
                    }
                },
                title = {
                    Text(
                        l10n(isFa, "تنظیمات بازی و زبان", "Settings & Language"),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bilingual Language Switcher (Persian RTL / English LTR)
            SettingsSectionCard(title = l10n(isFa, "زبان / Language", "Language / زبان")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = isFa,
                        onClick = { onUpdateSettings { it.copy(languageFa = true) } },
                        label = { Text("فارسی (Persian)", style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRibbon,
                            selectedLabelColor = AgedParchment
                        ),
                        modifier = Modifier.weight(1f).testTag("lang_chip_fa")
                    )
                    FilterChip(
                        selected = !isFa,
                        onClick = { onUpdateSettings { it.copy(languageFa = false) } },
                        label = { Text("English", style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRibbon,
                            selectedLabelColor = AgedParchment
                        ),
                        modifier = Modifier.weight(1f).testTag("lang_chip_en")
                    )
                }
                Text(
                    text = l10n(
                        isFa,
                        "تغییر زبان بلافاصله روی منوها، دیالوگ‌ها، یادداشت‌ها، معماها و اپ همراه اعمال و ذخیره می‌شود.",
                        "Language changes immediately across menus, HUD, dialogues, lore notes, puzzles, and the Companion hub."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = AshFog
                )
            }

            // Audio Sliders
            SettingsSectionCard(title = l10n(isFa, "صداگذاری (Audio)", "Audio")) {
                SettingSliderRow(l10n(isFa, "صدای کلی (Master)", "Master Volume"), settings.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                SettingSliderRow(l10n(isFa, "موسیقی و فضای محیط (Music)", "Music & Ambience"), settings.musicVolume) { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                SettingSliderRow(l10n(isFa, "جلوه‌های صوتی (SFX)", "Sound Effects (SFX)"), settings.sfxVolume) { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                SettingSliderRow(l10n(isFa, "صدای میبل و دیالوگ (Voice)", "Mabel & Voice"), settings.voiceVolume) { v -> onUpdateSettings { it.copy(voiceVolume = v) } }
            }

            // Touch Controls
            SettingsSectionCard(title = l10n(isFa, "کنترل لمسی و دوربین", "Touch Controls & Camera")) {
                SettingSliderRow(
                    label = l10n(isFa, "حساسیت دوربین", "Camera Sensitivity"),
                    value = settings.cameraSensitivity,
                    range = 0.4f..2.0f,
                    valueLabel = "${(settings.cameraSensitivity * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } }

                SettingSliderRow(
                    label = l10n(isFa, "اندازه دکمه‌های لمسی", "Touch Button Scale"),
                    value = settings.controlScale,
                    range = 0.85f..1.25f,
                    valueLabel = "${(settings.controlScale * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(controlScale = v) } }

                SettingSliderRow(
                    label = l10n(isFa, "شفافیت کنترل‌ها", "Controls Opacity"),
                    value = settings.controlOpacity,
                    range = 0.45f..1.0f,
                    valueLabel = "${(settings.controlOpacity * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(controlOpacity = v) } }

                SettingSwitchRow(
                    label = l10n(isFa, "وارونگی محور عمودی دوربین (Invert Y)", "Invert Vertical Look (Invert Y)"),
                    checked = settings.invertY,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(invertY = checked) } }
                )

                SettingSwitchRow(
                    label = l10n(isFa, "بازخورد لرزشی (Vibration)", "Haptic Vibration"),
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(vibrationEnabled = checked) } }
                )
            }

            // Graphics & Display
            SettingsSectionCard(title = l10n(isFa, "گرافیک و روشنایی", "Graphics & Brightness")) {
                Text(l10n(isFa, "کیفیت گرافیکی", "Graphics Quality"), style = MaterialTheme.typography.labelLarge, color = DustyIvory)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GraphicsQuality.entries.forEach { quality ->
                        FilterChip(
                            selected = settings.graphicsQuality == quality,
                            onClick = { onUpdateSettings { it.copy(graphicsQuality = quality) } },
                            label = { Text(quality.name, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRibbon,
                                selectedLabelColor = AgedParchment
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = l10n(isFa, "حالت فعلی: ${settings.graphicsQuality.labelFa}", "Current preset: ${settings.graphicsQuality.labelEn}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AshFog
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingSliderRow(
                    label = l10n(isFa, "روشنایی محیط تاریک", "Brightness"),
                    value = settings.brightness,
                    range = 0.65f..1.65f,
                    valueLabel = "${(settings.brightness * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(brightness = v) } }
            }

            // Local Save Management
            SettingsSectionCard(title = l10n(isFa, "ذخیره‌سازی محلی", "Local Save Data")) {
                Text(
                    text = l10n(
                        isFa,
                        "تمامی تنظیمات و پیشرفت بازی به‌صورت محلی (آفلاین) روی دستگاه ذخیره می‌شوند.",
                        "All settings and game progress are stored locally on your device offline."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshFog
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmResetDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonGlow),
                    border = BorderStroke(1.dp, CrimsonRibbon)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(l10n(isFa, "پاک کردن فایل ذخیره بازی", "Erase Saved Progress"))
                }
            }
        }
    }

    if (confirmResetDialog) {
        AlertDialog(
            onDismissRequest = { confirmResetDialog = false },
            containerColor = ManorCard,
            title = { Text(l10n(isFa, "پاک کردن ذخیره؟", "Erase Save Data?"), color = AgedParchment) },
            text = {
                Text(
                    l10n(
                        isFa,
                        "پیشرفت مراحل و یادداشت‌های ثبت‌شده حذف می‌شوند. آیا مطمئن هستید؟",
                        "Chapter progress and discovered notes will be permanently cleared. Continue?"
                    ),
                    color = DustyIvory
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmResetDialog = false
                    onResetSave()
                }) {
                    Text(l10n(isFa, "بله، پاک شود", "Yes, Erase"), color = CrimsonGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetDialog = false }) {
                    Text(l10n(isFa, "انصراف", "Cancel"), color = TarnishedBrass)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ManorCard),
        border = BorderStroke(1.dp, WeatheredBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
            HorizontalDivider(color = WeatheredBorder.copy(alpha = 0.6f))
            content()
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    valueLabel: String = "${(value * 100).roundToInt()}%",
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = TarnishedBrass)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = TarnishedBrass,
                activeTrackColor = CrimsonRibbon,
                inactiveTrackColor = WeatheredBorder
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AgedParchment, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AgedParchment,
                checkedTrackColor = CrimsonRibbon,
                uncheckedTrackColor = DeepBloodVelvet.copy(alpha = 0.35f)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlsGuideScreen(isFa: Boolean, onBack: () -> Unit) {
    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = l10n(isFa, "بازگشت", "Back"),
                            tint = AgedParchment
                        )
                    }
                },
                title = {
                    Text(
                        l10n(isFa, "راهنمای کنترل‌های لمسی و بقا", "Touch Controls & Survival Guide"),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val tips = if (isFa) {
                listOf(
                    "جوی‌استیک سمت چپ" to "برای حرکت آرام یا تند الی (و میبل در حالت کنترل عروسک) به کار می‌رود.",
                    "لمس و کشیدن نیمه راست صفحه" to "دوربین اول‌شخص را به نرمی می‌چرخاند. حساسیت و وارونگی محور در تنظیمات قابل تغییر است.",
                    "دکمه تعامل هوشمند" to "با نزدیک شدن به چراغ‌قوه، آینه، میبل، یادداشت، جعبه رمز، کمد یا درها، دکمه طلایی «برای تعامل لمس کنید» ظاهر می‌شود.",
                    "چراغ‌قوه و باتری" to "نور چراغ‌قوه مسیر تاریک را روشن می‌کند اما باتری محدود دارد و ممکن است توجه ناظر را جلب کند. باتری‌های یدکی را بردارید.",
                    "خم شدن و مخفی‌کاری" to "دکمه «خم» صدای قدم‌های شما را کم می‌کند. هنگام نزدیک شدن ناظر، داخل کمدهای راهرو یا زیر تخت مخفی شوید.",
                    "کنترل موقت میبل" to "کنار دریچهٔ باریک سمت چپ راهرو، دکمه «میبل» را لمس کنید تا با دید عروسک از شکاف عبور کرده، نشانه‌های سرخ را ببینید و کلید کتابخانه را بردارید."
                )
            } else {
                listOf(
                    "Left Virtual Joystick" to "Move Lily smoothly through the manor (or guide Mabel during Doll Possession mode).",
                    "Right-Side Drag to Look" to "Slide your finger on the right half of the screen to rotate the first-person camera. Adjust sensitivity and Invert Y in Settings.",
                    "Context-Sensitive Interact" to "Approach flashlights, mirrors, Mabel, notes, lockboxes, wardrobes, or doors to reveal the golden interact button.",
                    "Flashlight & Battery" to "Illuminates dark corridors but drains battery and increases visibility to The Watcher. Collect spare batteries along the way.",
                    "Crouch & Stealth Hiding" to "Tap Crouch to muffle your footsteps. When heavy footsteps draw near, hide inside hallway wardrobes or under the bed.",
                    "Mabel Possession Mode" to "Near the narrow barred vent on the west hallway wall, tap Mabel (or Interact) to crawl inside, see hidden crimson runes, and collect the Library Key."
                )
            }
            tips.forEach { (title, desc) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ManorCard),
                    border = BorderStroke(1.dp, WeatheredBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = TarnishedBrass)
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = AgedParchment)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(isFa: Boolean, onBack: () -> Unit) {
    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = l10n(isFa, "بازگشت", "Back"),
                            tint = AgedParchment
                        )
                    }
                },
                title = { Text(l10n(isFa, "درباره THE LOST EYE", "About THE LOST EYE"), style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ManorCard),
                border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = l10n(isFa, "THE LOST EYE — چشم گمشده", "THE LOST EYE"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TarnishedBrass
                    )
                    Text(
                        text = l10n(
                            isFa,
                            "نسخه: 1.0.0-slice1 (فاز ۱ — Vertical Slice قابل‌بازی + اپ همراه دوزبانه)",
                            "Version: 1.0.0-slice1 (Phase 1 Playable Vertical Slice + Bilingual Companion)"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonGlow
                    )
                    HorizontalDivider(color = WeatheredBorder)
                    Text(
                        text = l10n(
                            isFa,
                            "یک بازی ترس روان‌شناختی اول‌شخص، تک‌نفره و کاملاً آفلاین برای اندروید، مبتنی بر تعلیق، نورپردازی جهت‌دار، معماهای منطقی، مخفی‌کاری و پیوند مرموز میان الی و عروسک میبل.",
                            "A single-player, offline first-person psychological horror adventure for Android built around tension, directional flashlight lighting, logical puzzles, stealth hiding, and the mysterious bond between Lily and Mabel."
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AgedParchment
                    )
                    Text(
                        text = l10n(
                            isFa,
                            "حریم خصوصی: بدون حساب کاربری، بدون تبلیغات مزاحم و بدون درخواست مجوزهای حساس.",
                            "Privacy: No accounts, no intrusive ads, and zero sensitive device permissions."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DustyIvory
                    )
                }
            }
        }
    }
}
