package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.House
import com.example.data.HouseTier
import com.example.data.formatMoney
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CardSlate
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceStroke

@Composable
fun RealEstateScreen(
    citizen: Citizen?,
    houses: List<House>,
    isAdmin: Boolean,
    onBuyHouse: (House) -> Unit,
    onSellHouse: (House) -> Unit,
    onToggleLock: (House) -> Unit,
    onAdminOpenHouses: () -> Unit,
    onSeedCity: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableIntStateOf(0) } // 0 = Todas, 1 = À venda, 2 = Minhas
    val myUid = citizen?.userId
    val filteredHouses = remember(houses, selectedFilter, myUid) {
        when (selectedFilter) {
            1 -> houses.filter { it.forSale && it.ownerId.isBlank() }
            2 -> houses.filter { myUid != null && it.ownerId == myUid }
            else -> houses
        }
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
                    painter = painterResource(id = R.drawable.img_house_mansion),
                    contentDescription = "Mansão de luxo em Nova State",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AsphaltObsidian.copy(alpha = 0.15f), AsphaltObsidian.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "IMOBILIÁRIA NOVA STATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Casas & Mansões",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${houses.count { it.forSale }} à venda • ${houses.count { it.ownerId == myUid }} sua(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    OutlinedButton(
                        onClick = onAdminOpenHouses,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AsphaltObsidian.copy(alpha = 0.78f),
                            contentColor = AdminGold
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .testTag("realestate_admin_button")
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
                listOf("Todas", "À venda", "Minhas").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedFilter == idx,
                        onClick = { selectedFilter = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = AsphaltObsidian
                        )
                    )
                }
            }
        }

        if (filteredHouses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.HomeWork,
                    title = if (houses.isEmpty()) "Nenhum imóvel cadastrado" else "Nenhuma casa neste filtro",
                    subtitle = if (houses.isEmpty()) {
                        if (isAdmin) "Popule a cidade inicial ou crie casas personalizadas no painel ADM."
                        else "Aguarde o ADM liberar novos imóveis na cidade."
                    } else "Tente trocar o filtro acima para ver outras propriedades.",
                    actionLabel = if (houses.isEmpty() && isAdmin) "Popular Cidade Inicial" else null,
                    onAction = if (houses.isEmpty() && isAdmin) onSeedCity else null
                )
            }
        } else {
            items(filteredHouses, key = { it.id }) { house ->
                val isOwner = citizen != null && house.ownerId == citizen.userId
                val tierColor = when (HouseTier.fromRaw(house.tier)) {
                    HouseTier.MANSAO -> AdminGold
                    HouseTier.LUXO -> NeonCyan
                    HouseTier.MEDIA -> EmeraldCash
                    HouseTier.POPULAR -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    color = CardSlate,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isOwner) AdminGold.copy(alpha = 0.55f) else SurfaceStroke,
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
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tierColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = HouseTier.fromRaw(house.tier).label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tierColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (isOwner) {
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(AdminGold)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "SUA CASA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AsphaltObsidian,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = house.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = house.district,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Icon(
                                        Icons.Filled.DirectionsCar,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${house.garageSlots} vaga(s)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeonCyan
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(house.price),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldCash,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (house.description.isNotBlank()) {
                            Text(
                                text = house.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (house.forSale && house.ownerId.isBlank()) {
                            Button(
                                onClick = { onBuyHouse(house) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldCash,
                                    contentColor = AsphaltObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("buy_house_${house.id}")
                            ) {
                                Text("Comprar Imóvel", fontWeight = FontWeight.Bold)
                            }
                        } else if (isOwner) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleLock(house) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(
                                        if (house.locked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (house.locked) "Destrancar" else "Trancar")
                                }
                                Button(
                                    onClick = { onSellHouse(house) },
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
                        } else {
                            Text(
                                text = "Proprietário: ${house.ownerName.ifBlank { "Reservado" }}${if (house.locked) " • Trancada" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
