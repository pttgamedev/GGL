package com.ggl.girlguylove.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private const val VICE_DARK_MAP_STYLE = "https://tiles.openfreemap.org/styles/dark"

@Suppress("DEPRECATION")
@Composable
fun ViceLocationPickerMap(
    selectedLat: Double,
    selectedLng: Double,
    radiusMeters: Int,
    onLocationSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
    hintText: String? = null
) {
    val palette = LocalGglPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.5.dp, palette.borderGlow.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
    ) {
        // Stylized Vice radar grid underneath while tiles load or if offline
        ViceRadarGridBackdrop(
            accentColor = palette.primary,
            modifier = Modifier.fillMaxSize()
        )

        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        map.setStyle(Style.Builder().fromUri(VICE_DARK_MAP_STYLE)) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(selectedLat, selectedLng))
                                .zoom(14.5)
                                .build()
                            map.addMarker(MarkerOptions().position(LatLng(selectedLat, selectedLng)))
                        }
                        map.addOnMapClickListener { point ->
                            onLocationSelected(point.latitude, point.longitude)
                            true
                        }
                    }
                }
            },
            update = { view ->
                view.getMapAsync { map ->
                    map.clear()
                    val pos = LatLng(selectedLat, selectedLng)
                    map.addMarker(MarkerOptions().position(pos))
                    map.cameraPosition = CameraPosition.Builder()
                        .target(pos)
                        .zoom(14.5)
                        .build()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Neon target radius indicator overlay in the center
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusPx = (radiusMeters / 300f).coerceIn(0.2f, 1f) * (size.minDimension * 0.25f)
            drawCircle(
                color = palette.primary.copy(alpha = 0.14f),
                radius = radiusPx,
                center = center
            )
            drawCircle(
                color = palette.primary.copy(alpha = 0.7f),
                radius = radiusPx,
                center = center,
                style = Stroke(width = 3f)
            )
        }

        if (!hintText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$hintText (${radiusMeters} m)",
                    color = palette.textPrimary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ViceRadarGridBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 48f
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = accentColor.copy(alpha = 0.08f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = accentColor.copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}
