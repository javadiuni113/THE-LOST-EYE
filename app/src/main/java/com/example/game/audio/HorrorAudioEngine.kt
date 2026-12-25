package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.GameSettings
import com.example.game.world.SoundEffect
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural horror audio synthesizer (Placeholder Audio Engine).
 * Generates Gothic ambient sub-bass drone, Watcher proximity heartbeat,
 * distinct footsteps, flashlight click, door creak, and Mabel's glitchy robotic tone
 * completely offline without requiring external audio packs.
 */
class HorrorAudioEngine {

    private data class ActiveTone(
        val type: SoundEffect,
        var ageSec: Float = 0f,
        val durationSec: Float
    )

    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private val pendingSfx = ConcurrentLinkedQueue<SoundEffect>()

    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var watcherDangerLevel: Float = 0f
    @Volatile var isInGameplay: Boolean = false

    fun start() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({ runSynthLoop() }, "HorrorAudioSynth").apply {
            priority = Thread.NORM_PRIORITY
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
    }

    fun playSfx(effect: SoundEffect) {
        if (pendingSfx.size < 8) {
            pendingSfx.offer(effect)
        }
    }

    private fun runSynthLoop() {
        val sampleRate = 22050
        val chunkFrames = 512
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val pcm = ShortArray(chunkFrames)
        val activeTones = mutableListOf<ActiveTone>()
        var timeSec = 0.0
        var heartbeatPhase = 0.0

        try {
            track.play()
            while (running.get()) {
                while (true) {
                    val sfx = pendingSfx.poll() ?: break
                    val dur = when (sfx) {
                        SoundEffect.FLASHLIGHT_CLICK, SoundEffect.PUZZLE_DIAL -> 0.06f
                        SoundEffect.FOOTSTEP_LILY -> 0.11f
                        SoundEffect.FOOTSTEP_WATCHER -> 0.24f
                        SoundEffect.PICKUP -> 0.26f
                        SoundEffect.DOOR_LOCKED -> 0.18f
                        SoundEffect.DOOR_UNLOCK -> 0.45f
                        SoundEffect.HIDE_RUSTLE -> 0.22f
                        SoundEffect.MABEL_GLITCH_VOICE -> 0.42f
                        SoundEffect.WATCHER_STING -> 0.72f
                    }
                    activeTones.add(ActiveTone(sfx, 0f, dur))
                }

                val s = settings
                val master = s.masterVolume.coerceIn(0f, 1f)
                val musicGain = master * s.musicVolume * 0.20f
                val sfxGain = master * s.sfxVolume * 0.48f
                val voiceGain = master * s.voiceVolume * 0.45f
                val danger = if (isInGameplay) watcherDangerLevel.coerceIn(0f, 1f) else 0f
                val dt = 1.0 / sampleRate

                for (i in 0 until chunkFrames) {
                    timeSec += dt
                    var sample = 0.0

                    // 1. Eerie Gothic low drone + slow wind swell
                    val swell = 0.6 + 0.4 * sin(timeSec * 0.35)
                    val drone = (sin(2.0 * PI * 52.0 * timeSec) * 0.55 +
                        sin(2.0 * PI * 78.2 * timeSec) * 0.28 +
                        sin(2.0 * PI * 116.5 * timeSec) * 0.12) * swell
                    sample += drone * musicGain

                    // 2. Dynamic Heartbeat when THE WATCHER approaches
                    if (danger > 0.18f) {
                        val bpm = 58.0 + danger * 82.0
                        heartbeatPhase += (bpm / 60.0) * dt
                        if (heartbeatPhase >= 1.0) heartbeatPhase -= 1.0
                        val thump1 = exp(-((heartbeatPhase - 0.06) * 28.0).let { it * it })
                        val thump2 = exp(-((heartbeatPhase - 0.22) * 32.0).let { it * it }) * 0.65
                        val hbTone = sin(2.0 * PI * 58.0 * timeSec) * (thump1 + thump2)
                        sample += hbTone * master * danger * 0.55
                    }

                    // 3. One-shot SFX & Mabel robotic glitch voice cues
                    val iter = activeTones.iterator()
                    while (iter.hasNext()) {
                        val tone = iter.next()
                        val t = tone.ageSec.toDouble()
                        val env = (1.0 - (t / tone.durationSec)).coerceIn(0.0, 1.0)
                        val wave = when (tone.type) {
                            SoundEffect.FLASHLIGHT_CLICK -> (Random.nextDouble(-1.0, 1.0) * exp(-t * 95.0)) * sfxGain
                            SoundEffect.PUZZLE_DIAL -> sin(2.0 * PI * 720.0 * t) * exp(-t * 60.0) * sfxGain * 0.65
                            SoundEffect.FOOTSTEP_LILY -> sin(2.0 * PI * (120.0 - t * 400.0) * t) * exp(-t * 32.0) * sfxGain * 0.42
                            SoundEffect.FOOTSTEP_WATCHER -> sin(2.0 * PI * (68.0 - t * 90.0) * t) * exp(-t * 14.0) * sfxGain * 0.95
                            SoundEffect.PICKUP -> (sin(2.0 * PI * 520.0 * t) + sin(2.0 * PI * 780.0 * t) * 0.5) * env * sfxGain * 0.55
                            SoundEffect.DOOR_LOCKED -> sin(2.0 * PI * 145.0 * t) * exp(-t * 20.0) * sfxGain * 0.7
                            SoundEffect.DOOR_UNLOCK -> (sin(2.0 * PI * (190.0 + t * 180.0) * t) * 0.6 + Random.nextDouble(-0.2, 0.2)) * env * sfxGain * 0.75
                            SoundEffect.HIDE_RUSTLE -> Random.nextDouble(-0.45, 0.45) * env * sfxGain * 0.6
                            SoundEffect.MABEL_GLITCH_VOICE -> {
                                // Glitchy chopped robotic porcelain-box tone
                                val chop = if (((t * 24.0).toInt() % 3) == 0) 0.15 else 1.0
                                val pitch = 340.0 + sin(t * 42.0) * 95.0
                                (sin(2.0 * PI * pitch * t) * 0.55 + Random.nextDouble(-0.35, 0.35)) * chop * env * voiceGain
                            }
                            SoundEffect.WATCHER_STING -> {
                                // Tense dissonant tritone horror swell (non-harsh)
                                (sin(2.0 * PI * 110.0 * t) * 0.5 + sin(2.0 * PI * 155.5 * t) * 0.45) * env * sfxGain * 0.85
                            }
                        }
                        sample += wave
                        tone.ageSec += dt.toFloat()
                        if (tone.ageSec >= tone.durationSec) {
                            iter.remove()
                        }
                    }

                    val clamped = sample.coerceIn(-0.95, 0.95)
                    pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(pcm, 0, chunkFrames)
            }
        } catch (_: Throwable) {
            // Gracefully stop audio if device audio sink is unavailable
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }
}
