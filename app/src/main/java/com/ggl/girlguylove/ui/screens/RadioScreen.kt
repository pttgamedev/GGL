package com.ggl.girlguylove.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.RadioStation
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun RadioScreen(
    uiState: GglUiState,
    onSelectStation: (RadioStation) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val palette = LocalGglPalette.current
    val activeStation = uiState.progress.radioStation
    val volume = uiState.progress.radioVolume
    val isPlaying = uiState.progress.soundEnabled && activeStation != RadioStation.OFF
    val musicStations = RadioStation.musicStations()
    val allStations = RadioStation.entries

    TropicalTwilightBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.radio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primary
                    )
                    ViceInfoIconButton(
                        title = stringResource(R.string.radio_title),
                        message = stringResource(R.string.radio_subtitle)
                    )
                }
            }

            item {
                VicePopCard(
                    headerTitle = "📻 " + stringResource(R.string.radio_now_playing),
                    headerBadge = stringResource(R.string.radio_channel_count, musicStations.size),
                    headerBrush = palette.bannerBrush,
                    accentColor = palette.primary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(activeStation.nameRes),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp
                            )
                            Text(
                                text = stringResource(activeStation.descRes),
                                color = palette.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        NeonEqualizerBars(isPlaying = isPlaying, barColor = palette.secondary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VicePopOutlinedButton(
                            text = "◀ " + stringResource(R.string.radio_prev_station),
                            onClick = {
                                val idx = musicStations.indexOf(activeStation)
                                val nextIdx = if (idx <= 0) musicStations.lastIndex else idx - 1
                                onSelectStation(musicStations[nextIdx])
                            },
                            borderColor = palette.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        VicePopOutlinedButton(
                            text = stringResource(R.string.radio_next_station) + " ▶",
                            onClick = {
                                val idx = musicStations.indexOf(activeStation)
                                val nextIdx = if (idx < 0 || idx >= musicStations.lastIndex) 0 else idx + 1
                                onSelectStation(musicStations[nextIdx])
                            },
                            borderColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.radio_volume_label, (volume * 100).toInt()),
                        color = palette.goldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Slider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.goldAccent,
                            activeTrackColor = palette.primary,
                            inactiveTrackColor = palette.background
                        )
                    )
                }
            }

            item {
                ViceSectionHeader(
                    text = stringResource(R.string.radio_channel_count, musicStations.size),
                    accentColor = palette.secondary
                )
            }

            items(allStations, key = { it.name }) { station ->
                val selected = activeStation == station
                val isOff = station == RadioStation.OFF
                val accent = if (isOff) palette.textMuted else palette.primary
                val shape = RoundedCornerShape(16.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val r = 16.dp.toPx()
                            drawRoundRect(
                                color = palette.inkOutline.copy(alpha = 0.65f),
                                topLeft = Offset(0f, 2.dp.toPx()),
                                size = Size(size.width, size.height),
                                cornerRadius = CornerRadius(r, r)
                            )
                        }
                        .clip(shape)
                        .background(
                            if (selected) palette.cardTop else palette.cardBottom.copy(alpha = 0.92f)
                        )
                        .border(
                            width = if (selected) 2.5.dp else 1.5.dp,
                            color = if (selected) accent else palette.inkOutline,
                            shape = shape
                        )
                        .clickable { onSelectStation(station) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) accent else palette.inkOutline.copy(alpha = 0.85f)
                            )
                            .border(1.dp, palette.inkOutline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isOff) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = null,
                                tint = if (selected) palette.inkOutline else palette.textMuted
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radio,
                                    contentDescription = null,
                                    tint = if (selected) palette.inkOutline else palette.secondary
                                )
                                Text(
                                    text = station.frequency,
                                    color = if (selected) palette.inkOutline else Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(station.nameRes),
                            color = if (selected) accent else palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = stringResource(station.descRes),
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (selected) {
                        Text(
                            text = "✓",
                            color = palette.goldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonEqualizerBars(
    isPlaying: Boolean,
    barColor: Color
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val barHeights = listOf(
        infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b1"
        ),
        infinite.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(310, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b2"
        ),
        infinite.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b3"
        ),
        infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b4"
        )
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(28.dp)
    ) {
        barHeights.forEach { anim ->
            val h = if (isPlaying) (26.dp * anim.value) else 4.dp
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isPlaying) barColor else barColor.copy(alpha = 0.3f))
            )
        }
    }
}
