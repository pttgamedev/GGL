package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceFullScreenMapPickerDialog
import com.ggl.girlguylove.ui.components.ViceLocationPickerMap
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun CreateMissionScreen(
    isSoloMode: Boolean,
    initialTitle: String = "",
    initialDesc: String = "",
    initialUseGps: Boolean = false,
    onRequestMyLocation: (onResult: (Double, Double) -> Unit) -> Unit,
    onSubmit: (
        title: String,
        description: String,
        lat: Double?,
        lng: Double?,
        locationLabel: String?,
        radiusMeters: Int,
        durationSeconds: Int
    ) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGglPalette.current
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var description by remember(initialDesc) { mutableStateOf(initialDesc) }
    var durationSeconds by remember { mutableIntStateOf(300) }
    var useGps by remember(initialUseGps) { mutableStateOf(initialUseGps) }
    var showFullScreenMap by remember { mutableStateOf(false) }
    var locationLabel by remember { mutableStateOf("") }
    var targetLat by remember { mutableDoubleStateOf(60.1699) }
    var targetLng by remember { mutableDoubleStateOf(24.9384) }
    var radiusMeters by remember { mutableIntStateOf(GameRules.DEFAULT_GPS_RADIUS_METERS) }

    val durationPresets = listOf(60, 180, 300, 600, 900, 1200, 1800)

    TropicalTwilightBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = palette.textPrimary)
                }
                Text(
                    text = if (isSoloMode) {
                        stringResource(R.string.create_mission_solo_title)
                    } else {
                        stringResource(R.string.create_mission_partner_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primary
                )
            }

            VicePopCard(
                headerTitle = stringResource(
                    if (isSoloMode) R.string.create_solo_reward_note else R.string.create_mission_reward_note
                ),
                headerBadge = if (isSoloMode) "+1 💰" else "+1 ❤️",
                headerBrush = if (isSoloMode) palette.coinBannerBrush else palette.bannerBrush,
                contentPadding = PaddingValues(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.field_mission_title)) },
                    placeholder = { Text(stringResource(R.string.field_mission_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.field_mission_desc)) },
                    placeholder = { Text(stringResource(R.string.field_mission_desc_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isSoloMode) {
                    Text(
                        text = "⏱ " + stringResource(R.string.create_solo_duration_label),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durationPresets.forEach { sec ->
                            val selected = durationSeconds == sec
                            val chipShape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(if (selected) palette.primary else palette.cardBottom)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.inkOutline else palette.primary.copy(alpha = 0.5f),
                                        shape = chipShape
                                    )
                                    .clickable { durationSeconds = sec }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = GameRules.formatDurationShort(sec),
                                    color = if (selected) palette.inkOutline else palette.textPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.toggle_gps_tag),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = useGps, onCheckedChange = { useGps = it })
                }

                if (useGps) {
                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        label = { Text(stringResource(R.string.field_location_name)) },
                        placeholder = { Text(stringResource(R.string.field_location_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ViceLocationPickerMap(
                        selectedLat = targetLat,
                        selectedLng = targetLng,
                        radiusMeters = radiusMeters,
                        onLocationSelected = { lat, lng ->
                            targetLat = lat
                            targetLng = lng
                        },
                        hintText = stringResource(R.string.map_tap_hint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )

                    VicePopButton(
                        text = stringResource(R.string.btn_open_fullscreen_map),
                        leadingIcon = Icons.Default.Map,
                        onClick = { showFullScreenMap = true },
                        brush = palette.progressBannerBrush,
                        modifier = Modifier.fillMaxWidth()
                    )

                    VicePopOutlinedButton(
                        text = stringResource(R.string.btn_use_my_location),
                        leadingIcon = Icons.Default.MyLocation,
                        onClick = {
                            onRequestMyLocation { lat, lng ->
                                targetLat = lat
                                targetLng = lng
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            VicePopButton(
                text = if (isSoloMode) {
                    stringResource(R.string.btn_save_solo_mission)
                } else {
                    stringResource(R.string.btn_send_mission_sms)
                },
                leadingIcon = if (isSoloMode) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.Send,
                onClick = {
                    onSubmit(
                        title,
                        description,
                        if (useGps) targetLat else null,
                        if (useGps) targetLng else null,
                        if (useGps) locationLabel else null,
                        radiusMeters,
                        durationSeconds
                    )
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showFullScreenMap) {
        ViceFullScreenMapPickerDialog(
            initialLat = targetLat,
            initialLng = targetLng,
            initialRadiusMeters = radiusMeters,
            initialLocationLabel = locationLabel,
            onRequestMyLocation = onRequestMyLocation,
            onConfirm = { newLat, newLng, newRadius, newLabel ->
                targetLat = newLat
                targetLng = newLng
                radiusMeters = newRadius
                if (newLabel.isNotBlank()) locationLabel = newLabel
                showFullScreenMap = false
            },
            onDismiss = { showFullScreenMap = false }
        )
    }
}
