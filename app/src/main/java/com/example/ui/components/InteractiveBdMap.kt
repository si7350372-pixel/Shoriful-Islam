package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BangladeshGeoData
import com.example.data.ServiceCatalog
import com.example.model.GeoPointBd
import com.example.ui.theme.MapLandTint
import com.example.ui.theme.MapLandTintDark
import com.example.ui.theme.MapWaterTint
import com.example.ui.theme.MapWaterTintDark
import kotlin.math.hypot

data class MapPinItem(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val color: Color,
    val isPublicPlace: Boolean = false
)

/**
 * Interactive Mercator-projected vector map of Bangladesh supporting smooth pan/zoom,
 * real Lat/Lng pin plotting, user GPS marker, tap selection, and shop pin-picker mode.
 * Works reliably offline or without requiring a Google Maps API key.
 */
@Composable
fun InteractiveBdMap(
    pins: List<MapPinItem>,
    userLocation: GeoPointBd,
    selectedPinId: String? = null,
    focusPoint: GeoPointBd? = null,
    pickMode: Boolean = false,
    pickedPoint: GeoPointBd? = null,
    onPinSelected: (MapPinItem) -> Unit = {},
    onLocationPicked: (GeoPointBd) -> Unit = {},
    showControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val waterColor = if (isDark) MapWaterTintDark else MapWaterTint
    val landColor = if (isDark) MapLandTintDark else MapLandTint
    val borderColor = if (isDark) Color(0xFF4CA986) else Color(0xFF006A4E)
    val riverColor = if (isDark) Color(0xFF285F63) else Color(0xFF84C6C0)
    val gridColor = if (isDark) Color(0x22FFFFFF) else Color(0x16006A4E)
    val labelColor = if (isDark) android.graphics.Color.argb(200, 220, 238, 228) else android.graphics.Color.argb(210, 19, 32, 25)
    val userDotColor = MaterialTheme.colorScheme.secondary

    var zoom by remember { mutableFloatStateOf(if (focusPoint != null) 2.2f else 1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var canvasHeight by remember { mutableFloatStateOf(1f) }

    fun normalizedX(lng: Double): Float {
        return ((lng - BangladeshGeoData.MIN_LNG) / (BangladeshGeoData.MAX_LNG - BangladeshGeoData.MIN_LNG)).toFloat()
    }

    fun normalizedY(lat: Double): Float {
        return (1.0 - (lat - BangladeshGeoData.MIN_LAT) / (BangladeshGeoData.MAX_LAT - BangladeshGeoData.MIN_LAT)).toFloat()
    }

    fun geoToScreen(lat: Double, lng: Double, w: Float, h: Float): Offset {
        val pad = minOf(w, h) * 0.08f
        val innerW = (w - pad * 2f).coerceAtLeast(1f)
        val innerH = (h - pad * 2f).coerceAtLeast(1f)
        val baseX = pad + normalizedX(lng) * innerW
        val baseY = pad + normalizedY(lat) * innerH
        val cx = w / 2f
        val cy = h / 2f
        return Offset(
            x = cx + (baseX - cx) * zoom + panOffset.x,
            y = cy + (baseY - cy) * zoom + panOffset.y
        )
    }

    fun screenToGeo(pos: Offset, w: Float, h: Float): GeoPointBd {
        val pad = minOf(w, h) * 0.08f
        val innerW = (w - pad * 2f).coerceAtLeast(1f)
        val innerH = (h - pad * 2f).coerceAtLeast(1f)
        val cx = w / 2f
        val cy = h / 2f
        val baseX = (pos.x - panOffset.x - cx) / zoom + cx
        val baseY = (pos.y - panOffset.y - cy) / zoom + cy
        val nx = ((baseX - pad) / innerW).coerceIn(0f, 1f)
        val ny = ((baseY - pad) / innerH).coerceIn(0f, 1f)
        val lng = BangladeshGeoData.MIN_LNG + nx * (BangladeshGeoData.MAX_LNG - BangladeshGeoData.MIN_LNG)
        val lat = BangladeshGeoData.MAX_LAT - ny * (BangladeshGeoData.MAX_LAT - BangladeshGeoData.MIN_LAT)
        return GeoPointBd(lat, lng)
    }

    LaunchedEffect(focusPoint, canvasWidth, canvasHeight) {
        if (focusPoint != null && canvasWidth > 10f && canvasHeight > 10f) {
            val pad = minOf(canvasWidth, canvasHeight) * 0.08f
            val innerW = (canvasWidth - pad * 2f).coerceAtLeast(1f)
            val innerH = (canvasHeight - pad * 2f).coerceAtLeast(1f)
            val baseX = pad + normalizedX(focusPoint.longitude) * innerW
            val baseY = pad + normalizedY(focusPoint.latitude) * innerH
            val cx = canvasWidth / 2f
            val cy = canvasHeight / 2f
            val targetZoom = maxOf(zoom, 1.85f)
            zoom = targetZoom
            panOffset = Offset(
                x = -(baseX - cx) * targetZoom,
                y = -(baseY - cy) * targetZoom
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(waterColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("interactive_bd_map_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.95f, 9f)
                        panOffset += pan
                    }
                }
                .pointerInput(pins, pickMode, zoom, panOffset) {
                    detectTapGestures { tapOffset ->
                        if (pickMode) {
                            val geo = screenToGeo(tapOffset, size.width.toFloat(), size.height.toFloat())
                            onLocationPicked(geo)
                        } else {
                            var closest: MapPinItem? = null
                            var bestDist = 48f
                            for (pin in pins) {
                                val pt = geoToScreen(pin.latitude, pin.longitude, size.width.toFloat(), size.height.toFloat())
                                val d = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    closest = pin
                                }
                            }
                            if (closest != null) onPinSelected(closest)
                        }
                    }
                }
        ) {
            canvasWidth = size.width
            canvasHeight = size.height

            // Subtle lat/lng graticule grid
            val step = 6
            for (i in 1 until step) {
                val x = size.width * i / step
                val y = size.height * i / step
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            // Bangladesh land polygon
            val bdPath = Path().apply {
                BangladeshGeoData.borderPolygon.forEachIndexed { idx, pt ->
                    val p = geoToScreen(pt.latitude, pt.longitude, size.width, size.height)
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(bdPath, color = landColor)
            drawPath(
                bdPath,
                color = borderColor.copy(alpha = 0.55f),
                style = Stroke(width = 3f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )

            // Major river paths
            listOf(
                BangladeshGeoData.padmaRiver,
                BangladeshGeoData.jamunaRiver,
                BangladeshGeoData.meghnaRiver
            ).forEach { river ->
                val rPath = Path().apply {
                    river.forEachIndexed { idx, pt ->
                        val p = geoToScreen(pt.latitude, pt.longitude, size.width, size.height)
                        if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                }
                drawPath(
                    rPath,
                    color = riverColor,
                    style = Stroke(width = (3.5f * zoom).coerceAtMost(10f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Division labels for geographic orientation
            val textPaint = android.graphics.Paint().apply {
                color = labelColor
                textSize = (24f * (0.85f + zoom * 0.06f)).coerceAtMost(34f)
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
            }
            BangladeshGeoData.divisions.forEach { div ->
                val p = geoToScreen(div.lat, div.lng, size.width, size.height)
                drawCircle(borderColor.copy(alpha = 0.3f), radius = 5f, center = p)
                drawContext.canvas.nativeCanvas.drawText(div.nameEn, p.x, p.y - 10f, textPaint)
            }

            // User reference / GPS dot
            val userPt = geoToScreen(userLocation.latitude, userLocation.longitude, size.width, size.height)
            drawCircle(userDotColor.copy(alpha = 0.22f), radius = 26f, center = userPt)
            drawCircle(Color.White, radius = 12f, center = userPt)
            drawCircle(userDotColor, radius = 8f, center = userPt)

            // Service pins
            pins.forEach { pin ->
                val pt = geoToScreen(pin.latitude, pin.longitude, size.width, size.height)
                val isSelected = pin.id == selectedPinId
                val pinRadius = if (isSelected) 18f else if (pin.isPublicPlace) 10f else 13f
                if (isSelected) {
                    drawCircle(pin.color.copy(alpha = 0.28f), radius = 32f, center = pt)
                }
                drawCircle(Color.White, radius = pinRadius + 3f, center = pt)
                drawCircle(pin.color, radius = pinRadius, center = pt)
                drawCircle(Color.White, radius = pinRadius * 0.34f, center = pt)
            }

            // Picked shop pin in registration mode
            if (pickMode && pickedPoint != null) {
                val p = geoToScreen(pickedPoint.latitude, pickedPoint.longitude, size.width, size.height)
                drawCircle(borderColor.copy(alpha = 0.25f), radius = 32f, center = p)
                drawCircle(Color.White, radius = 16f, center = p)
                drawCircle(borderColor, radius = 12f, center = p)
            }
        }

        // Top badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 2.dp
        ) {
            Text(
                text = if (pickMode) "Tap map to pin shop location" else "Bangladesh Geo Map · ${pins.size} pins",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(
                        onClick = { zoom = (zoom * 1.45f).coerceAtMost(9f) },
                        modifier = Modifier.testTag("map_zoom_in")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(
                        onClick = { zoom = (zoom / 1.45f).coerceAtLeast(0.95f) },
                        modifier = Modifier.testTag("map_zoom_out")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(
                        onClick = {
                            zoom = 1.0f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("map_recenter")
                    ) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Show all Bangladesh")
                    }
                }
            }
        }
    }
}

fun providerToMapPin(id: String, name: String, lat: Double, lng: Double, categoryId: String, isPublic: Boolean = false): MapPinItem {
    val cat = ServiceCatalog.byId(categoryId)
    return MapPinItem(
        id = id,
        title = name,
        latitude = lat,
        longitude = lng,
        color = cat.tint,
        isPublicPlace = isPublic
    )
}
