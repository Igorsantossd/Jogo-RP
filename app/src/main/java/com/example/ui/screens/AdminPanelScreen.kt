package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.AdminLog
import com.example.data.Citizen
import com.example.data.House
import com.example.data.HouseTier
import com.example.data.Job
import com.example.data.MessageChannel
import com.example.data.OwnedVehicle
import com.example.data.Vehicle
import com.example.data.VehicleCategory
import com.example.data.formatMoney
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FactionBadge
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceStroke

@Composable
fun AdminPanelScreen(
    houses: List<House>,
    vehicles: List<Vehicle>,
    allOwnedVehicles: List<OwnedVehicle>,
    jobs: List<Job>,
    citizens: List<Citizen>,
    logs: List<AdminLog>,
    initialTab: Int = 0,
    onSeedCity: () -> Unit,
    onSaveHouse: (String?, House) -> Unit,
    onDeleteHouse: (House) -> Unit,
    onEvictHouse: (House) -> Unit,
    onAssignHouse: (House, Citizen) -> Unit,
    onSaveVehicle: (String?, Vehicle) -> Unit,
    onDeleteVehicle: (Vehicle) -> Unit,
    onGrantVehicle: (Citizen, Vehicle) -> Unit,
    onConfiscateVehicle: (OwnedVehicle) -> Unit,
    onSaveJob: (String?, Job) -> Unit,
    onDeleteJob: (Job) -> Unit,
    onPayAllSalaries: () -> Unit,
    onUpdateCitizen: (Citizen, Long, Long, Long, String, String, Long, Boolean, String) -> Unit,
    onBroadcastDecree: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var editingHouse by remember { mutableStateOf<House?>(null) }
    var showNewHouse by remember { mutableStateOf(false) }
    var assigningHouse by remember { mutableStateOf<House?>(null) }

    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showNewVehicle by remember { mutableStateOf(false) }
    var grantingVehicle by remember { mutableStateOf<Vehicle?>(null) }

    var editingJob by remember { mutableStateOf<Job?>(null) }
    var showNewJob by remember { mutableStateOf(false) }

    var editingCitizen by remember { mutableStateOf<Citizen?>(null) }
    var decreeText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury ADM Hero Header
        item {
            Surface(
                color = DeepGoldContainer,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, AdminGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(AsphaltObsidian, DeepGoldContainer)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_admin_badge),
                                contentDescription = "Brasão ADM",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, AdminGold, RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CENTRAL SUPREMA • ADM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Controle Total da Cidade",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KpiBox("Casas", houses.size.toString(), Modifier.weight(1f))
                            KpiBox("Carros", vehicles.size.toString(), Modifier.weight(1f))
                            KpiBox("Cargos", jobs.size.toString(), Modifier.weight(1f))
                            KpiBox("Players", citizens.size.toString(), Modifier.weight(1f))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onPayAllSalaries,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdminGold,
                                    contentColor = AsphaltObsidian
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("adm_pay_all_button")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pagar Folha", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onSeedCity,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("adm_seed_city_button")
                            ) {
                                Text("Popular Cidade", color = AdminGold)
                            }
                        }
                    }
                }
            }
        }

        // ADM Sub-navigation tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Casas", "Carros", "Salários", "Cidadãos", "Decreto & Logs").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminGold,
                            selectedLabelColor = AsphaltObsidian
                        ),
                        modifier = Modifier.testTag("adm_tab_$idx")
                    )
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    Button(
                        onClick = { showNewHouse = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AsphaltObsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("adm_new_house_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Criar Nova Casa no Mapa", fontWeight = FontWeight.Bold)
                    }
                }
                if (houses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Filled.HomeWork,
                            "Sem casas",
                            "Clique em Criar Nova Casa ou Popular Cidade para adicionar imóveis."
                        )
                    }
                } else {
                    items(houses, key = { it.id }) { house ->
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceStroke, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(house.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${house.district} • ${HouseTier.fromRaw(house.tier).label} • ${house.garageSlots} vagas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            if (house.ownerId.isBlank()) "Sem dono • ${if (house.forSale) "À venda" else "Bloqueada"}"
                                            else "Dono: ${house.ownerName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (house.ownerId.isBlank()) EmeraldCash else AdminGold
                                        )
                                    }
                                    Text(formatMoney(house.price), style = MaterialTheme.typography.titleMedium, color = EmeraldCash)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { editingHouse = house }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Editar")
                                    }
                                    OutlinedButton(onClick = { assigningHouse = house }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = "Dar casa", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Dar")
                                    }
                                    if (house.ownerId.isNotBlank()) {
                                        OutlinedButton(onClick = { onEvictHouse(house) }, modifier = Modifier.height(48.dp)) {
                                            Text("Retomar", color = AdminGold)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteHouse(house) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Excluir casa", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Button(
                        onClick = { showNewVehicle = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AsphaltObsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("adm_new_vehicle_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Adicionar Carro na Concessionária", fontWeight = FontWeight.Bold)
                    }
                }
                items(vehicles, key = { it.id }) { veh ->
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceStroke, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${veh.brand} ${veh.name}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${VehicleCategory.fromRaw(veh.category).label} • ${veh.topSpeedKmh} km/h • Estoque ${veh.stockCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(formatMoney(veh.price), style = MaterialTheme.typography.titleMedium, color = EmeraldCash)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { editingVehicle = veh }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Editar")
                                }
                                OutlinedButton(onClick = { grantingVehicle = veh }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = AdminGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Entregar", color = AdminGold)
                                }
                                IconButton(onClick = { onDeleteVehicle(veh) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Excluir veículo", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                if (allOwnedVehicles.isNotEmpty()) {
                    item {
                        Text(
                            "CARROS EM GARAGENS DOS JOGADORES (${allOwnedVehicles.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(allOwnedVehicles, key = { it.id }) { owned ->
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceStroke, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${owned.name} • ${owned.plate}", style = MaterialTheme.typography.titleMedium)
                                    Text("Dono: ${owned.ownerName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onConfiscateVehicle(owned) }) {
                                    Text("Confiscar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Button(
                        onClick = { showNewJob = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldCash, contentColor = AsphaltObsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("adm_new_job_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Criar Novo Cargo e Salário", fontWeight = FontWeight.Bold)
                    }
                }
                items(jobs, key = { it.id }) { job ->
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceStroke, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                FactionBadge(job.faction)
                                Spacer(Modifier.height(4.dp))
                                Text(job.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Salário ${formatMoney(job.salary)} + Bônus ${formatMoney(job.shiftBonus)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldCash
                                )
                            }
                            IconButton(onClick = { editingJob = job }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Editar salário", tint = AdminGold)
                            }
                            IconButton(onClick = { onDeleteJob(job) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Excluir cargo", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            3 -> {
                if (citizens.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Filled.People,
                            "Nenhum cidadão listado",
                            "Assim que jogadores entrarem no Nova State RP, você controla saldo, salário e ficha por aqui."
                        )
                    }
                } else {
                    items(citizens, key = { it.userId }) { person ->
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (person.frozen) MaterialTheme.colorScheme.error else SurfaceStroke, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(person.displayName, style = MaterialTheme.typography.titleMedium)
                                        FactionBadge(person.faction)
                                    }
                                    Text(
                                        "${person.jobTitle} • Banco ${formatMoney(person.bank)} • Carteira ${formatMoney(person.cash)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (person.salaryOverride > 0L) {
                                        Text(
                                            "Salário fixo ADM: ${formatMoney(person.salaryOverride)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminGold
                                        )
                                    }
                                }
                                Button(
                                    onClick = { editingCitizen = person },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Editar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                item {
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, AdminGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = AdminGold)
                                Spacer(Modifier.width(8.dp))
                                Text("Publicar Decreto Oficial", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedTextField(
                                value = decreeText,
                                onValueChange = { decreeText = it.take(280) },
                                placeholder = { Text("Ex: Novo salário da Polícia e leilão da Mansão hoje!") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (decreeText.isNotBlank()) {
                                        onBroadcastDecree(decreeText)
                                        decreeText = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Transmitir para Toda Cidade", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (logs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Filled.History,
                            "Nenhuma ação registrada",
                            "Todas as alterações de casas, carros e salários ficam auditadas aqui."
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceStroke, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = AdminGold)
                                    Text(log.target, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewHouse || editingHouse != null) {
        AdminHouseDialog(
            initial = editingHouse,
            onDismiss = {
                showNewHouse = false
                editingHouse = null
            },
            onSave = onSaveHouse
        )
    }

    assigningHouse?.let { house ->
        AdminCitizenPickerDialog(
            title = "Transferir ${house.name}",
            citizens = citizens,
            onDismiss = { assigningHouse = null },
            onPick = { citizen -> onAssignHouse(house, citizen) }
        )
    }

    if (showNewVehicle || editingVehicle != null) {
        AdminVehicleDialog(
            initial = editingVehicle,
            onDismiss = {
                showNewVehicle = false
                editingVehicle = null
            },
            onSave = onSaveVehicle
        )
    }

    grantingVehicle?.let { veh ->
        AdminCitizenPickerDialog(
            title = "Entregar ${veh.name} para...",
            citizens = citizens,
            onDismiss = { grantingVehicle = null },
            onPick = { citizen -> onGrantVehicle(citizen, veh) }
        )
    }

    if (showNewJob || editingJob != null) {
        AdminJobDialog(
            initial = editingJob,
            onDismiss = {
                showNewJob = false
                editingJob = null
            },
            onSave = onSaveJob
        )
    }

    editingCitizen?.let { target ->
        AdminCitizenDialog(
            target = target,
            onDismiss = { editingCitizen = null },
            onSave = { cash, bank, salOverride, faction, jobTitle, wanted, frozen, notes ->
                onUpdateCitizen(target, cash, bank, salOverride, faction, jobTitle, wanted, frozen, notes)
            }
        )
    }
}

@Composable
private fun KpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AsphaltObsidian.copy(alpha = 0.65f))
            .border(1.dp, AdminGold.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = AdminGold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
