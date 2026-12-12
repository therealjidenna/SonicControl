package com.soniccontrol.app

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val Black = Color(0xFF000000)
private val Panel = Color(0xFF1C1C1E)
private val Yellow = Color(0xFFFFD600)
private val Muted = Color(0xFF8E8E93)
private val Track = Color(0xFF3A3A3C)
private val White = Color(0xFFFFFFFF)

private val Tabs = listOf("⌂" to "Home", "♫" to "Equalizer", "★" to "Presets", "✦" to "Enhance")

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AudioEngine.init(this)
        if (AudioEngine.enabled) AudioEngine.power(this, true)

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        setContent {
            SonicControlApp(audioManager)
        }
    }
}

@Composable
fun SonicControlApp(audioManager: AudioManager) {

    var tab by remember { mutableIntStateOf(0) }

    BackHandler(enabled = tab != 0) { tab = 0 }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Yellow,
            secondary = Yellow,
            background = Black,
            surface = Panel,
            onPrimary = Black,
            onBackground = White,
            onSurface = White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Black) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                key(tab) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (tab) {
                            0 -> HomeScreen(audioManager) { tab = it }
                            1 -> EqualizerScreen()
                            2 -> PresetsScreen()
                            else -> EnhanceScreen()
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Panel)
                        .padding(vertical = 6.dp)
                ) {
                    Tabs.forEachIndexed { index, (symbol, label) ->
                        val color = if (tab == index) Yellow else Muted
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tab = index },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(symbol, color = color, fontSize = 22.sp)
                            Text(label, color = color, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(audioManager: AudioManager, open: (Int) -> Unit) {

    val maxVolume = remember {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volume by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    // Follow changes made with the phone's volume buttons
    LaunchedEffect(Unit) {
        while (true) {
            volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            delay(400)
        }
    }

    fun update(value: Int) {
        val wanted = value.coerceIn(0, maxVolume)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, wanted, 0)
        }
        volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    Title("Sonic Control", "Control. Enhance. Experience.")

    SectionCard {
        Text("MEDIA VOLUME", color = Muted, fontSize = 12.sp)
        Text(
            "${(volume * 100f / maxVolume).roundToInt()}%",
            color = Yellow,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold
        )
        YellowSlider(volume.toFloat(), 0f..maxVolume.toFloat()) {
            update(it.roundToInt())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = { update(volume - 1) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Track,
                    contentColor = Yellow
                )
            ) { Text("−", fontSize = 20.sp) }

            Button(onClick = { update(volume + 1) }) { Text("+", fontSize = 20.sp) }
        }
    }

    PowerCard()

    LinkCard("♫", "Equalizer", "Customize your sound") { open(1) }
    LinkCard("★", "Sound Presets", "Now: ${AudioEngine.preset}") { open(2) }
    LinkCard("✦", "Audio Enhancement", "Bass, surround and loudness") { open(3) }
}

@Composable
fun EqualizerScreen() {
    val context = LocalContext.current

    Title("Equalizer", "Preset: ${AudioEngine.preset}")
    PowerCard()

    if (!AudioEngine.hasEqualizer) {
        Unsupported("an equalizer")
        return
    }

    SectionCard {
        AudioEngine.bandLevels.forEachIndexed { index, level ->
            val hz = AudioEngine.frequencies[index]
            val name = if (hz >= 1000) "${hz / 1000f} kHz" else "$hz Hz"
            SliderRow(name, "${if (level > 0) "+" else ""}${level / 100} dB")
            YellowSlider(
                level.toFloat(),
                AudioEngine.minLevel.toFloat()..AudioEngine.maxLevel.toFloat()
            ) {
                AudioEngine.setBand(context, index, it.roundToInt())
            }
        }
    }
}

@Composable
fun PresetsScreen() {
    val context = LocalContext.current

    Title("Presets", "Tap one to apply it")

    Presets.forEach { preset ->
        val selected = AudioEngine.preset == preset.name
        LinkCard(
            symbol = if (selected) "✓" else "★",
            title = preset.name,
            subtitle = preset.note
        ) {
            AudioEngine.usePreset(context, preset)
        }
    }
}

@Composable
fun EnhanceScreen() {
    val context = LocalContext.current

    Title("Enhance", "Advanced audio controls")
    PowerCard()

    if (AudioEngine.hasBass) {
        SectionCard {
            SliderRow("Bass boost", "${AudioEngine.bass / 10}%")
            YellowSlider(AudioEngine.bass.toFloat(), 0f..1000f) {
                AudioEngine.changeBass(context, it.roundToInt())
            }
        }
    } else {
        Unsupported("bass boost")
    }

    if (AudioEngine.hasSurround) {
        SectionCard {
            SliderRow("Surround", "${AudioEngine.surround / 10}%")
            YellowSlider(AudioEngine.surround.toFloat(), 0f..1000f) {
                AudioEngine.changeSurround(context, it.roundToInt())
            }
            Text("Best with headphones", color = Muted, fontSize = 12.sp)
        }
    } else {
        Unsupported("surround sound")
    }

    if (AudioEngine.hasLoudness) {
        SectionCard {
            SliderRow("Loudness", "+${AudioEngine.loudness / 100} dB")
            YellowSlider(AudioEngine.loudness.toFloat(), 0f..1500f) {
                AudioEngine.changeLoudness(context, it.roundToInt())
            }
            Text(
                "High levels can distort and may harm your hearing or speaker.",
                color = Muted,
                fontSize = 12.sp
            )
        }
    } else {
        Unsupported("loudness boost")
    }
}

@Composable
fun Title(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
        Text(title, color = Yellow, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 14.sp)
    }
}

@Composable
fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(20.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
fun PowerCard() {
    val context = LocalContext.current

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Sound effects",
                color = White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = AudioEngine.enabled,
                onCheckedChange = { AudioEngine.power(context, it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = White,
                    checkedTrackColor = Yellow,
                    uncheckedThumbColor = White,
                    uncheckedTrackColor = Track,
                    uncheckedBorderColor = Track
                )
            )
        }
    }
}

@Composable
fun SliderRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = White, modifier = Modifier.weight(1f))
        Text(value, color = Yellow)
    }
}

@Composable
fun YellowSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = Yellow,
            activeTrackColor = Yellow,
            inactiveTrackColor = Track
        )
    )
}

@Composable
fun LinkCard(symbol: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(symbol, color = Yellow, fontSize = 27.sp)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Text("›", color = Yellow, fontSize = 28.sp)
    }
}

@Composable
fun Unsupported(feature: String) {
    SectionCard {
        Text("This phone doesn't allow $feature for all apps.", color = Muted)
    }
}
