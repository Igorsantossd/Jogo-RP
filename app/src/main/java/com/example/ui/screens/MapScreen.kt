package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.Citizen
import com.example.data.House
import com.example.data.HouseTier
import com.example.data.OwnedVehicle
import com.example.data.formatMoney
import com.example.ui.components.factionColor
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceStroke
import com.example.ui.world.LandmarkAction
import com.example.ui.world.NearbyTarget
import com.example.ui.world.OpenWorldData
import com.example.ui.world.WorldConfig
import com.example.ui.world.drawMiniMap
import com.example.ui.world.drawOpenWorld
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    citizen: Citizen?,
    houses: List<House>,
    activeVehicle: OwnedVehicle?,
    posX: Double,
    posY: Double,
    speedKmh: Int,
    isAdmin: Boolean,
    onMoveTo: (Double, Double, Int) -> Unit,
    onNudge: (Double, Double, Int) -> Unit,
    onBuyHouse: (House) -> Unit,
    onSellHouse: (House) -> Unit,
    onToggleLock: (House) -> Unit,
    onAdminEvictHouse: (House) -> Unit,
    onEquipVehicle: (String?) -> Unit,
    onNavigateToGarage: () -> Unit,
    onNavigateToJobs: () -> Unit,
    onNavigateToAdminHouses: () -> Unit,
    onSeedCity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ws = WorldConfig.WORLD_SIZE
    var worldX by remember { mutableFloatStateOf((posX.toFloat() * ws).coerceIn(80f, ws - 80f)) }
    var worldY by remember { mutableFloatStateOf((posY.toFloat() * ws).coerceIn(80f, ws - 80f)) }
    var headingDeg by remember { mutableFloatStateOf(0f) }
    var walkCycle by remember { mutableFloatStateOf(0f) }
    var liveSpeedKmh by remember { mutableFloatStateOf(0f) }
    var timeSeconds by remember { mutableFloatStateOf(0f) }
    var isBoosting by remember { mutableStateOf(false) }

    // Joystick normalized vector (-1..1)
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }

    // Tap-to-walk target
    var tapTarget by remember { mutableStateOf<Offset?>(null) }

    // Living traffic simulation list
    val traffic = remember { OpenWorldData.initialTraffic() }
    var lastSyncMs by remember { mutableLongStateOf(0L) }
    var selectedHouse by remember { mutableStateOf<House?>(null) }

    val isDriving = activeVehicle != null
    val carMaxKmh = (activeVehicle?.topSpeedKmh ?: 26L).toFloat()
    val carColor = activeVehicle?.let { parseHexColor(it.colorHex, NeonCyan) } ?: NeonCyan
    val avatarColor = factionColor(citizen?.faction ?: "CIVIL")

    // 60 FPS Open-World Game Loop
    LaunchedEffect(isDriving, carMaxKmh, isBoosting) {
        var lastFrame = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrame = now
            timeSeconds += dt

            OpenWorldData.updateTraffic(traffic, dt)

            val joyMag = hypot(joyX, joyY)
            var dirX = 0f
            var dirY = 0f
            var throttle = 0f

            if (joyMag > 0.08f) {
                tapTarget = null
                dirX = joyX / joyMag
                dirY = joyY / joyMag
                throttle = joyMag.coerceAtMost(1f)
            } else {
                val target = tapTarget
                if (target != null) {
                    val dx = target.x - worldX
                    val dy = target.y - worldY
                    val dist = hypot(dx, dy)
                    if (dist < 22f) {
                        tapTarget = null
                    } else {
                        dirX = dx / dist
                        dirY = dy / dist
                        throttle = 1f
                    }
                }
            }

            if (throttle > 0.01f) {
                val boostMult = if (isDriving && isBoosting) 1.35f else 1f
                val maxWorldPxPerSec = (if (isDriving) 160f + carMaxKmh * 1.15f else 195f) * boostMult
                val moveSpeed = maxWorldPxPerSec * throttle
                worldX = (worldX + dirX * moveSpeed * dt).coerceIn(60f, ws - 60f)
                worldY = (worldY + dirY * moveSpeed * dt).coerceIn(60f, ws - 60f)
                headingDeg = OpenWorldData.headingDegrees(dirX, dirY)
                walkCycle += dt * 11f
                liveSpeedKmh = (carMaxKmh * throttle * boostMult).coerceAtMost(carMaxKmh * 1.35f)

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastSyncMs > 2200L) {
                    lastSyncMs = nowMs
                    onMoveTo((worldX / ws).toDouble(), (worldY / ws).toDouble(), liveSpeedKmh.roundToInt())
                }
            } else {
                liveSpeedKmh = (liveSpeedKmh - dt * 180f).coerceAtLeast(0f)
            }
        }
    }

    val nearbyTarget = remember(worldX, worldY, houses) {
        OpenWorldData.findNearestTarget(worldX, worldY, houses)
    }

    Box(modifier = modifier.fillMaxSize().background(AsphaltObsidian)) {
        // Full-Screen Following-Camera Open World Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("city_map_canvas")
                .pointerInput(Unit) {
                    detectTapGestures { screenTap ->
                        val targetWorldX = (worldX - size.width / 2f + screenTap.x).coerceIn(60f, ws - 60f)
                        val targetWorldY = (worldY - size.height / 2f + screenTap.y).coerceIn(60f, ws - 60f)
                        tapTarget = Offset(targetWorldX, targetWorldY)
                    }
                }
        ) {
            drawOpenWorld(
                camX = worldX,
                camY = worldY,
                playerX = worldX,
                playerY = worldY,
                playerHeadingDeg = headingDeg,
                walkCycle = walkCycle,
                isMoving = liveSpeedKmh > 2f,
                isDriving = isDriving,
                vehicleColor = carColor,
                factionColor = avatarColor,
                playerUid = citizen?.userId,
                houses = houses,
                traffic = traffic,
                timeSeconds = timeSeconds,
                nearbyTarget = nearbyTarget
            )
        }

        // Top Bar: Fast Travel Districts + Live Mini-Map Radar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JumpChip("Centro") { worldX = 1400f; worldY = 1480f; tapTarget = null }
                    JumpChip("Praia") { worldX = 460f; worldY = 1960f; tapTarget = null }
                    JumpChip("Hills") { worldX = 2070f; worldY = 560f; tapTarget = null }
                    JumpChip("DP") { worldX = 960f; worldY = 1520f; tapTarget = null }
                    JumpChip("Loja") { worldX = 1960f; worldY = 2020f; tapTarget = null }
                }

                // Speed + Mode Pill
                Surface(
                    color = AsphaltObsidian.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, (if (isDriving) carColor else avatarColor).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDriving) Icons.Filled.Speed else Icons.Filled.DirectionsWalk,
                            contentDescription = "Modo de movimento",
                            tint = if (isDriving) carColor else NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isDriving) "${liveSpeedKmh.roundToInt()} km/h • ${activeVehicle?.name}"
                            else "${liveSpeedKmh.roundToInt()} km/h • A pé",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (houses.isEmpty() && isAdmin) {
                    Surface(
                        color = AdminGold,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { onSeedCity() }.testTag("map_seed_city_button")
                    ) {
                        Text(
                            text = "Popular Cidade Inicial",
                            style = MaterialTheme.typography.labelLarge,
                            color = AsphaltObsidian,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Live Mini-Map Radar
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawMiniMap(
                        playerX = worldX,
                        playerY = worldY,
                        playerUid = citizen?.userId,
                        houses = houses,
                        playerColor = if (isDriving) carColor else NeonCyan
                    )
                }
            }
        }

        // Contextual Proximity Action Button (pops up when walking/driving near any House or Building!)
        nearbyTarget?.let { target ->
            val label = when (target) {
                is NearbyTarget.HouseTarget -> "${target.house.name} • ${formatMoney(target.house.price)}"
                is NearbyTarget.LandmarkTarget -> target.landmark.actionLabel
            }
            val accent = when (target) {
                is NearbyTarget.HouseTarget -> if (target.house.ownerId == citizen?.userId) AdminGold else EmeraldCash
                is NearbyTarget.LandmarkTarget -> target.landmark.color
            }
            Button(
                onClick = {
                    when (target) {
                        is NearbyTarget.HouseTarget -> selectedHouse = target.house
                        is NearbyTarget.LandmarkTarget -> when (target.landmark.action) {
                            LandmarkAction.DEALERSHIP -> onNavigateToGarage()
                            LandmarkAction.POLICE_JOBS, LandmarkAction.BANK_JOBS -> onNavigateToJobs()
                            LandmarkAction.ADMIN_CITY -> {
                                if (isAdmin) onNavigateToAdminHouses() else onNavigateToJobs()
                            }
                            LandmarkAction.BEACH_CHILL -> Unit
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AsphaltObsidian),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 148.dp, start = 16.dp, end = 16.dp)
                    .height(48.dp)
                    .testTag("world_interact_button")
            ) {
                Icon(
                    imageVector = if (target is NearbyTarget.HouseTarget) Icons.Filled.Home else Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        // Bottom Controls: Virtual Analog Joystick (left) + Car/Turbo Buttons (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualJoystick(
                accent = if (isDriving) carColor else NeonCyan,
                onVectorChange = { x, y ->
                    joyX = x
                    joyY = y
                }
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                if (isDriving) {
                    Surface(
                        color = if (isBoosting) AdminGold else AsphaltObsidian.copy(alpha = 0.88f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .border(1.5.dp, AdminGold, CircleShape)
                            .clickable { isBoosting = !isBoosting }
                            .testTag("world_turbo_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = if (isBoosting) "Desligar turbo" else "Ligar turbo",
                                tint = if (isBoosting) AsphaltObsidian else AdminGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = CardSlate.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(1.5.dp, if (isDriving) carColor else SurfaceStroke, RoundedCornerShape(16.dp))
                        .clickable {
                            if (isDriving) onEquipVehicle(null) else onNavigateToGarage()
                        }
                        .testTag("map_vehicle_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDriving) Icons.Filled.DirectionsWalk else Icons.Filled.DirectionsCar,
                            contentDescription = "Entrar ou sair do carro",
                            tint = if (isDriving) carColor else AdminGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isDriving) "Sair do Carro" else "Pegar Carro",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    // House Interaction Bottom Sheet
    selectedHouse?.let { house ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isOwner = citizen != null && house.ownerId == citizen.userId
        ModalBottomSheet(
            onDismissRequest = { selectedHouse = null },
            sheetState = sheetState,
            containerColor = DeepSlate
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = AdminGold)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(house.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${house.district} • ${HouseTier.fromRaw(house.tier).label} • ${house.garageSlots} vaga(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(formatMoney(house.price), style = MaterialTheme.typography.titleMedium, color = EmeraldCash)
                }

                if (house.description.isNotBlank()) {
                    Text(house.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text(
                    text = if (house.ownerId.isBlank()) "Disponível para compra"
                    else "Dono: ${house.ownerName}${if (house.locked) " (Trancada)" else " (Aberta)"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (house.ownerId.isBlank()) EmeraldCash else AdminGold
                )

                if (house.forSale && house.ownerId.isBlank()) {
                    Button(
                        onClick = { onBuyHouse(house); selectedHouse = null },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldCash, contentColor = AsphaltObsidian),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Comprar Casa • ${formatMoney(house.price)}", fontWeight = FontWeight.Bold)
                    }
                }

                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onToggleLock(house); selectedHouse = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(if (house.locked) Icons.Filled.LockOpen else Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (house.locked) "Destrancar" else "Trancar")
                        }
                        Button(
                            onClick = { onSellHouse(house); selectedHouse = null },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Vender (75%)")
                        }
                    }
                }

                if (isAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { selectedHouse = null; onNavigateToAdminHouses() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Editar ADM", color = AdminGold) }
                        if (house.ownerId.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onAdminEvictHouse(house); selectedHouse = null },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Retomar Casa", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    accent: Color,
    onVectorChange: (Float, Float) -> Unit
) {
    val outerDp = 116.dp
    val knobDp = 46.dp
    val maxRadiusPx = with(LocalDensity.current) { ((outerDp - knobDp) / 2f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(outerDp)
            .clip(CircleShape)
            .background(AsphaltObsidian.copy(alpha = 0.65f))
            .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(maxRadiusPx) {
                detectDragGestures(
                    onDragStart = { start ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val raw = start - c
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) raw * (maxRadiusPx / dist) else raw
                        knobOffset = clamped
                        onVectorChange(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) raw * (maxRadiusPx / dist) else raw
                        knobOffset = clamped
                        onVectorChange(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobDp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.85f))
                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
    }
}

@Composable
private fun JumpChip(label: String, onClick: () -> Unit) {
    Surface(
        color = AsphaltObsidian.copy(alpha = 0.84f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, SurfaceStroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
