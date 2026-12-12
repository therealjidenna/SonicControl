
package com.soniccontrol.app

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Black = Color(0xFF080808)
private val Panel = Color(0xFF171717)
private val Yellow = Color(0xFFFFD600)
private val Muted = Color(0xFF999999)
private val White = Color(0xFFFFFFFF)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val audioManager =
            getSystemService(Context.AUDIO_SERVICE) as AudioManager

        setContent {
            SonicControlApp(audioManager)
        }
    }
}

@Composable
fun SonicControlApp(audioManager: AudioManager) {

    val maxVolume = remember {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            .coerceAtLeast(1)
    }

    var volume by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                .toFloat()
        )
    }

    val percentage = (
        (volume / maxVolume) * 100
    ).roundToInt()

    fun updateVolume(value: Float) {
        val newVolume = value.roundToInt()
            .coerceIn(0, maxVolume)

        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            newVolume,
            0
        )

        volume = newVolume.toFloat()
    }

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

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Black
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {

                // HEADER

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column {
                        Text(
                            text = "SONIC CONTROL",
                            color = Yellow,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Control. Enhance. Experience.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        text = "⚙",
                        color = Yellow,
                        fontSize = 28.sp
                    )
                }

                Spacer(Modifier.height(38.dp))

                // VOLUME DASHBOARD

                Text(
                    text = "Your sound",
                    color = White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Panel,
                            RoundedCornerShape(28.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {

                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .background(
                                    Black,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {

                            Text(
                                text = "🔊",
                                fontSize = 48.sp
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "$percentage%",
                            color = Yellow,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "MEDIA VOLUME",
                            color = Muted,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(20.dp))

                        Slider(
                            value = volume,
                            onValueChange = {
                                updateVolume(it)
                            },
                            valueRange = 0f..maxVolume.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Yellow,
                                activeTrackColor = Yellow,
                                inactiveTrackColor =
                                    Color.DarkGray
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {

                            Button(
                                onClick = {
                                    updateVolume(volume - 1)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Black,
                                    contentColor = Yellow
                                )
                            ) {
                                Text("−")
                            }

                            Button(
                                onClick = {
                                    updateVolume(volume + 1)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Yellow,
                                    contentColor = Black
                                )
                            ) {
                                Text("+")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                Text(
                    text = "AUDIO TOOLS",
                    color = Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                ToolCard(
                    title = "Equalizer",
                    subtitle = "Customize your sound",
                    symbol = "♫"
                )

                ToolCard(
                    title = "Sound Presets",
                    subtitle = "Music, movies and gaming",
                    symbol = "★"
                )

                ToolCard(
                    title = "Audio Enhancement",
                    subtitle = "Advanced audio controls",
                    symbol = "✦"
                )

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Panel,
                            RoundedCornerShape(20.dp)
                        )
                        .padding(16.dp),
                    horizontalArrangement =
                        Arrangement.SpaceAround
                ) {

                    NavigationItem("⌂", "Home", true)
                    NavigationItem("♫", "Equalizer", false)
                    NavigationItem("★", "Presets", false)
                    NavigationItem("•••", "More", false)
                }
            }
        }
    }
}

@Composable
fun ToolCard(
    title: String,
    subtitle: String,
    symbol: String
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(
                Panel,
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = symbol,
            color = Yellow,
            fontSize = 27.sp
        )

        Spacer(Modifier.width(16.dp))

        Column {
            Text(
                text = title,
                color = White,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = subtitle,
                color = Muted,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = "›",
            color = Yellow,
            fontSize = 28.sp
        )
    }
}

@Composable
fun NavigationItem(
    symbol: String,
    label: String,
    selected: Boolean
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = symbol,
            color = if (selected) Yellow else Muted,
            fontSize = 23.sp
        )

        Text(
            text = label,
            color = if (selected) Yellow else Muted,
            fontSize = 10.sp
        )
    }
}
