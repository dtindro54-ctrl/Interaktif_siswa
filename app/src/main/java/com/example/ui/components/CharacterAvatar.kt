package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CharacterAvatar(
    speciesRaw: String,
    colorRaw: String,
    accessoryRaw: String = AvatarAccessory.NONE.name,
    frameRaw: String = AvatarFrame.SKY.name,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val species = AvatarSpecies.fromRaw(speciesRaw)
    val bodyColor = Color(AvatarColorOption.fromRaw(colorRaw).hex)
    val accessory = AvatarAccessory.fromRaw(accessoryRaw)
    val frame = AvatarFrame.fromRaw(frameRaw)

    val frameGradient = when (frame) {
        AvatarFrame.SKY -> listOf(Color(0xFF7AD7F0), Color(0xFFD6F5FF))
        AvatarFrame.GARDEN -> listOf(Color(0xFF8BE28B), Color(0xFFFFF4B8))
        AvatarFrame.GALAXY -> listOf(Color(0xFF3A2D7C), Color(0xFF7B61FF))
        AvatarFrame.DIAMOND -> listOf(Color(0xFF00D2FF), Color(0xFFFFD166))
    }

    val borderBrush = when (frame) {
        AvatarFrame.DIAMOND -> Brush.sweepGradient(listOf(Color(0xFF00D2FF), Color(0xFFFFB703), Color(0xFFEF476F), Color(0xFF00D2FF)))
        AvatarFrame.GALAXY -> Brush.linearGradient(listOf(Color(0xFF9B5DE5), Color(0xFF00BBF9)))
        AvatarFrame.GARDEN -> Brush.linearGradient(listOf(Color(0xFF1EB980), Color(0xFFFFB703)))
        AvatarFrame.SKY -> Brush.linearGradient(listOf(Color(0xFF2196F3), Color(0xFF00B4D8)))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(width = (size * 0.06f).coerceAtLeast(2.dp), brush = borderBrush, shape = CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Backdrop
            drawRect(brush = Brush.verticalGradient(frameGradient))

            val cx = this.size.width / 2f
            val cy = this.size.height * 0.56f
            val r = this.size.minDimension * 0.34f

            // Species body silhouette
            when (species) {
                AvatarSpecies.STAR -> drawStarCharacter(cx, cy, r, bodyColor)
                AvatarSpecies.CAT -> drawCatCharacter(cx, cy, r, bodyColor)
                AvatarSpecies.DINO -> drawDinoCharacter(cx, cy, r, bodyColor)
                AvatarSpecies.ROBOT -> drawRobotCharacter(cx, cy, r, bodyColor)
                AvatarSpecies.OWL -> drawOwlCharacter(cx, cy, r, bodyColor)
            }

            // Cute expressive face
            drawHappyFace(cx, cy, r, isOwl = species == AvatarSpecies.OWL)

            // Head Accessory
            drawAccessory(cx, cy, r, accessory)
        }
    }
}

private fun DrawScope.drawStarCharacter(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    val outer = r * 1.18f
    val inner = r * 0.68f
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val rad = if (i % 2 == 0) outer else inner
        val px = cx + (cos(angle) * rad).toFloat()
        val py = cy + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color)
    drawCircle(color = color, radius = r * 0.72f, center = Offset(cx, cy))
}

private fun DrawScope.drawCatCharacter(cx: Float, cy: Float, r: Float, color: Color) {
    val leftEar = Path().apply {
        moveTo(cx - r * 0.85f, cy - r * 0.25f)
        lineTo(cx - r * 0.7f, cy - r * 1.15f)
        lineTo(cx - r * 0.1f, cy - r * 0.75f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + r * 0.85f, cy - r * 0.25f)
        lineTo(cx + r * 0.7f, cy - r * 1.15f)
        lineTo(cx + r * 0.1f, cy - r * 0.75f)
        close()
    }
    drawPath(leftEar, color = color)
    drawPath(rightEar, color = color)
    drawCircle(color = color, radius = r, center = Offset(cx, cy))
}

private fun DrawScope.drawDinoCharacter(cx: Float, cy: Float, r: Float, color: Color) {
    // Dino crest spikes
    for (i in -1..1) {
        drawCircle(
            color = Color(0xFFFFB703),
            radius = r * 0.24f,
            center = Offset(cx + i * r * 0.42f, cy - r * 0.92f)
        )
    }
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r * 0.96f, cy - r * 0.88f),
        size = Size(r * 1.92f, r * 1.82f),
        cornerRadius = CornerRadius(r * 0.72f, r * 0.72f)
    )
}

private fun DrawScope.drawRobotCharacter(cx: Float, cy: Float, r: Float, color: Color) {
    // Side ear bolts
    drawCircle(color = Color(0xFF475569), radius = r * 0.24f, center = Offset(cx - r * 1.02f, cy))
    drawCircle(color = Color(0xFF475569), radius = r * 0.24f, center = Offset(cx + r * 1.02f, cy))
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r, cy - r * 0.92f),
        size = Size(r * 2f, r * 1.84f),
        cornerRadius = CornerRadius(r * 0.42f, r * 0.42f)
    )
    // Visor panel
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(cx - r * 0.76f, cy - r * 0.44f),
        size = Size(r * 1.52f, r * 0.65f),
        cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
    )
}

private fun DrawScope.drawOwlCharacter(cx: Float, cy: Float, r: Float, color: Color) {
    // Ear tufts
    drawCircle(color = color, radius = r * 0.34f, center = Offset(cx - r * 0.68f, cy - r * 0.72f))
    drawCircle(color = color, radius = r * 0.34f, center = Offset(cx + r * 0.68f, cy - r * 0.72f))
    drawCircle(color = color, radius = r, center = Offset(cx, cy))
    // White eye circles
    drawCircle(color = Color.White, radius = r * 0.34f, center = Offset(cx - r * 0.34f, cy - r * 0.1f))
    drawCircle(color = Color.White, radius = r * 0.34f, center = Offset(cx + r * 0.34f, cy - r * 0.1f))
}

private fun DrawScope.drawHappyFace(cx: Float, cy: Float, r: Float, isOwl: Boolean) {
    val eyeOffsetX = r * 0.34f
    val eyeY = cy - r * 0.12f
    val eyeRadius = r * 0.14f

    // Eyes + catchlight sparkles
    drawCircle(color = Color(0xFF1E293B), radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
    drawCircle(color = Color(0xFF1E293B), radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
    drawCircle(color = Color.White, radius = eyeRadius * 0.38f, center = Offset(cx - eyeOffsetX + eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f))
    drawCircle(color = Color.White, radius = eyeRadius * 0.38f, center = Offset(cx + eyeOffsetX + eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f))

    // Rosy cheeks
    drawCircle(color = Color(0xFFFF7597).copy(alpha = 0.55f), radius = r * 0.16f, center = Offset(cx - r * 0.54f, cy + r * 0.16f))
    drawCircle(color = Color(0xFFFF7597).copy(alpha = 0.55f), radius = r * 0.16f, center = Offset(cx + r * 0.54f, cy + r * 0.16f))

    if (isOwl) {
        val beak = Path().apply {
            moveTo(cx - r * 0.15f, cy + r * 0.08f)
            lineTo(cx + r * 0.15f, cy + r * 0.08f)
            lineTo(cx, cy + r * 0.34f)
            close()
        }
        drawPath(beak, color = Color(0xFFFFB703))
    } else {
        // Cheerful smile arc
        drawArc(
            color = Color(0xFF1E293B),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.28f, cy + r * 0.02f),
            size = Size(r * 0.56f, r * 0.42f),
            style = Stroke(width = (r * 0.11f).coerceAtLeast(2f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAccessory(cx: Float, cy: Float, r: Float, accessory: AvatarAccessory) {
    when (accessory) {
        AvatarAccessory.NONE -> Unit
        AvatarAccessory.GOGGLES -> {
            val gY = cy - r * 0.62f
            drawLine(
                color = Color(0xFF6B4226),
                start = Offset(cx - r * 0.8f, gY),
                end = Offset(cx + r * 0.8f, gY),
                strokeWidth = r * 0.18f
            )
            drawCircle(color = Color(0xFF00B4D8), radius = r * 0.26f, center = Offset(cx - r * 0.32f, gY))
            drawCircle(color = Color(0xFF00B4D8), radius = r * 0.26f, center = Offset(cx + r * 0.32f, gY))
            drawCircle(color = Color(0xFFE0FBFC), radius = r * 0.15f, center = Offset(cx - r * 0.32f, gY))
            drawCircle(color = Color(0xFFE0FBFC), radius = r * 0.15f, center = Offset(cx + r * 0.32f, gY))
        }
        AvatarAccessory.BOW -> {
            val bY = cy - r * 0.88f
            drawCircle(color = Color(0xFFEF476F), radius = r * 0.22f, center = Offset(cx - r * 0.22f, bY))
            drawCircle(color = Color(0xFFEF476F), radius = r * 0.22f, center = Offset(cx + r * 0.22f, bY))
            drawCircle(color = Color(0xFFFFD166), radius = r * 0.14f, center = Offset(cx, bY))
        }
        AvatarAccessory.GRAD_CAP -> {
            val capY = cy - r * 0.92f
            val diamond = Path().apply {
                moveTo(cx, capY - r * 0.32f)
                lineTo(cx + r * 0.78f, capY)
                lineTo(cx, capY + r * 0.24f)
                lineTo(cx - r * 0.78f, capY)
                close()
            }
            drawPath(diamond, color = Color(0xFF1D273B))
            drawLine(
                color = Color(0xFFFFB703),
                start = Offset(cx + r * 0.6f, capY),
                end = Offset(cx + r * 0.68f, capY + r * 0.42f),
                strokeWidth = r * 0.08f
            )
        }
        AvatarAccessory.ANTENNA -> {
            drawLine(
                color = Color(0xFF334155),
                start = Offset(cx, cy - r * 0.85f),
                end = Offset(cx, cy - r * 1.28f),
                strokeWidth = r * 0.1f
            )
            drawCircle(color = Color(0xFF00F5D4), radius = r * 0.18f, center = Offset(cx, cy - r * 1.32f))
        }
        AvatarAccessory.CROWN -> {
            val base = cy - r * 0.78f
            val crown = Path().apply {
                moveTo(cx - r * 0.56f, base)
                lineTo(cx - r * 0.62f, base - r * 0.48f)
                lineTo(cx - r * 0.22f, base - r * 0.22f)
                lineTo(cx, base - r * 0.62f)
                lineTo(cx + r * 0.22f, base - r * 0.22f)
                lineTo(cx + r * 0.62f, base - r * 0.48f)
                lineTo(cx + r * 0.56f, base)
                close()
            }
            drawPath(crown, color = Color(0xFFFFB703))
            drawCircle(color = Color(0xFFEF476F), radius = r * 0.09f, center = Offset(cx, base - r * 0.14f))
        }
    }
}
