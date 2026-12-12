package com.soniccontrol.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

// gains are in dB at 60 Hz, 230 Hz, 910 Hz, 3.6 kHz and 14 kHz
class Preset(
    val name: String,
    val note: String,
    val gains: List<Int>,
    val bass: Int,
    val surround: Int
)

val Presets = listOf(
    Preset("Flat", "Original sound", listOf(0, 0, 0, 0, 0), 0, 0),
    Preset("Music", "Warm and clear", listOf(4, 2, -1, 2, 4), 300, 200),
    Preset("Movies", "Wide, with clear speech", listOf(3, 0, 2, 3, 2), 400, 600),
    Preset("Gaming", "Sharper footsteps and effects", listOf(2, -1, 1, 5, 3), 200, 500),
    Preset("Bass", "Heavy low end", listOf(7, 4, 0, 0, 1), 700, 0),
    Preset("Vocal", "Voices up front", listOf(-3, -1, 4, 4, 1), 0, 0)
)

private val PresetFrequencies = listOf(60.0, 230.0, 910.0, 3600.0, 14000.0)

object AudioEngine {

    private var prefs: SharedPreferences? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    var enabled by mutableStateOf(false)
        private set
    var bass by mutableIntStateOf(0)
        private set
    var surround by mutableIntStateOf(0)
        private set
    var loudness by mutableIntStateOf(0)
        private set
    var preset by mutableStateOf("Flat")
        private set

    var minLevel = -1500
        private set
    var maxLevel = 1500
        private set

    val bandLevels = mutableStateListOf<Int>()
    val frequencies = mutableListOf<Int>()

    val hasEqualizer get() = equalizer != null
    val hasBass get() = bassBoost != null
    val hasSurround get() = virtualizer != null
    val hasLoudness get() = loudnessEnhancer != null

    fun init(context: Context) {
        if (prefs != null) return
        val saved = context.applicationContext
            .getSharedPreferences("sound", Context.MODE_PRIVATE)
        prefs = saved

        // Session 0 means the phone's overall output. Some phones refuse it.
        equalizer = runCatching { Equalizer(0, 0) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, 0) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, 0) }.getOrNull()
        loudnessEnhancer = runCatching { LoudnessEnhancer(0) }.getOrNull()

        equalizer?.let { eq ->
            runCatching {
                val range = eq.getBandLevelRange()
                minLevel = range[0].toInt()
                maxLevel = range[1].toInt()
                for (i in 0 until eq.getNumberOfBands().toInt()) {
                    frequencies.add(eq.getCenterFreq(i.toShort()) / 1000)
                    bandLevels.add(saved.getInt("band$i", 0))
                }
            }
        }

        enabled = saved.getBoolean("enabled", false)
        bass = saved.getInt("bass", 0)
        surround = saved.getInt("surround", 0)
        loudness = saved.getInt("loudness", 0)
        preset = saved.getString("preset", "Flat") ?: "Flat"
        apply()
    }

    fun power(context: Context, on: Boolean) {
        enabled = on
        apply()
        save()
        val intent = Intent(context, SoundService::class.java)
        runCatching {
            if (on) context.startForegroundService(intent)
            else context.stopService(intent)
        }
    }

    fun setBand(context: Context, index: Int, level: Int) {
        bandLevels[index] = level
        preset = "Custom"
        power(context, true)
    }

    fun changeBass(context: Context, value: Int) {
        bass = value
        preset = "Custom"
        power(context, true)
    }

    fun changeSurround(context: Context, value: Int) {
        surround = value
        preset = "Custom"
        power(context, true)
    }

    fun changeLoudness(context: Context, value: Int) {
        loudness = value
        power(context, true)
    }

    fun usePreset(context: Context, chosen: Preset) {
        frequencies.forEachIndexed { i, hz ->
            // Use the preset point closest to this phone's band
            val nearest = PresetFrequencies.indices.minByOrNull {
                abs(ln(PresetFrequencies[it]) - ln(hz.coerceAtLeast(1).toDouble()))
            } ?: 0
            bandLevels[i] = (chosen.gains[nearest] * 100).coerceIn(minLevel, maxLevel)
        }
        bass = chosen.bass
        surround = chosen.surround
        preset = chosen.name
        power(context, true)
    }

    private fun apply() {
        runCatching {
            equalizer?.let { eq ->
                bandLevels.forEachIndexed { i, level ->
                    eq.setBandLevel(i.toShort(), level.toShort())
                }
                eq.setEnabled(enabled)
            }
        }
        runCatching {
            bassBoost?.setStrength(bass.toShort())
            bassBoost?.setEnabled(enabled && bass > 0)
        }
        runCatching {
            virtualizer?.setStrength(surround.toShort())
            virtualizer?.setEnabled(enabled && surround > 0)
        }
        runCatching {
            loudnessEnhancer?.setTargetGain(loudness)
            loudnessEnhancer?.setEnabled(enabled && loudness > 0)
        }
    }

    private fun save() {
        val editor = prefs?.edit() ?: return
        editor.putBoolean("enabled", enabled)
        editor.putInt("bass", bass)
        editor.putInt("surround", surround)
        editor.putInt("loudness", loudness)
        editor.putString("preset", preset)
        bandLevels.forEachIndexed { i, level -> editor.putInt("band$i", level) }
        editor.apply()
    }
}

// Keeps the effects running while you use other apps
class SoundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("sound", "Sound effects", NotificationManager.IMPORTANCE_LOW)
        )

        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, "sound")
            .setContentTitle("Sonic Control is on")
            .setContentText("Tap to adjust your sound")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentIntent(open)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
        AudioEngine.init(this)
        return START_STICKY
    }
}
