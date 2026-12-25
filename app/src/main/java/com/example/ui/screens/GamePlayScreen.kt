package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AirlineSeatLegroomReduced
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.graphics.HorrorGLRenderer
import com.example.game.model.DialogueChoice
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.world.GameEngine
import com.example.ui.GameOverlayState
import com.example.ui.l10n
import com.example.ui.theme.AgedParchment
import com.example.ui.theme.AshFog
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonRibbon
import com.example.ui.theme.DeepBloodVelvet
import com.example.ui.theme.MabelAmberEye
import com.example.ui.theme.ManorCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.WeatheredBorder
import kotlin.math.sqrt

@Composable
fun GamePlayScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    settings: GameSettings,
    overlays: GameOverlayState,
    onHudSnapshot: (HudSnapshot) -> Unit,
    onTogglePause: () -> Unit,
    onDismissOverlays: () -> Unit,
    onDialogueChoice: (DialogueChoice) -> Unit,
    onPuzzleDialClick: () -> Unit,
    onSubmitPuzzleCode: (String) -> Boolean,
    onSubmitLibrarySequence: (List<String>) -> Boolean,
    onReloadCheckpoint: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCompanion: () -> Unit,
    onReplaySlice: () -> Unit,
    onReturnMainMenu: () -> Unit
) {
    val context = LocalContext.current
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(HorrorGLRenderer(context.applicationContext, engine, onHudSnapshot))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose {
            engine.inputMoveX = 0f
            engine.inputMoveY = 0f
            engine.inputRunning = false
            glView.onPause()
        }
    }

    val isFa = settings.languageFa

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // 1. Live OpenGL ES 3.0 3D Horror Viewport
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Right-Half Drag-to-Look Camera Surface (below HUD buttons)
        Row(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.weight(0.42f))
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .pointerInput(settings.cameraSensitivity, settings.invertY) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            engine.applyLookDelta(dragAmount.x, dragAmount.y)
                        }
                    }
            )
        }

        // 3. Atmospheric Screen-Edge Vignette (Watcher Danger Pulse OR Mabel Vision OR Hiding Slats)
        AtmosphericVignetteOverlay(
            dangerLevel = hud.watcherDangerLevel,
            isMabelControlled = hud.isMabelControlled,
            isHiding = hud.isHiding
        )

        // 4. Subtle Center Reticle
        if (!hud.isHiding && !hud.isCaught && !hud.isSliceCompleted) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (hud.focusedInteractable != null) 10.dp else 5.dp)
                    .background(
                        color = if (hud.focusedInteractable != null) TarnishedBrass else AgedParchment.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
            )
        }

        // 5. Minimal Gothic HUD (Safe-Area Inset Padded)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // TOP BAR: Objective + Flashlight Battery + Subtle Mabel Eye Indicator + Pause
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, WeatheredBorder),
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("hud_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = l10n(isFa, "توقف بازی", "Pause game"),
                            tint = AgedParchment
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.68f),
                        border = BorderStroke(
                            1.dp,
                            if (hud.isMabelControlled) CrimsonRibbon else WeatheredBorder.copy(alpha = 0.65f)
                        ),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (hud.isMabelControlled) {
                                    l10n(isFa, "حالت کنترل میبل — دید چشم پنهان", "MABEL CONTROL — HIDDEN EYE VISION")
                                } else hud.chapterTitleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.isMabelControlled) CrimsonGlow else TarnishedBrass
                            )
                            Text(
                                text = hud.objectiveFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedParchment,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }

                    if (hud.inventoryNamesFa.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = ManorCard.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.55f)),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = l10n(isFa, "همراه: ", "Items: ") + hud.inventoryNamesFa.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = TarnishedBrass,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hud.hasFlashlight && !hud.isMabelControlled) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, WeatheredBorder),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (hud.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    contentDescription = l10n(isFa, "وضعیت چراغ‌قوه", "Flashlight status"),
                                    tint = if (hud.flashlightOn) TarnishedBrass else AshFog,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                LinearProgressIndicator(
                                    progress = { hud.batteryLevel },
                                    modifier = Modifier.width(48.dp).height(6.dp),
                                    color = if (hud.batteryLevel < 0.22f) CrimsonGlow else TarnishedBrass,
                                    trackColor = WeatheredBorder
                                )
                            }
                        }
                    }

                    if (hud.mabelStatusHintFa.isNotBlank()) {
                        Surface(
                            color = DeepBloodVelvet.copy(alpha = 0.52f + hud.mabelEyePulse * 0.35f),
                            border = BorderStroke(1.dp, CrimsonRibbon.copy(alpha = 0.7f)),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RemoveRedEye,
                                contentDescription = l10n(isFa, "حضور میبل", "Mabel presence"),
                                tint = MabelAmberEye,
                                modifier = Modifier.padding(7.dp).size(16.dp)
                            )
                        }
                    }
                }
            }

            // STORY TOAST WHISPER
            AnimatedVisibility(
                visible = hud.toastMessageFa != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
            ) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = hud.toastMessageFa.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgedParchment,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // CONTEXTUAL INTERACT PROMPT OR EXIT HIDING / EXIT MABEL BANNER
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hud.isHiding) {
                    Button(
                        onClick = { engine.toggleCrouchOrExitHide() },
                        modifier = Modifier.height(50.dp).testTag("exit_hiding_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                    ) {
                        Text(l10n(isFa, "خروج از مخفیگاه (${hud.hidingSpotNameFa})", "Exit Hiding (${hud.hidingSpotNameFa})"))
                    }
                } else if (hud.focusedInteractable != null) {
                    Button(
                        onClick = { engine.interactWithFocused() },
                        modifier = Modifier.height(52.dp).testTag("interact_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TarnishedBrass,
                            contentColor = ObsidianVoid
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = l10n(
                                isFa,
                                "برای تعامل لمس کنید: ${hud.focusedInteractable.promptFa}",
                                "Tap to interact: ${hud.focusedInteractable.promptEn}"
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (hud.isMabelControlled) {
                    Button(
                        onClick = { engine.exitMabelPossession() },
                        modifier = Modifier.height(48.dp).testTag("return_to_lily_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRibbon, contentColor = AgedParchment)
                    ) {
                        Text(l10n(isFa, "بازگشت کنترل به الی", "Return Control to Lily"))
                    }
                }
            }

            // BOTTOM-LEFT (Visual Left): Virtual Analog Joystick
            if (!hud.isHiding) {
                val joystickDp = (128f * settings.controlScale.coerceIn(0.8f, 1.3f)).dp
                VirtualJoystick(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 14.dp)
                        .size(joystickDp)
                        .alpha(settings.controlOpacity)
                        .testTag("virtual_joystick"),
                    onMove = { nx, ny ->
                        engine.inputMoveX = nx
                        engine.inputMoveY = ny
                    }
                )
            }

            // BOTTOM-RIGHT (Visual Right): Ergonomic Touch Action Buttons (>= 48dp guaranteed)
            val buttonDp = (54f * settings.controlScale.coerceIn(0.85f, 1.25f)).dp
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 14.dp)
                    .alpha(settings.controlOpacity),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hud.canPossessMabelHere || hud.mabelStatusHintFa.isNotBlank()) {
                    TouchActionCircle(
                        icon = Icons.Filled.RemoveRedEye,
                        label = if (hud.isMabelControlled) l10n(isFa, "الی", "Lily") else l10n(isFa, "میبل", "Mabel"),
                        active = hud.isMabelControlled || hud.canPossessMabelHere,
                        sizeDp = buttonDp,
                        testTag = "mabel_control_button",
                        onClick = { engine.toggleMabelPossession() }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!hud.isMabelControlled) {
                        TouchActionCircle(
                            icon = if (hud.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            label = l10n(isFa, "نور", "Light"),
                            active = hud.flashlightOn,
                            sizeDp = buttonDp,
                            testTag = "flashlight_button",
                            onClick = { engine.toggleFlashlight() }
                        )
                    }

                    if (!hud.isMabelControlled) {
                        TouchActionCircle(
                            icon = Icons.Filled.AirlineSeatLegroomReduced,
                            label = if (hud.isCrouching) l10n(isFa, "ایست", "Stand") else l10n(isFa, "خم", "Crouch"),
                            active = hud.isCrouching,
                            sizeDp = buttonDp,
                            testTag = "crouch_button",
                            onClick = { engine.toggleCrouchOrExitHide() }
                        )
                    }
                }

                if (!hud.isMabelControlled && !hud.isHiding) {
                    var holdingRun by remember { mutableStateOf(false) }
                    Surface(
                        color = if (holdingRun) CrimsonRibbon else ObsidianVoid.copy(alpha = 0.76f),
                        border = BorderStroke(1.5.dp, if (holdingRun) CrimsonGlow else TarnishedBrass.copy(alpha = 0.65f)),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(buttonDp)
                            .testTag("sprint_button")
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        holdingRun = true
                                        engine.inputRunning = true
                                        tryAwaitRelease()
                                        holdingRun = false
                                        engine.inputRunning = false
                                    }
                                )
                            }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                contentDescription = l10n(isFa, "نگه داشتن برای دویدن", "Hold to sprint"),
                                tint = AgedParchment,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(l10n(isFa, "دویدن", "Run"), style = MaterialTheme.typography.labelSmall, color = AgedParchment)
                        }
                    }
                }
            }
        }

        // 6. Modal Narrative & Gameplay Overlays
        overlays.activeNote?.let { note ->
            LoreNoteOverlay(isFa = isFa, note = note, onDismiss = onDismissOverlays)
        }
        overlays.activeDialogue?.let { dlg ->
            DialogueOverlay(
                isFa = isFa,
                dialogue = dlg,
                onChoiceSelected = onDialogueChoice,
                onDismiss = onDismissOverlays
            )
        }
        if (overlays.isPuzzleOpen) {
            BedroomPuzzleBoxOverlay(
                isFa = isFa,
                onDialClick = onPuzzleDialClick,
                onSubmitCode = onSubmitPuzzleCode,
                onDismiss = onDismissOverlays
            )
        }
        if (overlays.isLibraryPuzzleOpen) {
            LibraryBooksPuzzleOverlay(
                isFa = isFa,
                onBookTap = onPuzzleDialClick,
                onSubmitSequence = onSubmitLibrarySequence,
                onDismiss = onDismissOverlays
            )
        }
        if (overlays.isPauseMenuOpen) {
            PauseMenuOverlay(
                isFa = isFa,
                checkpointFa = engine.currentCheckpointFa,
                onResume = onTogglePause,
                onReloadCheckpoint = onReloadCheckpoint,
                onOpenSettings = onOpenSettings,
                onReturnMainMenu = onReturnMainMenu
            )
        }
        if (hud.isCaught) {
            CaughtOverlay(
                isFa = isFa,
                onReloadCheckpoint = onReloadCheckpoint,
                onReturnMainMenu = onReturnMainMenu
            )
        }
        if (hud.isSliceCompleted) {
            VerticalSliceCompleteOverlay(
                isFa = isFa,
                endingPreview = hud.endingPreview,
                mabelStatusHintFa = hud.mabelStatusHintFa,
                discoveredNotesCount = hud.discoveredNotesCount,
                onReplay = onReplaySlice,
                onOpenCompanion = onOpenCompanion,
                onReturnMainMenu = onReturnMainMenu
            )
        }
    }
}

@Composable
private fun TouchActionCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    sizeDp: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) CrimsonRibbon.copy(alpha = 0.88f) else ObsidianVoid.copy(alpha = 0.74f),
        border = BorderStroke(1.2.dp, if (active) TarnishedBrass else WeatheredBorder),
        shape = CircleShape,
        modifier = Modifier.size(sizeDp).testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = AgedParchment, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = AgedParchment)
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                        val clamped = if (dist > maxRadius && dist > 0f) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onMove((clamped.x / maxRadius).coerceIn(-1f, 1f), (-clamped.y / maxRadius).coerceIn(-1f, 1f))
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = sqrt(next.x * next.x + next.y * next.y)
                        val clamped = if (dist > maxRadius && dist > 0f) next * (maxRadius / dist) else next
                        knobOffset = clamped
                        onMove((clamped.x / maxRadius).coerceIn(-1f, 1f), (-clamped.y / maxRadius).coerceIn(-1f, 1f))
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.45f
            drawCircle(
                color = ObsidianVoid.copy(alpha = 0.55f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = TarnishedBrass.copy(alpha = 0.55f),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = AgedParchment.copy(alpha = 0.85f),
                radius = outerR * 0.38f,
                center = center + knobOffset
            )
        }
    }
}

@Composable
private fun AtmosphericVignetteOverlay(
    dangerLevel: Float,
    isMabelControlled: Boolean,
    isHiding: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (isHiding) {
            // Subtle dark wardrobe/under-bed peek framing
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.88f)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.55f
                )
            )
        }
        if (isMabelControlled) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, CrimsonRibbon.copy(alpha = 0.38f)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.65f
                )
            )
        } else if (dangerLevel > 0.25f) {
            val alpha = ((dangerLevel - 0.25f) * 0.65f).coerceIn(0f, 0.52f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, CrimsonRibbon.copy(alpha = alpha)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.62f
                )
            )
        }
    }
}
