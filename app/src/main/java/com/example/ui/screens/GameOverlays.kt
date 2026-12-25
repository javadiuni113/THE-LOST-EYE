package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.EndingType
import com.example.game.model.LoreNote
import com.example.game.story.StoryRepository
import com.example.ui.l10n
import com.example.ui.localizeCheckpoint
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
    isFa: Boolean,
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
                        text = note.title(isFa),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TarnishedBrass
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.location(isFa),
                    style = MaterialTheme.typography.labelSmall,
                    color = AshFog
                )
                HorizontalDivider(
                    color = TarnishedBrass.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Text(
                    text = note.body(isFa),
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
                    Text(l10n(isFa, "ثبت در دفترچه سرنخ‌ها و بستن", "Log in Clues Notebook & Close"))
                }
            }
        }
    }
}

@Composable
fun DialogueOverlay(
    isFa: Boolean,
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
                val portraitRes = when {
                    dialogue.isMabel -> R.drawable.img_char_mabel_1798020598171
                    dialogue.id.contains("mirror", ignoreCase = true) || dialogue.speakerEn.contains("Lily", ignoreCase = true) ->
                        R.drawable.img_char_lily_1798020597343
                    else -> R.drawable.img_app_icon_eye_1798020594786
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = portraitRes),
                        contentDescription = dialogue.speaker(isFa),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 1.5.dp,
                                color = if (dialogue.isMabel) CrimsonGlow else TarnishedBrass,
                                shape = RoundedCornerShape(10.dp)
                            )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = if (dialogue.isMabel) DeepBloodVelvet else TarnishedBrass.copy(alpha = 0.2f),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = dialogue.speaker(isFa),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (dialogue.isMabel) MabelAmberEye else TarnishedBrass,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (dialogue.isMabel) {
                            Text(
                                text = l10n(isFa, "[صدای خش‌دار رباتیک]", "[Raspy Static Voice]"),
                                style = MaterialTheme.typography.labelSmall,
                                color = AshFog
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = dialogue.text(isFa),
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
                        Text(l10n(isFa, "ادامه", "Continue"))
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
                                    text = choice.label(isFa),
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
    isFa: Boolean,
    onDialClick: () -> Unit,
    onSubmitCode: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var d1 by remember { mutableIntStateOf(0) }
    var d2 by remember { mutableIntStateOf(0) }
    var d3 by remember { mutableIntStateOf(0) }
    var hintIndex by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val hints = StoryRepository.bedroomBoxHints(isFa)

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
                    text = l10n(isFa, "قفل سه‌رقمی جعبه برنجی", "3-Digit Brass Lockbox"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = AgedParchment
                )
                Text(
                    text = l10n(
                        isFa,
                        "چرخ‌دنده‌ها را بر اساس سرنخ یادداشت تنظیم کنید.",
                        "Align the dials using the clue from the desk diary."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshFog,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 3 Tactile Dial Steppers (ordered naturally left-to-right for reading direction)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFa) {
                        LockDialColumn(
                            label = "سایه",
                            value = d3,
                            incCd = "افزایش عدد",
                            decCd = "کاهش عدد",
                            onInc = { d3 = (d3 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d3 = (d3 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                        LockDialColumn(
                            label = "چشم",
                            value = d2,
                            incCd = "افزایش عدد",
                            decCd = "کاهش عدد",
                            onInc = { d2 = (d2 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d2 = (d2 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                        LockDialColumn(
                            label = "ضربه",
                            value = d1,
                            incCd = "افزایش عدد",
                            decCd = "کاهش عدد",
                            onInc = { d1 = (d1 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d1 = (d1 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                    } else {
                        LockDialColumn(
                            label = "Knocks",
                            value = d1,
                            incCd = "Increase digit",
                            decCd = "Decrease digit",
                            onInc = { d1 = (d1 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d1 = (d1 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                        LockDialColumn(
                            label = "Eye",
                            value = d2,
                            incCd = "Increase digit",
                            decCd = "Decrease digit",
                            onInc = { d2 = (d2 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d2 = (d2 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                        LockDialColumn(
                            label = "Shadows",
                            value = d3,
                            incCd = "Increase digit",
                            decCd = "Decrease digit",
                            onInc = { d3 = (d3 + 1) % 10; errorMsg = null; onDialClick() },
                            onDec = { d3 = (d3 + 9) % 10; errorMsg = null; onDialClick() }
                        )
                    }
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
                            text = hints[hintIndex - 1],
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
                            errorMsg = l10n(
                                isFa,
                                "قفل تکان نخورد... ترکیب اعداد اشتباه است.",
                                "The lock won't budge... wrong combination."
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlock_puzzle_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Text(l10n(isFa, "امتحان رمز و باز کردن قفل", "Try Code & Unlock"))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            if (hintIndex < hints.size) {
                                hintIndex += 1
                            }
                        },
                        modifier = Modifier.testTag("puzzle_hint_button")
                    ) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = TarnishedBrass, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hintIndex < hints.size) {
                                l10n(isFa, "راهنمای تدریجی (${hintIndex + 1}/3)", "Progressive Hint (${hintIndex + 1}/3)")
                            } else {
                                l10n(isFa, "همه راهنماها دیده شد", "All hints revealed")
                            },
                            color = TarnishedBrass
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(l10n(isFa, "بستن", "Close"), color = AshFog)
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
    incCd: String,
    decCd: String,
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
                    Icon(Icons.Filled.Add, contentDescription = incCd, tint = TarnishedBrass)
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = AgedParchment,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                IconButton(onClick = onDec) {
                    Icon(Icons.Filled.Remove, contentDescription = decCd, tint = TarnishedBrass)
                }
            }
        }
    }
}

@Composable
fun LibraryBooksPuzzleOverlay(
    isFa: Boolean,
    onBookTap: () -> Unit,
    onSubmitSequence: (List<String>) -> Boolean,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf<List<String>>(emptyList()) }
    var hintIndex by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val hints = StoryRepository.libraryPuzzleHints(isFa)

    val books = listOf(
        Triple("MOON", "کتاب ماه", "Tome of Moon"),
        Triple("EYE", "کتاب چشم", "Tome of Eye"),
        Triple("KEY", "کتاب کلید", "Tome of Key"),
        Triple("CROWN", "کتاب تاج", "Tome of Crown")
    )

    fun labelFor(code: String): String =
        books.firstOrNull { it.first == code }?.let { if (isFa) it.second else it.third } ?: code

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 460.dp)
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
                Icon(Icons.Filled.AutoStories, contentDescription = null, tint = TarnishedBrass, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = l10n(isFa, "معمای کتاب‌های نمادین کتابخانه", "Arcane Library Books Puzzle"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = AgedParchment,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = l10n(
                        isFa,
                        "سه کتاب را به ترتیب شعرِ دفترچه کتابدار فشار دهید تا کلید زیرزمین آزاد شود.",
                        "Press three leather tomes in the order of the Librarian's verse to release the Basement Key."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshFog,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = ObsidianVoid.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val orderText = if (selected.isEmpty()) {
                        l10n(isFa, "ترتیب انتخاب‌شده: (هنوز کتابی انتخاب نشده)", "Selected Order: (None yet)")
                    } else {
                        selected.joinToString(" ← ") { labelFor(it) }
                    }
                    Text(
                        text = orderText,
                        style = MaterialTheme.typography.labelLarge,
                        color = TarnishedBrass,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    books.forEach { (code, faTitle, enTitle) ->
                        val pickedIdx = selected.indexOf(code)
                        OutlinedButton(
                            onClick = {
                                if (code !in selected && selected.size < 3) {
                                    selected = selected + code
                                    errorMsg = null
                                    onBookTap()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("library_book_$code"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (pickedIdx >= 0) DeepBloodVelvet.copy(alpha = 0.7f) else ObsidianVoid.copy(alpha = 0.7f),
                                contentColor = AgedParchment
                            ),
                            border = BorderStroke(1.dp, if (pickedIdx >= 0) CrimsonGlow else TarnishedBrass.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (pickedIdx >= 0) {
                                    "${pickedIdx + 1}. ${if (isFa) faTitle else enTitle}"
                                } else {
                                    if (isFa) faTitle else enTitle
                                }
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMsg!!, style = MaterialTheme.typography.bodyMedium, color = CrimsonGlow, textAlign = TextAlign.Center)
                }

                if (hintIndex > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, WeatheredBorder),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hints[hintIndex - 1],
                            style = MaterialTheme.typography.bodyMedium,
                            color = DustyIvory,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            selected = emptyList()
                            errorMsg = null
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(l10n(isFa, "پاک کردن", "Clear"), color = AshFog)
                    }
                    Button(
                        onClick = {
                            if (selected.size < 3) {
                                errorMsg = l10n(isFa, "ابتدا سه کتاب را به ترتیب انتخاب کن.", "Select three books in order first.")
                            } else if (!onSubmitSequence(selected)) {
                                errorMsg = l10n(isFa, "کتاب‌ها به جای خود برگشتند... ترتیب اشتباه است.", "The tomes slide back... wrong sequence.")
                                selected = emptyList()
                            }
                        },
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("unlock_library_puzzle_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                    ) {
                        Text(l10n(isFa, "فشردن کتاب‌ها", "Activate"))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { if (hintIndex < hints.size) hintIndex += 1 },
                        modifier = Modifier.testTag("library_puzzle_hint_button")
                    ) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = TarnishedBrass, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hintIndex < hints.size) {
                                l10n(isFa, "راهنما (${hintIndex + 1}/3)", "Hint (${hintIndex + 1}/3)")
                            } else {
                                l10n(isFa, "همه راهنماها دیده شد", "All hints revealed")
                            },
                            color = TarnishedBrass
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(l10n(isFa, "بستن", "Close"), color = AshFog)
                    }
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    isFa: Boolean,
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
                Text(l10n(isFa, "توقف بازی", "Paused"), style = MaterialTheme.typography.headlineMedium, color = AgedParchment)
                Text(
                    text = l10n(isFa, "آخرین ذخیره: $checkpointFa", "Last Checkpoint: ${localizeCheckpoint(false, checkpointFa)}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TarnishedBrass
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_game_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Text(l10n(isFa, "ادامه بازی", "Resume"))
                }
                OutlinedButton(
                    onClick = onReloadCheckpoint,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(l10n(isFa, "بازگشت به آخرین نقطه ذخیره", "Reload Checkpoint"))
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(l10n(isFa, "تنظیمات", "Settings"))
                }
                TextButton(
                    onClick = onReturnMainMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(l10n(isFa, "ذخیره و بازگشت به منوی اصلی", "Save & Main Menu"), color = AshFog)
                }
            }
        }
    }
}

@Composable
fun CaughtOverlay(
    isFa: Boolean,
    onReloadCheckpoint: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_char_watcher_1798020599113),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.36f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.72f),
                            DeepBloodVelvet.copy(alpha = 0.56f),
                            ObsidianVoid.copy(alpha = 0.94f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = l10n(isFa, "سایه به تو رسید...", "The Shadow Caught You..."),
                style = MaterialTheme.typography.headlineLarge,
                color = CrimsonGlow,
                textAlign = TextAlign.Center
            )
            Text(
                text = l10n(
                    isFa,
                    "تاریکی لحظه‌ای همه‌جا را فرا گرفت. وقتی صدای قدم‌های سنگین نزدیک می‌شود، چراغ‌قوه را خاموش کن و داخل کمدها مخفی شو.",
                    "Darkness closes in for a moment. When heavy footsteps draw near, switch off your flashlight and slip inside a wardrobe."
                ),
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
                Text(l10n(isFa, "تلاش دوباره از آخرین نقطه ذخیره", "Retry from Last Checkpoint"))
            }
            TextButton(onClick = onReturnMainMenu) {
                Text(l10n(isFa, "بازگشت به منوی اصلی", "Return to Main Menu"), color = AshFog)
            }
        }
    }
}

@Composable
fun VerticalSliceCompleteOverlay(
    isFa: Boolean,
    endingPreview: EndingType?,
    mabelStatusHintFa: String,
    discoveredNotesCount: Int = 0,
    onReplay: () -> Unit,
    onOpenCompanion: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    val resolvedEnding = endingPreview ?: EndingType.THE_ESCAPE
    val endingArtRes = when (resolvedEnding) {
        EndingType.THE_TRUTH -> R.drawable.img_app_icon_eye_1798020594786
        EndingType.THE_BETRAYAL -> R.drawable.img_char_mabel_1798020598171
        EndingType.THE_LOOP -> R.drawable.img_char_lily_1798020597343
        EndingType.THE_ESCAPE -> R.drawable.img_char_mabel_1798020598171
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_hallway_1798020597209),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.30f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ManorCard.copy(alpha = 0.94f)),
                border = BorderStroke(1.5.dp, TarnishedBrass)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = endingArtRes),
                        contentDescription = resolvedEnding.title(isFa),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .border(2.dp, TarnishedBrass, CircleShape)
                    )
                    Text("THE LOST EYE", style = MaterialTheme.typography.displayMedium, color = TarnishedBrass)
                    Text(
                        text = resolvedEnding.title(isFa),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonGlow,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = resolvedEnding.subtitle(isFa),
                        style = MaterialTheme.typography.titleMedium,
                        color = AgedParchment,
                        textAlign = TextAlign.Center
                    )
                HorizontalDivider(color = WeatheredBorder)
                Text(
                    text = resolvedEnding.epilogue(isFa),
                    style = MaterialTheme.typography.bodyLarge,
                    color = DustyIvory,
                    textAlign = TextAlign.Start
                )
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, WeatheredBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = l10n(
                            isFa,
                            "یادداشت‌های کشف‌شده در عمارت: $discoveredNotesCount از ۵",
                            "Manor Lore Notes Discovered: $discoveredNotesCount of 5"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = TarnishedBrass,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (mabelStatusHintFa.isNotBlank()) {
                    Surface(
                        color = DeepBloodVelvet.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, CrimsonRibbon.copy(alpha = 0.7f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = l10n(isFa, "واکنش پایانی میبل: $mabelStatusHintFa", "Mabel's Final Reaction: $mabelStatusHintFa"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedParchment,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onOpenCompanion,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                ) {
                    Icon(Icons.Filled.Book, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(l10n(isFa, "مرور پرونده‌ها در اپ همراه (Companion)", "Review Files in Companion App"))
                }
                OutlinedButton(
                    onClick = onReplay,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        if (resolvedEnding == EndingType.THE_LOOP) {
                            l10n(isFa, "بیداری دوباره در اتاق خواب (آغاز چرخه)", "Wake Up Again in Bedroom (Restart Loop)")
                        } else {
                            l10n(isFa, "شروع مجدد برای کشف پایان‌های دیگر", "Replay to Unlock Other Endings")
                        }
                    )
                }
                    TextButton(onClick = onReturnMainMenu) {
                        Text(l10n(isFa, "بازگشت به منوی اصلی", "Return to Main Menu"), color = AshFog)
                    }
                }
            }
        }
    }
}
