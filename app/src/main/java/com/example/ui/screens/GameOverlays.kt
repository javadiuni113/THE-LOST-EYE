package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.EndingType
import com.example.game.model.LoreNote
import com.example.game.story.StoryRepository
import com.example.ui.theme.AgedParchment
import com.example.ui.theme.AshFog
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonRibbon
import com.example.ui.theme.DeepBloodVelvet
import com.example.ui.theme.DustyIvory
import com.example.ui.theme.MabelAmberEye
import com.example.ui.theme.ManorCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.WeatheredBorder

@Composable
fun LoreNoteOverlay(
    note: LoreNote,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.84f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF221D18)),
            border = BorderStroke(1.5.dp, TarnishedBrass.copy(alpha = 0.7f)),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = TarnishedBrass)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = note.titleFa,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TarnishedBrass
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.locationFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = AshFog
                )
                HorizontalDivider(
                    color = TarnishedBrass.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Text(
                    text = note.bodyFa,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AgedParchment
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_note_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Text("ثبت در دفترچه سرنخ‌ها و بستن")
                }
            }
        }
    }
}

@Composable
fun DialogueOverlay(
    dialogue: DialogueNode,
    onChoiceSelected: (DialogueChoice) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.68f))
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = ManorCard),
            border = BorderStroke(
                1.5.dp,
                if (dialogue.isMabel) CrimsonRibbon.copy(alpha = 0.85f) else TarnishedBrass.copy(alpha = 0.75f)
            ),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (dialogue.isMabel) DeepBloodVelvet else TarnishedBrass.copy(alpha = 0.2f),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = dialogue.speakerFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (dialogue.isMabel) MabelAmberEye else TarnishedBrass,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (dialogue.isMabel) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "[صدای خش‌دار رباتیک]",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshFog
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = dialogue.textFa,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AgedParchment
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (dialogue.choices.isEmpty()) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialogue_continue_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                    ) {
                        Text("ادامه")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        dialogue.choices.forEachIndexed { idx, choice ->
                            OutlinedButton(
                                onClick = { onChoiceSelected(choice) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dialogue_choice_$idx"),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ObsidianVoid.copy(alpha = 0.72f),
                                    contentColor = AgedParchment
                                ),
                                border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = choice.labelFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BedroomPuzzleBoxOverlay(
    onDialClick: () -> Unit,
    onSubmitCode: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var d1 by remember { mutableIntStateOf(0) }
    var d2 by remember { mutableIntStateOf(0) }
    var d3 by remember { mutableIntStateOf(0) }
    var hintIndex by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ManorCard),
            border = BorderStroke(1.5.dp, TarnishedBrass),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = TarnishedBrass, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "قفل سه‌رقمی جعبه برنجی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AgedParchment
                )
                Text(
                    text = "چرخ‌دنده‌ها را بر اساس سرنخ یادداشت تنظیم کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshFog,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 3 Tactile Dial Steppers (guaranteed >= 48dp touch targets)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LockDialColumn(
                        label = "سایه",
                        value = d3,
                        onInc = { d3 = (d3 + 1) % 10; errorMsg = null; onDialClick() },
                        onDec = { d3 = (d3 + 9) % 10; errorMsg = null; onDialClick() }
                    )
                    LockDialColumn(
                        label = "چشم",
                        value = d2,
                        onInc = { d2 = (d2 + 1) % 10; errorMsg = null; onDialClick() },
                        onDec = { d2 = (d2 + 9) % 10; errorMsg = null; onDialClick() }
                    )
                    LockDialColumn(
                        label = "ضربه",
                        value = d1,
                        onInc = { d1 = (d1 + 1) % 10; errorMsg = null; onDialClick() },
                        onDec = { d1 = (d1 + 9) % 10; errorMsg = null; onDialClick() }
                    )
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonGlow
                    )
                }

                if (hintIndex > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, WeatheredBorder),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = StoryRepository.bedroomBoxHints[hintIndex - 1],
                            style = MaterialTheme.typography.bodyMedium,
                            color = DustyIvory,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val entered = "$d1$d2$d3"
                        if (!onSubmitCode(entered)) {
                            errorMsg = "قفل تکان نخورد... ترکیب اعداد اشتباه است."
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlock_puzzle_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Text("امتحان رمز و باز کردن قفل")
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            if (hintIndex < StoryRepository.bedroomBoxHints.size) {
                                hintIndex += 1
                            }
                        },
                        modifier = Modifier.testTag("puzzle_hint_button")
                    ) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = TarnishedBrass, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hintIndex < StoryRepository.bedroomBoxHints.size) "راهنمای تدریجی (${hintIndex + 1}/3)" else "همه راهنماها دیده شد",
                            color = TarnishedBrass
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text("بستن", color = AshFog)
                    }
                }
            }
        }
    }
}

@Composable
private fun LockDialColumn(
    label: String,
    value: Int,
    onInc: () -> Unit,
    onDec: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AshFog)
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            color = ObsidianVoid,
            border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.7f)),
            shape = MaterialTheme.shapes.small
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onInc) {
                    Icon(Icons.Filled.Add, contentDescription = "افزایش عدد", tint = TarnishedBrass)
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = AgedParchment,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                IconButton(onClick = onDec) {
                    Icon(Icons.Filled.Remove, contentDescription = "کاهش عدد", tint = TarnishedBrass)
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    checkpointFa: String,
    onResume: () -> Unit,
    onReloadCheckpoint: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.85f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ManorCard),
            border = BorderStroke(1.dp, WeatheredBorder)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("توقف بازی", style = MaterialTheme.typography.headlineMedium, color = AgedParchment)
                Text("آخرین ذخیره: $checkpointFa", style = MaterialTheme.typography.labelSmall, color = TarnishedBrass)
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_game_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Text("ادامه بازی")
                }
                OutlinedButton(
                    onClick = onReloadCheckpoint,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("بازگشت به آخرین نقطه ذخیره")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تنظیمات")
                }
                TextButton(
                    onClick = onReturnMainMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("ذخیره و بازگشت به منوی اصلی", color = AshFog)
                }
            }
        }
    }
}

@Composable
fun CaughtOverlay(
    onReloadCheckpoint: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.94f))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "سایه به تو رسید...",
                style = MaterialTheme.typography.headlineLarge,
                color = CrimsonGlow,
                textAlign = TextAlign.Center
            )
            Text(
                text = "تاریکی لحظه‌ای همه‌جا را فرا گرفت. وقتی صدای قدم‌های سنگین نزدیک می‌شود، چراغ‌قوه را خاموش کن و داخل کمدها مخفی شو.",
                style = MaterialTheme.typography.bodyLarge,
                color = DustyIvory,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onReloadCheckpoint,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("retry_checkpoint_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تلاش دوباره از آخرین نقطه ذخیره")
            }
            TextButton(onClick = onReturnMainMenu) {
                Text("بازگشت به منوی اصلی", color = AshFog)
            }
        }
    }
}

@Composable
fun VerticalSliceCompleteOverlay(
    endingPreview: EndingType?,
    mabelStatusHintFa: String,
    onReplay: () -> Unit,
    onOpenCompanion: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.93f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ManorCard),
            border = BorderStroke(1.5.dp, TarnishedBrass)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("THE LOST EYE", style = MaterialTheme.typography.displayMedium, color = TarnishedBrass)
                Text(
                    text = "درِ کتابخانه گشوده شد — پایان نمونه قابل‌بازی فاز ۱",
                    style = MaterialTheme.typography.titleLarge,
                    color = AgedParchment,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(color = WeatheredBorder)
                Text(
                    text = "الی با موفقیت از اتاق خواب گریخت، از ناظر پنهان شد و به کمک میبل کلید کتابخانه را از شکاف باریک به دست آورد.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = DustyIvory,
                    textAlign = TextAlign.Center
                )
                if (mabelStatusHintFa.isNotBlank()) {
                    Surface(
                        color = DeepBloodVelvet.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, CrimsonRibbon.copy(alpha = 0.7f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "واکنش میبل: $mabelStatusHintFa",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedParchment,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (endingPreview != null) {
                    Text(
                        text = "مسیر داستانی فعلی بر اساس انتخاب‌های شما: ${endingPreview.titleFa}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TarnishedBrass,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onOpenCompanion,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Icon(Icons.Filled.Book, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مرور سرنخ‌ها در اپ همراه (Companion)")
                }
                OutlinedButton(
                    onClick = onReplay,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("شروع مجدد با انتخاب‌های دیگر")
                }
                TextButton(onClick = onReturnMainMenu) {
                    Text("بازگشت به منوی اصلی", color = AshFog)
                }
            }
        }
    }
}
