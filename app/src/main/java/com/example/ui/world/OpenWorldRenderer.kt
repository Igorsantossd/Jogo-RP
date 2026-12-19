package com.example.ui.world

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.House
import com.example.data.HouseTier
import com.example.data.formatMoney
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import kotlin.math.sin

private val landmarkLabelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textSize = 30f
    textAlign = android.graphics.Paint.Align.CENTER
    typeface = android.graphics.Typeface.DEFAULT_BOLD
    setShadowLayer(8f, 0f, 2f, android.graphics.Color.BLACK)
}

private val houseLabelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(220, 248, 255)
    textSize = 24f
    textAlign = android.graphics.Paint.Align.CENTER
    typeface = android.graphics.Typeface.DEFAULT_BOLD
    setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
}

fun DrawScope.drawOpenWorld(
    camX: Float,
    camY: Float,
    playerX: Float,
    playerY: Float,
    playerHeadingDeg: Float,
    walkCycle: Float,
    isMoving: Boolean,
    isDriving: Boolean,
    vehicleColor: Color,
    factionColor: Color,
    playerUid: String?,
    houses: List<House>,
    traffic: List<NpcCar>,
    timeSeconds: Float,
    nearbyTarget: NearbyTarget?
) {
    // Ocean backdrop outside city edge
    drawRect(color = Color(0xFF061626))

    withTransform({
        translate(left = size.width / 2f - camX, top = size.height / 2f - camY)
    }) {
        val ws = WorldConfig.WORLD_SIZE

        // 1. City Ground Terrain
        drawRect(
            color = Color(0xFF131C2B),
            topLeft = Offset(0f, 0f),
            size = Size(ws, ws)
        )

        // 2. Ocean bay + sandy beach on West/South-West coast
        val waveShift = sin(timeSeconds * 1.8f) * 14f
        drawRoundRect(
            color = Color(0xFF09253C),
            topLeft = Offset(-220f, 1380f),
            size = Size(610f + waveShift, 1620f),
            cornerRadius = CornerRadius(140f, 140f)
        )
        drawRoundRect(
            color = Color(0xFF0D3A59),
            topLeft = Offset(-220f, 1430f),
            size = Size(555f + waveShift * 0.8f, 1570f),
            cornerRadius = CornerRadius(120f, 120f)
        )
        // Sandy shoreline strip
        drawRect(
            color = Color(0xFF2B2823),
            topLeft = Offset(375f, 1420f),
            size = Size(92f, 1380f)
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.25f),
            start = Offset(378f + waveShift * 0.5f, 1420f),
            end = Offset(378f + waveShift * 0.5f, 2800f),
            strokeWidth = 6f
        )

        // 3. Parks (Vinewood Hills & West Park)
        drawRoundRect(
            color = Color(0xFF102A22),
            topLeft = Offset(1720f, 140f),
            size = Size(920f, 380f),
            cornerRadius = CornerRadius(64f, 64f)
        )
        drawRoundRect(
            color = Color(0xFF102A22),
            topLeft = Offset(180f, 180f),
            size = Size(320f, 310f),
            cornerRadius = CornerRadius(52f, 52f)
        )

        // 4. Asphalt Roads & Sidewalks
        val sidewalkColor = Color(0xFF29354B)
        val asphaltColor = Color(0xFF161D29)
        val rw = WorldConfig.ROAD_WIDTH
        val dash = PathEffect.dashPathEffect(floatArrayOf(34f, 28f), 0f)

        WorldConfig.ROAD_POSITIONS.forEach { pos ->
            // Horizontal sidewalk + road
            drawRect(sidewalkColor, Offset(0f, pos - rw / 2f - 18f), Size(ws, rw + 36f))
            drawRect(asphaltColor, Offset(0f, pos - rw / 2f), Size(ws, rw))
            drawLine(
                color = AdminGold.copy(alpha = 0.45f),
                start = Offset(0f, pos),
                end = Offset(ws, pos),
                strokeWidth = 4f,
                pathEffect = dash
            )
            // Vertical sidewalk + road
            drawRect(sidewalkColor, Offset(pos - rw / 2f - 18f, 0f), Size(rw + 36f, ws))
            drawRect(asphaltColor, Offset(pos - rw / 2f, 0f), Size(rw, ws))
            drawLine(
                color = AdminGold.copy(alpha = 0.45f),
                start = Offset(pos, 0f),
                end = Offset(pos, ws),
                strokeWidth = 4f,
                pathEffect = dash
            )
        }

        // Crosswalks & warm streetlights at intersections
        WorldConfig.ROAD_POSITIONS.forEach { rx ->
            WorldConfig.ROAD_POSITIONS.forEach { ry ->
                drawRect(asphaltColor, Offset(rx - rw / 2f, ry - rw / 2f), Size(rw, rw))
                for (i in -2..2) {
                    val offset = i * 24f
                    drawRect(Color.White.copy(alpha = 0.25f), Offset(rx + offset - 6f, ry - rw / 2f - 14f), Size(12f, 18f))
                    drawRect(Color.White.copy(alpha = 0.25f), Offset(rx + offset - 6f, ry + rw / 2f - 4f), Size(12f, 18f))
                }
                // Corner lamp glow
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AdminGold.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(rx + rw / 2f + 16f, ry + rw / 2f + 16f),
                        radius = 85f
                    ),
                    radius = 85f,
                    center = Offset(rx + rw / 2f + 16f, ry + rw / 2f + 16f)
                )
            }
        }

        // 5. Stylized Top-Down Buildings (3D shadow + roof)
        OpenWorldData.buildings.forEach { b ->
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.40f),
                topLeft = Offset(b.x + 16f, b.y + 18f),
                size = Size(b.w, b.h),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = b.color,
                topLeft = Offset(b.x, b.y),
                size = Size(b.w, b.h),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = b.roofColor,
                topLeft = Offset(b.x + 12f, b.y + 12f),
                size = Size(b.w - 24f, b.h - 24f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            if (b.hasHelipad) {
                val cx = b.x + b.w / 2f
                val cy = b.y + b.h / 2f
                drawCircle(AdminGold.copy(alpha = 0.55f), 26f, Offset(cx, cy), style = Stroke(4f))
            }
        }

        // 6. Trees & Palms
        OpenWorldData.trees.forEach { (tx, ty) ->
            drawCircle(Color.Black.copy(alpha = 0.30f), 28f, Offset(tx + 8f, ty + 8f))
            drawCircle(Color(0xFF154E3A), 28f, Offset(tx, ty))
            drawCircle(Color(0xFF1F7054), 19f, Offset(tx - 4f, ty - 4f))
        }

        // 7. Interactive Landmarks (DP, Banco, Loja, ADM, Praia)
        val pulse = (sin(timeSeconds * 4f) + 1f) * 0.5f
        OpenWorldData.landmarks.forEach { lm ->
            val isNear = (nearbyTarget as? NearbyTarget.LandmarkTarget)?.landmark?.id == lm.id
            // Proximity ground zone
            drawCircle(
                color = lm.color.copy(alpha = if (isNear) 0.28f else 0.12f + pulse * 0.05f),
                radius = if (isNear) 128f else 108f,
                center = Offset(lm.x, lm.y)
            )
            drawCircle(
                color = lm.color.copy(alpha = if (isNear) 0.9f else 0.45f),
                radius = if (isNear) 128f else 108f,
                center = Offset(lm.x, lm.y),
                style = Stroke(width = if (isNear) 5f else 3f)
            )
            // Building footprint
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(lm.x - lm.width / 2f + 12f, lm.y - lm.height / 2f + 14f),
                size = Size(lm.width, lm.height),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = Color(0xFF182235),
                topLeft = Offset(lm.x - lm.width / 2f, lm.y - lm.height / 2f),
                size = Size(lm.width, lm.height),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = lm.color,
                topLeft = Offset(lm.x - lm.width / 2f, lm.y - lm.height / 2f),
                size = Size(lm.width, lm.height),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 5f)
            )
            drawCircle(lm.color.copy(alpha = 0.25f), 26f, Offset(lm.x, lm.y))
            drawCircle(lm.color, 12f, Offset(lm.x, lm.y))
            drawContext.canvas.nativeCanvas.drawText(
                lm.shortCode,
                lm.x,
                lm.y - lm.height / 2f - 16f,
                landmarkLabelPaint
            )
        }

        // 8. Real Firestore Houses with yards, driveways & pools
        houses.forEach { house ->
            val hx = house.mapX.toFloat() * ws
            val hy = house.mapY.toFloat() * ws
            val isOwner = playerUid != null && house.ownerId == playerUid
            val accent = when {
                isOwner -> AdminGold
                house.forSale -> EmeraldCash
                else -> Color(0xFF64748B)
            }
            val isNear = (nearbyTarget as? NearbyTarget.HouseTarget)?.house?.id == house.id
            val tier = HouseTier.fromRaw(house.tier)
            val lotW = if (tier == HouseTier.MANSAO) 170f else 128f
            val lotH = if (tier == HouseTier.MANSAO) 140f else 104f

            // Interaction ground glow
            drawCircle(
                color = accent.copy(alpha = if (isNear) 0.26f else 0.11f),
                radius = if (isNear) 128f else 98f,
                center = Offset(hx, hy)
            )
            drawCircle(
                color = accent.copy(alpha = if (isNear) 0.95f else 0.50f),
                radius = if (isNear) 128f else 98f,
                center = Offset(hx, hy),
                style = Stroke(width = if (isNear) 5f else 3f)
            )
            // Yard pad
            drawRoundRect(
                color = Color(0xFF172C26),
                topLeft = Offset(hx - lotW / 2f, hy - lotH / 2f),
                size = Size(lotW, lotH),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Swimming pool for Luxo/Mansão
            if (tier == HouseTier.LUXO || tier == HouseTier.MANSAO) {
                drawRoundRect(
                    color = NeonCyan.copy(alpha = 0.65f),
                    topLeft = Offset(hx + lotW / 2f - 48f, hy - lotH / 2f + 12f),
                    size = Size(36f, 52f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            // House roof
            val roofW = lotW * 0.58f
            val roofH = lotH * 0.62f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(hx - roofW / 2f - 6f, hy - roofH / 2f + 8f),
                size = Size(roofW, roofH),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color(0xFF28344B),
                topLeft = Offset(hx - roofW / 2f - 10f, hy - roofH / 2f),
                size = Size(roofW, roofH),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(hx - roofW / 2f - 10f, hy - roofH / 2f),
                size = Size(roofW, roofH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 4f)
            )
            drawContext.canvas.nativeCanvas.drawText(
                if (isOwner) "SUA • ${house.name.take(16)}" else "${house.name.take(14)} ${formatMoney(house.price)}",
                hx,
                hy - lotH / 2f - 16f,
                houseLabelPaint
            )
        }

        // 9. Moving NPC Traffic Cars
        traffic.forEach { car ->
            val deg = when {
                car.horizontal && car.direction > 0 -> 0f
                car.horizontal && car.direction < 0 -> 180f
                car.direction > 0 -> 90f
                else -> -90f
            }
            drawTopDownCar(
                x = car.x,
                y = car.y,
                headingDeg = deg,
                bodyColor = car.color,
                withHeadlights = true,
                length = 64f,
                width = 34f
            )
        }

        // 10. Player Avatar (Driving Car OR Walking Character)
        if (isDriving) {
            drawTopDownCar(
                x = playerX,
                y = playerY,
                headingDeg = playerHeadingDeg,
                bodyColor = vehicleColor,
                withHeadlights = true,
                length = 78f,
                width = 40f,
                highlightRing = true
            )
        } else {
            drawWalkingCharacter(
                x = playerX,
                y = playerY,
                headingDeg = playerHeadingDeg,
                walkCycle = if (isMoving) walkCycle else 0f,
                jacketColor = factionColor
            )
        }
    }
}

private fun DrawScope.drawTopDownCar(
    x: Float,
    y: Float,
    headingDeg: Float,
    bodyColor: Color,
    withHeadlights: Boolean,
    length: Float,
    width: Float,
    highlightRing: Boolean = false
) {
    rotate(degrees = headingDeg, pivot = Offset(x, y)) {
        if (highlightRing) {
            drawCircle(
                color = bodyColor.copy(alpha = 0.25f),
                radius = length * 0.85f,
                center = Offset(x, y)
            )
        }
        if (withHeadlights) {
            val leftBeam = Path().apply {
                moveTo(x + length / 2f, y - width * 0.30f)
                lineTo(x + length / 2f + 130f, y - width * 1.15f)
                lineTo(x + length / 2f + 130f, y + width * 0.1f)
                close()
            }
            val rightBeam = Path().apply {
                moveTo(x + length / 2f, y + width * 0.30f)
                lineTo(x + length / 2f + 130f, y - width * 0.1f)
                lineTo(x + length / 2f + 130f, y + width * 1.15f)
                close()
            }
            val beamBrush = Brush.horizontalGradient(
                listOf(Color(0xFFFFF8D6).copy(alpha = 0.26f), Color.Transparent),
                startX = x + length / 2f,
                endX = x + length / 2f + 130f
            )
            drawPath(leftBeam, brush = beamBrush)
            drawPath(rightBeam, brush = beamBrush)
        }
        // Shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(x - length / 2f + 4f, y - width / 2f + 6f),
            size = Size(length, width),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Body
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(x - length / 2f, y - width / 2f),
            size = Size(length, width),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Windshield + Roof cabin
        drawRoundRect(
            color = Color(0xFF0E1726),
            topLeft = Offset(x - length * 0.20f, y - width * 0.36f),
            size = Size(length * 0.46f, width * 0.72f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = bodyColor.copy(alpha = 0.85f),
            topLeft = Offset(x - length * 0.14f, y - width * 0.29f),
            size = Size(length * 0.26f, width * 0.58f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Brake lights
        drawRect(Color(0xFFFF3B5C), Offset(x - length / 2f, y - width * 0.36f), Size(4f, 8f))
        drawRect(Color(0xFFFF3B5C), Offset(x - length / 2f, y + width * 0.36f - 8f), Size(4f, 8f))
        // Headlight bulbs
        drawRect(Color(0xFFFFF8D6), Offset(x + length / 2f - 4f, y - width * 0.36f), Size(4f, 8f))
        drawRect(Color(0xFFFFF8D6), Offset(x + length / 2f - 4f, y + width * 0.36f - 8f), Size(4f, 8f))
    }
}

private fun DrawScope.drawWalkingCharacter(
    x: Float,
    y: Float,
    headingDeg: Float,
    walkCycle: Float,
    jacketColor: Color
) {
    val stride = sin(walkCycle) * 10f
    rotate(degrees = headingDeg, pivot = Offset(x, y)) {
        // Soft aura & shadow
        drawCircle(jacketColor.copy(alpha = 0.22f), 32f, Offset(x, y))
        drawCircle(Color.Black.copy(alpha = 0.38f), 19f, Offset(x + 3f, y + 4f))
        // Swinging feet
        drawCircle(Color(0xFF0F172A), 7f, Offset(x + stride, y - 9f))
        drawCircle(Color(0xFF0F172A), 7f, Offset(x - stride, y + 9f))
        // Shoulders / jacket
        drawRoundRect(
            color = jacketColor,
            topLeft = Offset(x - 10f, y - 16f),
            size = Size(20f, 32f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Head
        drawCircle(Color(0xFFF3D5B5), 9.5f, Offset(x + 2f, y))
        // Hair/cap
        drawCircle(AsphaltObsidian, 7.5f, Offset(x - 1f, y))
    }
}

fun DrawScope.drawMiniMap(
    playerX: Float,
    playerY: Float,
    playerUid: String?,
    houses: List<House>,
    playerColor: Color
) {
    val w = size.width
    val h = size.height
    val ws = WorldConfig.WORLD_SIZE

    drawRect(Color(0xFF0B111E))
    // Roads
    WorldConfig.ROAD_POSITIONS.forEach { pos ->
        val mx = (pos / ws) * w
        val my = (pos / ws) * h
        drawLine(Color(0xFF28344B), Offset(0f, my), Offset(w, my), strokeWidth = 4f)
        drawLine(Color(0xFF28344B), Offset(mx, 0f), Offset(mx, h), strokeWidth = 4f)
    }
    // Landmarks
    OpenWorldData.landmarks.forEach { lm ->
        drawCircle(lm.color, 4f, Offset((lm.x / ws) * w, (lm.y / ws) * h))
    }
    // Houses
    houses.forEach { house ->
        val c = when {
            playerUid != null && house.ownerId == playerUid -> AdminGold
            house.forSale -> EmeraldCash
            else -> Color(0xFF64748B)
        }
        drawCircle(c, 3.5f, Offset(house.mapX.toFloat() * w, house.mapY.toFloat() * h))
    }
    // Player dot
    drawCircle(Color.White, 6f, Offset((playerX / ws) * w, (playerY / ws) * h))
    drawCircle(playerColor, 4f, Offset((playerX / ws) * w, (playerY / ws) * h))
}
