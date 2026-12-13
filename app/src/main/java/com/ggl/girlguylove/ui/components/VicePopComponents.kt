package com.ggl.girlguylove.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ggl.girlguylove.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Proposal 3 ("Leonida Tropical Twilight") ambient backdrop:
 * vertical twilight dusk gradient, warm sunset glow, and dark translucent palm silhouettes
 * tucked cleanly into the upper corners so foreground UI stays crisp and legible.
 */
@Composable
fun TropicalTwilightBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGglPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.twilightBgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm twilight sunset bloom near top-right / center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.sunsetGlow.copy(alpha = 0.24f),
                        palette.primary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.52f, h * 0.12f),
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.52f, h * 0.12f)
            )

            // Secondary cool horizon shimmer near bottom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.15f, h * 0.85f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.15f, h * 0.85f)
            )

            // Subtle dark palm silhouettes on upper-left & upper-right corners
            val palmColor = palette.inkOutline.copy(alpha = 0.38f)
            drawPalmCluster(
                anchor = Offset(-w * 0.04f, h * 0.06f),
                scale = w * 0.28f,
                flipX = false,
                color = palmColor
            )
            drawPalmCluster(
                anchor = Offset(w * 1.04f, h * 0.10f),
                scale = w * 0.30f,
                flipX = true,
                color = palmColor
            )
        }
        content()
    }
}

private fun DrawScope.drawPalmCluster(
    anchor: Offset,
    scale: Float,
    flipX: Boolean,
    color: Color
) {
    val dir = if (flipX) -1f else 1f
    val anglesDeg = listOf(-42f, -18f, 6f, 30f, 54f)
    anglesDeg.forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        val endX = anchor.x + dir * (cos(rad).toFloat() * scale)
        val endY = anchor.y + (sin(rad).toFloat() * scale * 0.72f)
        val ctrlX = anchor.x + dir * (cos(rad).toFloat() * scale * 0.55f)
        val ctrlY = anchor.y + (sin(rad).toFloat() * scale * 0.22f) - scale * 0.12f

        val spine = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticTo(ctrlX, ctrlY, endX, endY)
        }
        drawPath(
            path = spine,
            color = color,
            style = Stroke(width = scale * 0.045f, cap = StrokeCap.Round)
        )

        // Small palm leaflets along each frond spine
        for (i in 1..4) {
            val t = i / 5f
            val lx = (1 - t) * (1 - t) * anchor.x + 2 * (1 - t) * t * ctrlX + t * t * endX
            val ly = (1 - t) * (1 - t) * anchor.y + 2 * (1 - t) * t * ctrlY + t * t * endY
            drawLine(
                color = color,
                start = Offset(lx, ly),
                end = Offset(lx + dir * scale * 0.09f, ly + scale * 0.14f),
                strokeWidth = scale * 0.022f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Combined Proposal 3 + Proposal 5 Card:
 * - Crisp offset dark drop shadow + 2dp dark ink outline + 1dp subtle neon rim
 * - Warm twilight card gradient interior (Proposal 3)
 * - Optional vivid gradient header strip (Proposal 5) with dark extra-bold header text & badge
 */
@Composable
fun VicePopCard(
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
    headerBadge: String? = null,
    headerBrush: Brush? = null,
    accentColor: Color? = null,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGglPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimColor = accentColor ?: palette.borderGlow

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val r = cornerRadius.toPx()
                // Hard Vice Street Pop offset drop shadow
                drawRoundRect(
                    color = palette.inkOutline.copy(alpha = 0.72f),
                    topLeft = Offset(0f, 3.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .background(palette.cardBrush)
            .border(1.dp, rimColor.copy(alpha = 0.45f), shape)
            .border(2.dp, palette.inkOutline, shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (headerTitle != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBrush ?: palette.bannerBrush)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headerTitle,
                        color = palette.inkOutline,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (headerBadge != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.inkOutline)
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = headerBadge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (headerTrailing != null) {
                        Spacer(Modifier.width(6.dp))
                        headerTrailing()
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(palette.inkOutline)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    }
}

/**
 * Combined Proposal 3 + Proposal 5 vivid top progress banner
 * (dark ink outline + vibrant multi-stop gradient card + chunky glowing progress track).
 */
@Composable
fun VicePopProgressBanner(
    text: String,
    progress: Float,
    gradientBrush: Brush,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalGglPalette.current
    val shape = RoundedCornerShape(16.dp)
    val clamped = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val r = 16.dp.toPx()
                drawRoundRect(
                    color = palette.inkOutline.copy(alpha = 0.72f),
                    topLeft = Offset(0f, 2.5.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .background(gradientBrush)
            .border(2.dp, palette.inkOutline, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text,
                    color = palette.inkOutline,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                if (trailingAction != null) {
                    Spacer(Modifier.width(6.dp))
                    trailingAction()
                }
            }

            // Dark-framed progress bar with glowing gradient fill and tip dot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.inkOutline.copy(alpha = 0.82f))
                    .border(1.dp, palette.inkOutline, RoundedCornerShape(6.dp))
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFD166), Color(0xFFFFFFFF))
                            )
                        )
                )
            }
        }
    }
}

/**
 * Proposal 5 + Proposal 3 primary CTA button with vivid gradient fill & bold dark outline.
 */
@Composable
fun VicePopButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush? = null,
    contentColor: Color = Color(0xFF090412),
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalGglPalette.current
    val shape = RoundedCornerShape(14.dp)
    val fillBrush = brush ?: palette.ctaBrush

    Box(
        modifier = modifier
            .height(54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .drawBehind {
                val r = 14.dp.toPx()
                drawRoundRect(
                    color = palette.inkOutline.copy(alpha = 0.78f),
                    topLeft = Offset(0f, 2.5.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .background(fillBrush)
            .border(2.dp, palette.inkOutline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
            } else if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Proposal 3+5 secondary twilight outlined button with crisp neon rim & dark shadow.
 */
@Composable
fun VicePopOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color? = null,
    textColor: Color? = null,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalGglPalette.current
    val shape = RoundedCornerShape(14.dp)
    val rim = borderColor ?: palette.secondary
    val fg = textColor ?: rim

    Box(
        modifier = modifier
            .height(54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(palette.surface.copy(alpha = 0.85f))
            .border(1.5.dp, rim.copy(alpha = 0.8f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
            } else if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = fg,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Proposal 5 sticker-like HUD pill (`❤️ 3`, `💰 0`, `0/3 tänään`).
 */
@Composable
fun ViceStickerPill(
    text: String,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGglPalette.current
    val shape = CircleShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.inkOutline.copy(alpha = 0.88f))
            .border(2.dp, borderColor, shape)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
fun ViceSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val palette = LocalGglPalette.current
    val barColor = accentColor ?: palette.primary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(barColor)
        )
        Text(
            text = text,
            color = barColor,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
fun RelationshipAvatar(
    avatarPath: String?,
    kind: RelationshipKind,
    size: Dp = 56.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalGglPalette.current
    val imageBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = avatarPath
    ) {
        value = if (avatarPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(avatarPath)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val fallbackEmoji = when (kind) {
        RelationshipKind.PARENT_CHILD -> "👨‍👧"
        RelationshipKind.STEPPARENT -> "🏡"
        RelationshipKind.BROMANCE -> "🍻"
        RelationshipKind.PARTNER -> "💑"
    }

    Box(
        modifier = Modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(palette.cardBrush)
                .border(2.dp, palette.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val decodedBitmap = imageBitmap
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = fallbackEmoji,
                    fontSize = (size.value * 0.44f).sp
                )
            }
        }
        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(palette.goldAccent)
                    .border(1.5.dp, palette.inkOutline, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "📷",
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun ViceInfoIconButton(
    title: String,
    message: String,
    onDarkHeader: Boolean = false
) {
    val palette = LocalGglPalette.current
    var showPopup by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(
                if (onDarkHeader) palette.inkOutline.copy(alpha = 0.85f)
                else palette.surfaceElevated.copy(alpha = 0.9f)
            )
            .border(
                width = 1.5.dp,
                color = if (onDarkHeader) palette.goldAccent else palette.secondary,
                shape = CircleShape
            )
            .clickable { showPopup = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = title,
            tint = if (onDarkHeader) palette.goldAccent else palette.secondary,
            modifier = Modifier.size(16.dp)
        )
    }

    if (showPopup) {
        Dialog(onDismissRequest = { showPopup = false }) {
            VicePopCard(
                headerTitle = title,
                headerBrush = palette.progressBannerBrush,
                accentColor = palette.secondary,
                cornerRadius = 20.dp
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                VicePopButton(
                    text = stringResource(R.string.btn_ok),
                    onClick = { showPopup = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ViceShareIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGglPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(palette.bannerBrush)
            .border(2.dp, palette.inkOutline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Share,
            contentDescription = contentDescription,
            tint = palette.inkOutline,
            modifier = Modifier.size(22.dp)
        )
    }
}
