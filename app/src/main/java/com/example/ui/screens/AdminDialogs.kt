package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.Citizen
import com.example.data.Faction
import com.example.data.House
import com.example.data.HouseTier
import com.example.data.Job
import com.example.data.Vehicle
import com.example.data.VehicleCategory
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.SurfaceStroke

private val admSwatches = listOf("#F5B942", "#00D4FF", "#FF4D6A", "#2EE59D", "#3B82F6", "#9AA8C1")

@Composable
fun AdminHouseDialog(
    initial: House?,
    onDismiss: () -> Unit,
    onSave: (String?, House) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var district by remember { mutableStateOf(initial?.district ?: "Centro Financeiro") }
    var tier by remember { mutableStateOf(initial?.tier ?: HouseTier.MEDIA.name) }
    var priceText by remember { mutableStateOf((initial?.price ?: 120000L).toString()) }
    var slotsText by remember { mutableStateOf((initial?.garageSlots ?: 2L).toString()) }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var mapX by remember { mutableDoubleStateOf(initial?.mapX ?: 0.50) }
    var mapY by remember { mutableDoubleStateOf(initial?.mapY ?: 0.50) }
    var forSale by remember { mutableStateOf(initial?.forSale ?: true) }
    var locked by remember { mutableStateOf(initial?.locked ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Casa (ADM)" else "Editar Casa (ADM)") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it.take(48) }, label = { Text("Nome do imóvel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(district, { district = it.take(40) }, label = { Text("Bairro") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HouseTier.entries.forEach { t ->
                        FilterChip(selected = tier == t.name, onClick = { tier = t.name }, label = { Text(t.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        priceText,
                        { priceText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Preço ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        slotsText,
                        { slotsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Vagas") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(desc, { desc = it.take(240) }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                Text("Posição no mapa X: ${"%.2f".format(mapX)}", style = MaterialTheme.typography.labelSmall)
                Slider(value = mapX.toFloat(), onValueChange = { mapX = it.toDouble() }, valueRange = 0.08f..0.92f)
                Text("Posição no mapa Y: ${"%.2f".format(mapY)}", style = MaterialTheme.typography.labelSmall)
                Slider(value = mapY.toFloat(), onValueChange = { mapY = it.toDouble() }, valueRange = 0.08f..0.92f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Disponível à venda")
                    Switch(checked = forSale, onCheckedChange = { forSale = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Porta trancada")
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                onClick = {
                    onSave(
                        initial?.id,
                        (initial ?: House()).copy(
                            name = name.ifBlank { "Casa Nova" },
                            district = district.ifBlank { "Centro" },
                            tier = tier,
                            price = priceText.toLongOrNull() ?: 50000L,
                            garageSlots = (slotsText.toLongOrNull() ?: 1L).coerceIn(0L, 20L),
                            mapX = mapX,
                            mapY = mapY,
                            forSale = forSale,
                            locked = locked,
                            description = desc
                        )
                    )
                    onDismiss()
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdminVehicleDialog(
    initial: Vehicle?,
    onDismiss: () -> Unit,
    onSave: (String?, Vehicle) -> Unit
) {
    var brand by remember { mutableStateOf(initial?.brand ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: VehicleCategory.ESPORTIVO.name) }
    var priceText by remember { mutableStateOf((initial?.price ?: 150000L).toString()) }
    var speedText by remember { mutableStateOf((initial?.topSpeedKmh ?: 280L).toString()) }
    var accelText by remember { mutableStateOf((initial?.acceleration ?: 3.8).toString()) }
    var stockText by remember { mutableStateOf((initial?.stockCount ?: 10L).toString()) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: "#00D4FF") }
    var inStock by remember { mutableStateOf(initial?.inStock ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo Veículo (ADM)" else "Editar Veículo (ADM)") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(brand, { brand = it.take(32) }, label = { Text("Marca") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(cat.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(priceText, { priceText = it.filter(Char::isDigit).take(9) }, label = { Text("Preço ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(stockText, { stockText = it.filter(Char::isDigit).take(4) }, label = { Text("Estoque") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(speedText, { speedText = it.filter(Char::isDigit).take(3) }, label = { Text("Vel. km/h") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(accelText, { accelText = it.take(5) }, label = { Text("0-100 (s)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    admSwatches.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    if (colorHex.equals(hex, true)) 3.dp else 1.dp,
                                    if (colorHex.equals(hex, true)) MaterialTheme.colorScheme.onSurface else SurfaceStroke,
                                    CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Disponível na loja")
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                onClick = {
                    onSave(
                        initial?.id,
                        (initial ?: Vehicle()).copy(
                            brand = brand.ifBlank { "Nova Motors" },
                            name = name.ifBlank { "Custom GT" },
                            category = category,
                            price = priceText.toLongOrNull() ?: 50000L,
                            topSpeedKmh = (speedText.toLongOrNull() ?: 220L).coerceIn(40L, 550L),
                            acceleration = (accelText.replace(",", ".").toDoubleOrNull() ?: 4.5).coerceIn(1.0, 20.0),
                            stockCount = (stockText.toLongOrNull() ?: 1L).coerceIn(0L, 9999L),
                            colorHex = colorHex,
                            inStock = inStock
                        )
                    )
                    onDismiss()
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdminJobDialog(
    initial: Job?,
    onDismiss: () -> Unit,
    onSave: (String?, Job) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var faction by remember { mutableStateOf(initial?.faction ?: Faction.CIVIL.name) }
    var salaryText by remember { mutableStateOf((initial?.salary ?: 3000L).toString()) }
    var bonusText by remember { mutableStateOf((initial?.shiftBonus ?: 800L).toString()) }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var hiringOpen by remember { mutableStateOf(initial?.hiringOpen ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo Cargo & Salário" else "Editar Salário & Cargo") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(title, { title = it.take(48) }, label = { Text("Título do cargo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Faction.entries.forEach { f ->
                        FilterChip(selected = faction == f.name, onClick = { faction = f.name }, label = { Text(f.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(salaryText, { salaryText = it.filter(Char::isDigit).take(8) }, label = { Text("Salário ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(bonusText, { bonusText = it.filter(Char::isDigit).take(7) }, label = { Text("Bônus ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(desc, { desc = it.take(200) }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Vagas abertas")
                    Switch(checked = hiringOpen, onCheckedChange = { hiringOpen = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                onClick = {
                    onSave(
                        initial?.id,
                        (initial ?: Job()).copy(
                            title = title.ifBlank { "Novo Cargo" },
                            faction = faction,
                            salary = salaryText.toLongOrNull() ?: 2000L,
                            shiftBonus = bonusText.toLongOrNull() ?: 0L,
                            hiringOpen = hiringOpen,
                            description = desc
                        )
                    )
                    onDismiss()
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdminCitizenDialog(
    target: Citizen,
    onDismiss: () -> Unit,
    onSave: (cash: Long, bank: Long, salaryOverride: Long, faction: String, jobTitle: String, wanted: Long, frozen: Boolean, notes: String) -> Unit
) {
    var cashText by remember { mutableStateOf(target.cash.toString()) }
    var bankText by remember { mutableStateOf(target.bank.toString()) }
    var salText by remember { mutableStateOf(target.salaryOverride.toString()) }
    var faction by remember { mutableStateOf(target.faction) }
    var jobTitle by remember { mutableStateOf(target.jobTitle) }
    var wantedText by remember { mutableStateOf(target.wantedLevel.toString()) }
    var frozen by remember { mutableStateOf(target.frozen) }
    var notes by remember { mutableStateOf(target.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADM • ${target.displayName}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cashText, { cashText = it.filter(Char::isDigit).take(10) }, label = { Text("Carteira ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(bankText, { bankText = it.filter(Char::isDigit).take(10) }, label = { Text("Banco ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(salText, { salText = it.filter(Char::isDigit).take(8) }, label = { Text("Salário fixo ADM (0 = padrão)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Faction.entries.forEach { f ->
                        FilterChip(selected = faction == f.name, onClick = { faction = f.name }, label = { Text(f.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(jobTitle, { jobTitle = it.take(48) }, label = { Text("Cargo") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(wantedText, { wantedText = it.filter(Char::isDigit).take(1) }, label = { Text("Estrelas") }, singleLine = true, modifier = Modifier.weight(0.45f))
                }
                OutlinedTextField(notes, { notes = it.take(300) }, label = { Text("Anotações ADM") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Congelar conta (bloqueia ações)")
                    Switch(checked = frozen, onCheckedChange = { frozen = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = AsphaltObsidian),
                onClick = {
                    onSave(
                        cashText.toLongOrNull() ?: target.cash,
                        bankText.toLongOrNull() ?: target.bank,
                        salText.toLongOrNull() ?: 0L,
                        faction,
                        jobTitle,
                        (wantedText.toLongOrNull() ?: 0L).coerceIn(0L, 5L),
                        frozen,
                        notes
                    )
                    onDismiss()
                }
            ) { Text("Aplicar Poderes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdminCitizenPickerDialog(
    title: String,
    citizens: List<Citizen>,
    onDismiss: () -> Unit,
    onPick: (Citizen) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (citizens.isEmpty()) {
                    Text("Nenhum cidadão encontrado ainda.")
                } else {
                    citizens.forEach { c ->
                        Button(
                            onClick = {
                                onPick(c)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${c.displayName} (${c.jobTitle})")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}
