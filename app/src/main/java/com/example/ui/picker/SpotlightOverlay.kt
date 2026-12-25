package com.example.ui.picker

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DetectedPerson
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberSpotlight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.TealFocus
import kotlin.math.min

@Composable
fun FrozenSpotlightCanvas(
    bitmap: Bitmap,
    phase: PickerPhase,
    people: List<DetectedPerson>,
    highlightedIds: Set<Int>,
    pickedIdsInRound: Set<Int>,
    onPersonTapped: (DetectedPerson) -> Unit,
    modifier: Modifier = Modifier,
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "spotlight_anim")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "winner_pulse"
    )

    val imageRect = remember(containerSize, bitmap.width, bitmap.height) {
        computeFitRect(
            containerWidth = containerSize.width.toFloat(),
            containerHeight = containerSize.height.toFloat(),
            bitmapWidth = bitmap.width.toFloat(),
            bitmapHeight = bitmap.height.toFloat()
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .onSizeChanged { containerSize = it }
            .pointerInput(phase, people, imageRect) {
                if (phase == PickerPhase.RESULT && people.isNotEmpty() && imageRect.width > 0f && imageRect.height > 0f) {
                    detectTapGestures { tapOffset ->
                        val normX = (tapOffset.x - imageRect.left) / imageRect.width
                        val normY = (tapOffset.y - imageRect.top) / imageRect.height
                        if (normX in 0f..1f && normY in 0f..1f) {
                            val hit = people
                                .filter { it.box.containsNormalized(normX, normY) }
                                .minByOrNull {
                                    (it.box.xMax - it.box.xMin).toLong() * (it.box.yMax - it.box.yMin).toLong()
                                }
                            if (hit != null) {
                                onPersonTapped(hit)
                            }
                        }
                    }
                }
            }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Ảnh lớp học đang phân tích",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (imageRect.width <= 0f || imageRect.height <= 0f) return@Canvas

            when (phase) {
                PickerPhase.ANALYZING -> {
                    drawRect(
                        color = ObsidianNight.copy(alpha = 0.25f),
                        topLeft = imageRect.topLeft,
                        size = imageRect.size
                    )
                    // Sweeping horizontal laser beam
                    val lineY = imageRect.top + imageRect.height * scanProgress
                    val beamHeight = 72.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                AmberSpotlight.copy(alpha = 0.36f),
                                AmberBright.copy(alpha = 0.85f),
                                Color.Transparent,
                            ),
                            startY = lineY - beamHeight / 2f,
                            endY = lineY + beamHeight / 2f
                        ),
                        topLeft = Offset(imageRect.left, lineY - beamHeight / 2f),
                        size = Size(imageRect.width, beamHeight)
                    )
                    drawLine(
                        color = AmberBright,
                        start = Offset(imageRect.left + 8.dp.toPx(), lineY),
                        end = Offset(imageRect.right - 8.dp.toPx(), lineY),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCornerBrackets(
                        rect = imageRect.deflate(14.dp.toPx()),
                        color = AmberSpotlight.copy(alpha = 0.9f),
                        strokeWidth = 3.dp.toPx(),
                        cornerLength = 30.dp.toPx()
                    )
                }

                PickerPhase.ROULETTE, PickerPhase.RESULT -> {
                    val isFinal = phase == PickerPhase.RESULT

                    // Even-odd spotlight cutout scrim around highlighted people
                    val cutoutPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(imageRect)
                        people.filter { it.id in highlightedIds }.forEach { person ->
                            val r = person.box.toScreenRect(imageRect)
                            addRoundRect(
                                RoundRect(
                                    rect = r.inflate(6.dp.toPx()),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                            )
                        }
                    }
                    drawPath(
                        path = cutoutPath,
                        color = ObsidianNight.copy(alpha = if (isFinal) 0.62f else 0.45f)
                    )

                    // Draw non-highlighted boxes first (so highlighted ones sit crisply on top)
                    people.filterNot { it.id in highlightedIds }.forEach { person ->
                        val r = person.box.toScreenRect(imageRect)
                        val alreadyCalled = person.id in pickedIdsInRound
                        val boxColor = if (alreadyCalled) Color(0xFF94A3B8).copy(alpha = 0.5f) else TealFocus.copy(alpha = 0.72f)
                        drawRoundRect(
                            color = boxColor,
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawBadgeChip(
                            label = if (alreadyCalled) "${person.id}✓" else "${person.id}",
                            topLeft = Offset(r.left + 4.dp.toPx(), r.top + 4.dp.toPx()),
                            background = if (alreadyCalled) ObsidianNight.copy(alpha = 0.78f) else ObsidianNight.copy(alpha = 0.85f),
                            textColor = boxColor,
                            textMeasurer = textMeasurer
                        )
                    }

                    // Draw highlighted winner spotlight box(es)
                    people.filter { it.id in highlightedIds }.forEach { person ->
                        val r = person.box.toScreenRect(imageRect)
                        val expand = if (isFinal) 6.dp.toPx() + pulse * 5.dp.toPx() else 4.dp.toPx()
                        val glowRect = r.inflate(expand)

                        // Soft outer golden glow
                        drawRoundRect(
                            color = AmberSpotlight.copy(alpha = if (isFinal) 0.25f + pulse * 0.2f else 0.35f),
                            topLeft = glowRect.topLeft,
                            size = glowRect.size,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = Stroke(width = (if (isFinal) 10.dp else 6.dp).toPx())
                        )

                        // Crisp inner border
                        drawRoundRect(
                            color = AmberBright,
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        drawCornerBrackets(
                            rect = r.inflate(3.dp.toPx()),
                            color = Color.White,
                            strokeWidth = 3.5.dp.toPx(),
                            cornerLength = min(r.width, r.height) * 0.26f
                        )

                        drawBadgeChip(
                            label = if (isFinal) "★ #${person.id}" else "#${person.id}",
                            topLeft = Offset(r.left + 4.dp.toPx(), (r.top - 26.dp.toPx()).coerceAtLeast(imageRect.top + 4.dp.toPx())),
                            background = AmberSpotlight,
                            textColor = ObsidianNight,
                            textMeasurer = textMeasurer
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

private fun com.example.data.NormalizedBox.toScreenRect(imageRect: Rect): Rect {
    return Rect(
        left = imageRect.left + (xMin / 1000f) * imageRect.width,
        top = imageRect.top + (yMin / 1000f) * imageRect.height,
        right = imageRect.left + (xMax / 1000f) * imageRect.width,
        bottom = imageRect.top + (yMax / 1000f) * imageRect.height,
    )
}

private fun computeFitRect(
    containerWidth: Float,
    containerHeight: Float,
    bitmapWidth: Float,
    bitmapHeight: Float,
): Rect {
    if (containerWidth <= 0f || containerHeight <= 0f || bitmapWidth <= 0f || bitmapHeight <= 0f) {
        return Rect.Zero
    }
    val scale = min(containerWidth / bitmapWidth, containerHeight / bitmapHeight)
    val fittedW = bitmapWidth * scale
    val fittedH = bitmapHeight * scale
    val left = (containerWidth - fittedW) / 2f
    val top = (containerHeight - fittedH) / 2f
    return Rect(left, top, left + fittedW, top + fittedH)
}

private fun DrawScope.drawCornerBrackets(
    rect: Rect,
    color: Color,
    strokeWidth: Float,
    cornerLength: Float,
) {
    val l = cornerLength.coerceAtLeast(10f)
    // Top-left
    drawLine(color, rect.topLeft, Offset(rect.left + l, rect.top), strokeWidth, StrokeCap.Round)
    drawLine(color, rect.topLeft, Offset(rect.left, rect.top + l), strokeWidth, StrokeCap.Round)
    // Top-right
    drawLine(color, Offset(rect.right, rect.top), Offset(rect.right - l, rect.top), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(rect.right, rect.top), Offset(rect.right, rect.top + l), strokeWidth, StrokeCap.Round)
    // Bottom-left
    drawLine(color, Offset(rect.left, rect.bottom), Offset(rect.left + l, rect.bottom), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(rect.left, rect.bottom), Offset(rect.left, rect.bottom - l), strokeWidth, StrokeCap.Round)
    // Bottom-right
    drawLine(color, rect.bottomRight, Offset(rect.right - l, rect.bottom), strokeWidth, StrokeCap.Round)
    drawLine(color, rect.bottomRight, Offset(rect.right, rect.bottom - l), strokeWidth, StrokeCap.Round)
}

private fun DrawScope.drawBadgeChip(
    label: String,
    topLeft: Offset,
    background: Color,
    textColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
) {
    val measured = textMeasurer.measure(
        text = label,
        style = TextStyle(
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMono,
        )
    )
    val padH = 6.dp.toPx()
    val padV = 3.dp.toPx()
    val chipSize = Size(measured.size.width + padH * 2f, measured.size.height + padV * 2f)
    drawRoundRect(
        color = background,
        topLeft = topLeft,
        size = chipSize,
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(topLeft.x + padH, topLeft.y + padV)
    )
}
