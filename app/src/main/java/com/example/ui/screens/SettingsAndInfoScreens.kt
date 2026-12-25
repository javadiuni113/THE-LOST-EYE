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
    var confirmResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = AgedParchment)
                    }
                },
                title = { Text("تنظیمات بازی و کنترل‌ها", style = MaterialTheme.typography.titleLarge) }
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
            // Audio Sliders
            SettingsSectionCard(title = "صداگذاری (Audio)") {
                SettingSliderRow("صدای کلی (Master)", settings.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                SettingSliderRow("موسیقی و فضای محیط (Music)", settings.musicVolume) { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                SettingSliderRow("جلوه‌های صوتی (SFX)", settings.sfxVolume) { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                SettingSliderRow("صدای میبل و دیالوگ (Voice)", settings.voiceVolume) { v -> onUpdateSettings { it.copy(voiceVolume = v) } }
            }

            // Touch Controls
            SettingsSectionCard(title = "کنترل لمسی و دوربین") {
                SettingSliderRow(
                    label = "حساسیت دوربین",
                    value = settings.cameraSensitivity,
                    range = 0.4f..2.0f,
                    valueLabel = "${(settings.cameraSensitivity * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } }

                SettingSliderRow(
                    label = "اندازه دکمه‌های لمسی",
                    value = settings.controlScale,
                    range = 0.85f..1.25f,
                    valueLabel = "${(settings.controlScale * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(controlScale = v) } }

                SettingSliderRow(
                    label = "شفافیت کنترل‌ها",
                    value = settings.controlOpacity,
                    range = 0.45f..1.0f,
                    valueLabel = "${(settings.controlOpacity * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(controlOpacity = v) } }

                SettingSwitchRow(
                    label = "وارونگی محور عمودی دوربین (Invert Y)",
                    checked = settings.invertY,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(invertY = checked) } }
                )

                SettingSwitchRow(
                    label = "بازخورد لرزشی (Vibration)",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(vibrationEnabled = checked) } }
                )
            }

            // Graphics & Display
            SettingsSectionCard(title = "گرافیک و روشنایی") {
                Text("کیفیت گرافیکی", style = MaterialTheme.typography.labelLarge, color = DustyIvory)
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
                    text = "حالت فعلی: ${settings.graphicsQuality.labelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AshFog
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingSliderRow(
                    label = "روشنایی محیط تاریک",
                    value = settings.brightness,
                    range = 0.65f..1.65f,
                    valueLabel = "${(settings.brightness * 100).roundToInt()}%"
                ) { v -> onUpdateSettings { it.copy(brightness = v) } }
            }

            // Local Save Management
            SettingsSectionCard(title = "ذخیره‌سازی محلی") {
                Text(
                    text = "تمامی تنظیمات و پیشرفت بازی به‌صورت محلی (آفلاین) روی دستگاه ذخیره می‌شوند.",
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
                    Text("پاک کردن فایل ذخیره بازی")
                }
            }
        }
    }

    if (confirmResetDialog) {
        AlertDialog(
            onDismissRequest = { confirmResetDialog = false },
            containerColor = ManorCard,
            title = { Text("پاک کردن ذخیره؟", color = AgedParchment) },
            text = { Text("پیشرفت مراحل و یادداشت‌های ثبت‌شده حذف می‌شوند. آیا مطمئن هستید؟", color = DustyIvory) },
            confirmButton = {
                TextButton(onClick = {
                    confirmResetDialog = false
                    onResetSave()
                }) {
                    Text("بله، پاک شود", color = CrimsonGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetDialog = false }) {
                    Text("انصراف", color = TarnishedBrass)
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
fun ControlsGuideScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = AgedParchment)
                    }
                },
                title = { Text("راهنمای کنترل‌های لمسی و بقا", style = MaterialTheme.typography.titleLarge) }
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
            val tips = listOf(
                "جوی‌استیک سمت چپ" to "برای حرکت آرام یا تند الی (و میبل در حالت کنترل عروسک) به کار می‌رود.",
                "لمس و کشیدن نیمه راست صفحه" to "دوربین اول‌شخص را به نرمی می‌چرخاند. حساسیت و وارونگی محور در تنظیمات قابل تغییر است.",
                "دکمه تعامل هوشمند" to "با نزدیک شدن به چراغ‌قوه، آینه، میبل، یادداشت، جعبه رمز، کمد یا درها، دکمه طلایی «برای تعامل لمس کنید» ظاهر می‌شود.",
                "چراغ‌قوه و باتری" to "نور چراغ‌قوه مسیر تاریک را روشن می‌کند اما باتری محدود دارد و ممکن است توجه ناظر را جلب کند. باتری‌های یدکی را بردارید.",
                "خم شدن و مخفی‌کاری" to "دکمه «خم» صدای قدم‌های شما را کم می‌کند. هنگام نزدیک شدن ناظر، داخل کمدهای راهرو یا زیر تخت مخفی شوید.",
                "کنترل موقت میبل" to "کنار دریچهٔ باریک سمت چپ راهرو، دکمه «میبل» را لمس کنید تا با دید عروسک از شکاف عبور کرده، نشانه‌های سرخ را ببینید و کلید کتابخانه را بردارید."
            )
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
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface, titleContentColor = AgedParchment),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = AgedParchment)
                    }
                },
                title = { Text("درباره THE LOST EYE", style = MaterialTheme.typography.titleLarge) }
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
                    Text("THE LOST EYE — چشم گمشده", style = MaterialTheme.typography.titleLarge, color = TarnishedBrass)
                    Text("نسخه: 1.0.0-slice1 (فاز ۱ — Vertical Slice قابل‌بازی + اپ همراه)", style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                    HorizontalDivider(color = WeatheredBorder)
                    Text(
                        text = "یک بازی ترس روان‌شناختی اول‌شخص، تک‌نفره و کاملاً آفلاین برای اندروید، مبتنی بر تعلیق، نورپردازی جهت‌دار، معماهای منطقی، مخفی‌کاری و پیوند مرموز میان الی و عروسک میبل.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AgedParchment
                    )
                    Text(
                        text = "حریم خصوصی: بدون حساب کاربری، بدون تبلیغات مزاحم و بدون درخواست مجوزهای حساس.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DustyIvory
                    )
                }
            }
        }
    }
}
