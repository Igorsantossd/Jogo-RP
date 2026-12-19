package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Citizen
import com.example.data.CityMessage
import com.example.data.Job
import com.example.data.MessageChannel
import com.example.data.formatMoney
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FactionBadge
import com.example.ui.theme.AdminGold
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CardSlate
import com.example.ui.theme.CrimsonWanted
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceStroke

@Composable
fun JobsAndRadioScreen(
    citizen: Citizen?,
    jobs: List<Job>,
    messages: List<CityMessage>,
    isAdmin: Boolean,
    onSelectJob: (String, Job) -> Unit,
    onClaimPaycheck: () -> Unit,
    onTransferMoney: (Boolean, Long) -> Unit,
    onPayBail: () -> Unit,
    onSendMessage: (MessageChannel, String, Boolean) -> Unit,
    onSeedCity: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Empregos & Banco, 1 = Rádio RP
    var rpNameInput by remember(citizen?.displayName) { mutableStateOf(citizen?.displayName ?: "") }
    var atmAmountText by remember { mutableStateOf("1000") }
    var chatText by remember { mutableStateOf("") }
    var selectedChannel by remember { mutableStateOf(MessageChannel.GERAL) }

    val activeJob = jobs.firstOrNull { it.id == citizen?.jobId }
    val effectiveSalary = if ((citizen?.salaryOverride ?: 0L) > 0L) citizen!!.salaryOverride
    else activeJob?.salary ?: 2000L
    val shiftBonus = activeJob?.shiftBonus ?: 0L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Empregos & Salário") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldCash,
                        selectedLabelColor = AsphaltObsidian
                    )
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Rádio RP (${messages.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = AsphaltObsidian
                    )
                )
            }
        }

        if (tab == 0) {
            // Current Paycheck Card
            item {
                Surface(
                    color = CardSlate,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldCash.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SEU CONTRACHEQUE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldCash,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = citizen?.jobTitle ?: "Motorista Executivo",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                if ((citizen?.salaryOverride ?: 0L) > 0L) {
                                    Text(
                                        text = "Salário especial definido pelo ADM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AdminGold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatMoney(effectiveSalary + shiftBonus),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldCash
                                )
                                Text(
                                    text = "Turnos: ${citizen?.shiftsCompleted ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onClaimPaycheck,
                            enabled = citizen?.frozen != true,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldCash,
                                contentColor = AsphaltObsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("claim_paycheck_button")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (citizen?.frozen == true) "Conta congelada pelo ADM"
                                else "Bater Ponto • Receber ${formatMoney(effectiveSalary + shiftBonus)}",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if ((citizen?.wantedLevel ?: 0L) > 0L) {
                            val bail = (citizen?.wantedLevel ?: 0L) * 2500L
                            OutlinedButton(
                                onClick = onPayBail,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, tint = CrimsonWanted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pagar Fiança (${formatMoney(bail)}) e limpar ficha", color = CrimsonWanted)
                            }
                        }
                    }
                }
            }

            // ATM Quick Transfer
            item {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Caixa Eletrônico • Nova Bank", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = atmAmountText,
                            onValueChange = { atmAmountText = it.filter(Char::isDigit).take(8) },
                            label = { Text("Valor ($)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { atmAmountText.toLongOrNull()?.let { onTransferMoney(true, it) } },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AsphaltObsidian),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Depositar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { atmAmountText.toLongOrNull()?.let { onTransferMoney(false, it) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Sacar")
                            }
                        }
                    }
                }
            }

            // RP Name Editor
            item {
                OutlinedTextField(
                    value = rpNameInput,
                    onValueChange = { rpNameInput = it.take(32) },
                    label = { Text("Seu Nome no RP (usado ao trocar de cargo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (jobs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Work,
                        title = "Nenhum emprego cadastrado",
                        subtitle = if (isAdmin) "Crie empregos e defina salários no painel ADM ou popule a cidade."
                        else "Aguarde o ADM abrir vagas e salários na prefeitura.",
                        actionLabel = if (isAdmin) "Popular Cidade Inicial" else null,
                        onAction = if (isAdmin) onSeedCity else null
                    )
                }
            } else {
                items(jobs, key = { it.id }) { job ->
                    val isCurrent = citizen?.jobId == job.id
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isCurrent) NeonCyan else SurfaceStroke,
                                RoundedCornerShape(18.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    FactionBadge(job.faction)
                                    Spacer(Modifier.height(6.dp))
                                    Text(job.title, style = MaterialTheme.typography.titleLarge)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatMoney(job.salary),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldCash,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+${formatMoney(job.shiftBonus)} bônus",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (job.description.isNotBlank()) {
                                Text(
                                    text = job.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onSelectJob(rpNameInput.ifBlank { citizen?.displayName ?: "Cidadão" }, job) },
                                enabled = job.hiringOpen && !isCurrent,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrent) SurfaceStroke else NeonCyan,
                                    contentColor = if (isCurrent) MaterialTheme.colorScheme.onSurface else AsphaltObsidian
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                if (isCurrent) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cargo Atual")
                                } else {
                                    Text(
                                        if (job.hiringOpen) "Assumir Cargo" else "Vagas Fechadas",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Rádio RP tab
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val allowedChannels = if (isAdmin) MessageChannel.entries
                        else listOf(MessageChannel.GERAL, MessageChannel.POLICIA, MessageChannel.GANGUE)
                        allowedChannels.forEach { ch ->
                            FilterChip(
                                selected = selectedChannel == ch,
                                onClick = { selectedChannel = ch },
                                label = { Text(ch.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (ch == MessageChannel.DECRETO) AdminGold else NeonCyan,
                                    selectedLabelColor = AsphaltObsidian
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatText,
                            onValueChange = { chatText = it.take(280) },
                            placeholder = {
                                Text(
                                    if (selectedChannel == MessageChannel.DECRETO) "Publicar decreto oficial..."
                                    else "Falar no rádio ${selectedChannel.label}..."
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (chatText.isNotBlank()) {
                                    onSendMessage(
                                        selectedChannel,
                                        chatText,
                                        isAdmin && selectedChannel == MessageChannel.DECRETO
                                    )
                                    chatText = ""
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selectedChannel == MessageChannel.DECRETO) AdminGold else NeonCyan)
                                .testTag("send_radio_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar no rádio",
                                tint = AsphaltObsidian
                            )
                        }
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Campaign,
                        title = "Rádio em silêncio",
                        subtitle = "Envie a primeira mensagem da cidade ou publique um decreto oficial."
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isDecree = msg.announcement || msg.channel == MessageChannel.DECRETO.name
                    Surface(
                        color = if (isDecree) DeepGoldContainer else CardSlate,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isDecree) AdminGold else SurfaceStroke,
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isDecree) AdminGold else MaterialTheme.colorScheme.onSurface
                                    )
                                    FactionBadge(msg.faction)
                                }
                                Text(
                                    text = MessageChannel.fromRaw(msg.channel).label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDecree) AdminGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
