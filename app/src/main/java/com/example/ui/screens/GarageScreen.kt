package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Citizen
import com.example.data.OwnedVehicle
import com.example.data.Vehicle
import com.example.data.VehicleCategory
import com.example.data.formatMoney
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CardSlate
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceStroke

private val carColorPalette = listOf("#00D4FF", "#F5B942", "#FF4D6A", "#2EE59D", "#3B82F6", "#F3F6FC")

@Composable
fun GarageScreen(
    citizen: Citizen?,
    catalog: List<Vehicle>,
    ownedVehicles: List<OwnedVehicle>,
    activeVehicleId: String?,
    isAdmin: Boolean,
    onBuyVehicle: (Vehicle) -> Unit,
    onEquipVehicle: (String?) -> Unit,
    onCustomizeVehicle: (String, String, String) -> Unit,
    onSellVehicle: (OwnedVehicle) -> Unit,
    onAdminOpenVehicles: () -> Unit,
    onSeedCity: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Concessionária, 1 = Minha Garagem
    var editingVehicle by remember { mutableStateOf<OwnedVehicle?>(null) }

    val myCars = remember(ownedVehicles, citizen?.userId) {
        ownedVehicles.filter { it.ownerId == citizen?.userId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, SurfaceStroke, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_car_supercar),
                    contentDescription = "Supercarro na garagem Nova State",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AsphaltObsidian.copy(alpha = 0.12f), AsphaltObsidian.copy(alpha = 0.9f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "CONCESSIONÁRIA & GARAGEM",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Veículos de Elite",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${catalog.size} modelos no catálogo • ${myCars.size} na sua garagem",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    OutlinedButton(
                        onClick = onAdminOpenVehicles,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AsphaltObsidian.copy(alpha = 0.78f),
                            contentColor = AdminGold
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .testTag("garage_admin_button")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ADM")
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Concessionária (${catalog.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = AsphaltObsidian
                    )
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Minha Garagem (${myCars.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AdminGold,
                        selectedLabelColor = AsphaltObsidian
                    )
                )
            }
        }

        if (tab == 0) {
            if (catalog.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.DirectionsCar,
                        title = "Concessionária vazia",
                        subtitle = if (isAdmin) "Adicione carros ou popule a cidade inicial para começar."
                        else "Aguarde o ADM abastecer o estoque de veículos.",
                        actionLabel = if (isAdmin) "Popular Cidade Inicial" else null,
                        onAction = if (isAdmin) onSeedCity else null
                    )
                }
            } else {
                items(catalog, key = { it.id }) { vehicle ->
                    val swatch = parseHexColor(vehicle.colorHex)
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SurfaceStroke, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(swatch.copy(alpha = 0.16f))
                                            .border(1.5.dp, swatch, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.DirectionsCar,
                                            contentDescription = null,
                                            tint = swatch,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${vehicle.brand} • ${VehicleCategory.fromRaw(vehicle.category).label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = swatch,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = vehicle.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatMoney(vehicle.price),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldCash,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (vehicle.inStock && vehicle.stockCount > 0L)
                                            "${vehicle.stockCount} em estoque" else "Esgotado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (vehicle.inStock && vehicle.stockCount > 0L)
                                            MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Speed, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Vel. Máx: ${vehicle.topSpeedKmh} km/h", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text("0-100: ${"%.1f".format(vehicle.acceleration)}s", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { (vehicle.topSpeedKmh / 420f).coerceIn(0.1f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                    color = swatch,
                                    trackColor = AsphaltObsidian
                                )
                            }

                            Button(
                                onClick = { onBuyVehicle(vehicle) },
                                enabled = vehicle.inStock && vehicle.stockCount > 0L,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = AsphaltObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("buy_vehicle_${vehicle.id}")
                            ) {
                                Text(
                                    if (vehicle.inStock && vehicle.stockCount > 0L) "Comprar Veículo" else "Sem estoque",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (myCars.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.DirectionsCar,
                        title = "Sua garagem está vazia",
                        subtitle = "Compre um carro na concessionária ou solicite ao ADM para testar o mapa em alta velocidade."
                    )
                }
            } else {
                items(myCars, key = { it.id }) { car ->
                    val swatch = parseHexColor(car.colorHex)
                    val isEquipped = car.id == activeVehicleId
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isEquipped) AdminGold else SurfaceStroke,
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatch.copy(alpha = 0.2f))
                                            .border(2.dp, swatch, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = swatch)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(car.name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "Placa ${car.plate} • ${car.topSpeedKmh} km/h",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isEquipped) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AdminGold)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            "EM USO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AsphaltObsidian,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onEquipVehicle(if (isEquipped) null else car.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isEquipped) SurfaceStroke else NeonCyan,
                                        contentColor = if (isEquipped) MaterialTheme.colorScheme.onSurface else AsphaltObsidian
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (isEquipped) "Guardar" else "Dirigir", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { editingVehicle = car },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Customizar placa e cor", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { onSellVehicle(car) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("65%", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingVehicle?.let { car ->
        var plate by remember(car.id) { mutableStateOf(car.plate) }
        var colorHex by remember(car.id) { mutableStateOf(car.colorHex) }
        AlertDialog(
            onDismissRequest = { editingVehicle = null },
            title = { Text("Customizar ${car.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it.uppercase().take(10) },
                        label = { Text("Placa do veículo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Cor da pintura", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        carColorPalette.forEach { hex ->
                            val selected = colorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else SurfaceStroke,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCustomizeVehicle(car.id, plate, colorHex)
                    editingVehicle = null
                }) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingVehicle = null }) { Text("Cancelar") }
            }
        )
    }
}
