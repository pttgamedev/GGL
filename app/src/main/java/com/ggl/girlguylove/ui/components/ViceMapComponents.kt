package com.ggl.girlguylove.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val VICE_DARK_MAP_STYLE = "https://tiles.openfreemap.org/styles/dark"

data class PlaceSearchResult(
    val displayName: String,
    val shortLabel: String,
    val lat: Double,
    val lng: Double
)

data class LocalAreaContext(
    val city: String? = null,
    val country: String? = null,
    val countryCode: String? = null
) {
    fun displayLabel(): String = listOfNotNull(
        city?.takeIf { it.isNotBlank() },
        country?.takeIf { it.isNotBlank() }
    ).joinToString(", ")
}

@Suppress("DEPRECATION")
suspend fun resolveLocalArea(
    context: Context,
    lat: Double,
    lng: Double
): LocalAreaContext = withContext(Dispatchers.IO) {
    var city: String? = null
    var country: String? = null
    var countryCode: String? = null

    runCatching {
        val geocoder = Geocoder(context, Locale.getDefault())
        val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
        if (addr != null) {
            city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            country = addr.countryName
            countryCode = addr.countryCode?.lowercase(Locale.ROOT)?.takeIf { it.length == 2 }
        }
    }

    if (city.isNullOrBlank() || countryCode.isNullOrBlank()) {
        runCatching {
            val latStr = String.format(Locale.US, "%.6f", lat)
            val lngStr = String.format(Locale.US, "%.6f", lng)
            val langTag = Locale.getDefault().language.ifBlank { "fi" }
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$latStr&lon=$lngStr&zoom=10&addressdetails=1&accept-language=$langTag")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "GoGetLove-Android/1.0 (pttgamedev@gmail.com)")
                connectTimeout = 4000
                readTimeout = 4000
            }
            conn.inputStream.bufferedReader().use { reader ->
                val obj = JSONObject(reader.readText())
                val address = obj.optJSONObject("address")
                if (address != null) {
                    if (city.isNullOrBlank()) {
                        city = listOf("city", "town", "municipality", "village", "county")
                            .firstNotNullOfOrNull { key -> address.optString(key).takeIf { it.isNotBlank() } }
                    }
                    if (country.isNullOrBlank()) {
                        country = address.optString("country").takeIf { it.isNotBlank() }
                    }
                    if (countryCode.isNullOrBlank()) {
                        countryCode = address.optString("country_code").lowercase(Locale.ROOT).takeIf { it.length == 2 }
                    }
                }
            }
        }
    }

    if (countryCode.isNullOrBlank()) {
        countryCode = Locale.getDefault().country.lowercase(Locale.ROOT).takeIf { it.length == 2 }
    }

    LocalAreaContext(city = city, country = country, countryCode = countryCode)
}

private fun queryNominatim(
    query: String,
    countryCode: String?,
    viewbox: String,
    bounded: Boolean
): List<PlaceSearchResult> = runCatching {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val langTag = Locale.getDefault().language.ifBlank { "fi" }
    val countryParam = countryCode?.takeIf { it.length == 2 }?.let { "&countrycodes=$it" }.orEmpty()
    val boundedParam = if (bounded) "&bounded=1" else ""
    val url = URL(
        "https://nominatim.openstreetmap.org/search?format=json&limit=5&addressdetails=1" +
            "&accept-language=$langTag&viewbox=$viewbox$boundedParam$countryParam&q=$encoded"
    )
    val conn = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "GoGetLove-Android/1.0 (pttgamedev@gmail.com)")
        connectTimeout = 5000
        readTimeout = 5000
    }
    conn.inputStream.bufferedReader().use { reader ->
        val arr = JSONArray(reader.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val display = item.optString("display_name")
                val lat = item.optString("lat").toDoubleOrNull()
                val lng = item.optString("lon").toDoubleOrNull()
                if (display.isNotBlank() && lat != null && lng != null) {
                    val short = display.split(",").take(2).joinToString(", ").trim()
                    add(PlaceSearchResult(display, short.ifBlank { display }, lat, lng))
                }
            }
        }
    }
}.getOrDefault(emptyList())

@Suppress("DEPRECATION")
suspend fun searchPlaces(
    context: Context,
    query: String,
    biasLat: Double = 60.1699,
    biasLng: Double = 24.9384,
    area: LocalAreaContext? = null
): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.length < 2) return@withContext emptyList()

    val effectiveArea = area ?: resolveLocalArea(context, biasLat, biasLng)
    val minLon = String.format(Locale.US, "%.5f", biasLng - 0.25)
    val maxLat = String.format(Locale.US, "%.5f", biasLat + 0.25)
    val maxLon = String.format(Locale.US, "%.5f", biasLng + 0.25)
    val minLat = String.format(Locale.US, "%.5f", biasLat - 0.25)
    val viewbox = "$minLon,$maxLat,$maxLon,$minLat"

    val areaSuffix = listOfNotNull(
        effectiveArea.city?.takeIf { it.isNotBlank() },
        effectiveArea.country?.takeIf { it.isNotBlank() }
    ).joinToString(", ")

    val enrichedQuery = if (!clean.contains(",") && areaSuffix.isNotBlank()) {
        "$clean, $areaSuffix"
    } else {
        clean
    }

    // Pass 1: Local city + country enriched query biased to viewbox & countrycodes
    var results = if (enrichedQuery != clean) {
        queryNominatim(
            query = enrichedQuery,
            countryCode = effectiveArea.countryCode,
            viewbox = viewbox,
            bounded = false
        )
    } else {
        emptyList()
    }

    // Pass 2: Raw query still constrained to local countrycodes & viewbox
    if (results.isEmpty()) {
        results = queryNominatim(
            query = clean,
            countryCode = effectiveArea.countryCode,
            viewbox = viewbox,
            bounded = false
        )
    }

    // Pass 3: Android bounded Geocoder fallback around current area
    if (results.isEmpty()) {
        results = runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(
                enrichedQuery,
                5,
                (biasLat - 0.5).coerceAtLeast(-90.0),
                (biasLng - 0.5).coerceAtLeast(-180.0),
                (biasLat + 0.5).coerceAtMost(90.0),
                (biasLng + 0.5).coerceAtMost(180.0)
            ).orEmpty()
            addresses.mapNotNull { addr ->
                val line = (0..addr.maxAddressLineIndex)
                    .mapNotNull { idx -> addr.getAddressLine(idx) }
                    .joinToString(", ")
                    .ifBlank { addr.featureName ?: clean }
                val short = addr.featureName ?: line.substringBefore(",")
                PlaceSearchResult(line, short, addr.latitude, addr.longitude)
            }
        }.getOrDefault(emptyList())
    }

    results.sortedBy { GameRules.distanceMeters(biasLat, biasLng, it.lat, it.lng) }
}

@Suppress("DEPRECATION")
@Composable
fun ViceLocationPickerMap(
    selectedLat: Double,
    selectedLng: Double,
    radiusMeters: Int,
    onLocationSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
    hintText: String? = null,
    onMapReady: ((MapLibreMap) -> Unit)? = null
) {
    val palette = LocalGglPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }
    var lastMarkerPos by remember { mutableStateOf<Pair<Double, Double>?>(null) }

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
            .border(2.dp, palette.inkOutline, RoundedCornerShape(18.dp))
    ) {
        ViceRadarGridBackdrop(
            accentColor = palette.primary,
            modifier = Modifier.fillMaxSize()
        )

        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        map.uiSettings.isZoomGesturesEnabled = true
                        map.uiSettings.isScrollGesturesEnabled = true
                        map.uiSettings.isRotateGesturesEnabled = false
                        map.setStyle(Style.Builder().fromUri(VICE_DARK_MAP_STYLE)) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(selectedLat, selectedLng))
                                .zoom(14.5)
                                .build()
                            map.addMarker(MarkerOptions().position(LatLng(selectedLat, selectedLng)))
                            lastMarkerPos = selectedLat to selectedLng
                        }
                        map.addOnMapClickListener { point ->
                            onLocationSelected(point.latitude, point.longitude)
                            true
                        }
                        onMapReady?.invoke(map)
                    }
                }
            },
            update = { view ->
                view.getMapAsync { map ->
                    if (lastMarkerPos?.first != selectedLat || lastMarkerPos?.second != selectedLng) {
                        map.clear()
                        val pos = LatLng(selectedLat, selectedLng)
                        map.addMarker(MarkerOptions().position(pos))
                        val currentZoom = map.cameraPosition.zoom.takeIf { it > 1.0 } ?: 14.5
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(pos, currentZoom),
                            300
                        )
                        lastMarkerPos = selectedLat to selectedLng
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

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
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$hintText (${radiusMeters} m)",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ViceFullScreenMapPickerDialog(
    initialLat: Double,
    initialLng: Double,
    initialRadiusMeters: Int,
    initialLocationLabel: String,
    onRequestMyLocation: (onResult: (Double, Double) -> Unit) -> Unit,
    onConfirm: (lat: Double, lng: Double, radiusMeters: Int, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lat by remember { mutableDoubleStateOf(initialLat) }
    var lng by remember { mutableDoubleStateOf(initialLng) }
    var radiusMeters by remember { mutableIntStateOf(initialRadiusMeters) }
    var locationLabel by remember { mutableStateOf(initialLocationLabel) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var localArea by remember { mutableStateOf<LocalAreaContext?>(null) }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            onRequestMyLocation { curLat, curLng ->
                lat = curLat
                lng = curLng
                mapRef?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(curLat, curLng), 15.0),
                    350
                )
            }
        }
    }

    LaunchedEffect(lat, lng) {
        localArea = resolveLocalArea(context, lat, lng)
    }

    fun runSearch() {
        val q = searchQuery.trim()
        if (q.length < 2) return
        searching = true
        scope.launch {
            searchResults = searchPlaces(
                context = context,
                query = q,
                biasLat = lat,
                biasLng = lng,
                area = localArea
            )
            searching = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TropicalTwilightBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row + Search Box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = palette.textPrimary)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.map_search_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        trailingIcon = {
                            IconButton(onClick = { runSearch() }) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = palette.primary)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                val areaText = localArea?.displayLabel().orEmpty()
                if (areaText.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.map_search_area_chip, areaText),
                        color = palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (searching) {
                    Text(
                        text = stringResource(R.string.map_searching),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                if (searchResults.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface.copy(alpha = 0.96f))
                            .border(2.dp, palette.inkOutline, RoundedCornerShape(14.dp)),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(searchResults) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        lat = item.lat
                                        lng = item.lng
                                        locationLabel = item.shortLabel
                                        searchResults = emptyList()
                                        mapRef?.animateCamera(
                                            CameraUpdateFactory.newLatLngZoom(LatLng(item.lat, item.lng), 15.8),
                                            450
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = item.shortLabel,
                                    color = palette.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.displayName,
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Full-screen Zoomable Map Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    ViceLocationPickerMap(
                        selectedLat = lat,
                        selectedLng = lng,
                        radiusMeters = radiusMeters,
                        onLocationSelected = { newLat, newLng ->
                            lat = newLat
                            lng = newLng
                        },
                        hintText = stringResource(R.string.map_tap_hint),
                        onMapReady = { map -> mapRef = map },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Floating Zoom + My Location controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MapCircleAction(
                            icon = Icons.Default.Add,
                            onClick = { mapRef?.animateCamera(CameraUpdateFactory.zoomIn(), 250) }
                        )
                        MapCircleAction(
                            icon = Icons.Default.Remove,
                            onClick = { mapRef?.animateCamera(CameraUpdateFactory.zoomOut(), 250) }
                        )
                        MapCircleAction(
                            icon = Icons.Default.MyLocation,
                            tint = palette.goldAccent,
                            onClick = {
                                onRequestMyLocation { curLat, curLng ->
                                    lat = curLat
                                    lng = curLng
                                    mapRef?.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(curLat, curLng), 16.0),
                                        400
                                    )
                                }
                            }
                        )
                    }
                }

                // Radius & Confirm Panel
                VicePopCard {
                    Text(
                        text = stringResource(R.string.slider_radius, radiusMeters),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Slider(
                        value = radiusMeters.toFloat(),
                        onValueChange = { radiusMeters = it.toInt() },
                        valueRange = GameRules.MIN_GPS_RADIUS_METERS.toFloat()..GameRules.MAX_GPS_RADIUS_METERS.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.goldAccent,
                            activeTrackColor = palette.primary
                        )
                    )
                    VicePopButton(
                        text = stringResource(R.string.map_confirm_btn),
                        onClick = { onConfirm(lat, lng, radiusMeters, locationLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MapCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val palette = LocalGglPalette.current
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(palette.inkOutline.copy(alpha = 0.9f))
            .border(2.dp, tint ?: palette.primary, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: palette.primary,
            modifier = Modifier.size(22.dp)
        )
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
