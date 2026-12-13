package com.yousufjamil.myjquran.accessories

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AudioPlayer(
    mediaPlayer: MediaPlayer,
    isPlaying: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(isPlaying) {
        var sliderPosition by remember { mutableFloatStateOf(0f) }
        var isUserDragging by remember { mutableStateOf(false) }

        val duration = remember(isPlaying, mediaPlayer) {
            try {
                if (mediaPlayer.duration > 0) mediaPlayer.duration.toFloat() else 1f
            } catch (e: Exception) {
                1f
            }
        }

        LaunchedEffect(isPlaying) {
            while (isPlaying) {
                if (!isUserDragging) {
                    try {
                        sliderPosition = mediaPlayer.currentPosition.toFloat()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                delay(100.milliseconds)
            }
        }

        Column(
            modifier = modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Slider(
                value = sliderPosition.coerceIn(0f, duration),
                onValueChange = { newValue ->
                    isUserDragging = true
                    sliderPosition = newValue
                },
                onValueChangeFinished = {
                    try {
                        mediaPlayer.seekTo(sliderPosition.toInt())
                    } catch (e: Exception) {

                    }
                    isUserDragging = false
                },
                valueRange = 0f..duration,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Button(onClick = {
                    try {
                        mediaPlayer.seekTo(0)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    sliderPosition = 0f
                    onReset()
                }) {
                    Image(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reset",
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
                    )
                }
            }
        }
    }
}