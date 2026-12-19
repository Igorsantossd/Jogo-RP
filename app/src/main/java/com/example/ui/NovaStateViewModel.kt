package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminLog
import com.example.data.Citizen
import com.example.data.CityMessage
import com.example.data.House
import com.example.data.Job
import com.example.data.MessageChannel
import com.example.data.OwnedVehicle
import com.example.data.RpRepository
import com.example.data.UiState
import com.example.data.Vehicle
import com.example.data.formatMoney
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NovaStateViewModel(
    private val repository: RpRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialIsAdmin: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(initialIsAdmin)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Active car equipped for driving on the 2D city map
    private val _activeVehicleId = MutableStateFlow<String?>(null)
    val activeVehicleId: StateFlow<String?> = _activeVehicleId.asStateFlow()

    // Smooth local map coordinates for responsive driving HUD
    private val _localPosX = MutableStateFlow(0.50)
    val localPosX: StateFlow<Double> = _localPosX.asStateFlow()

    private val _localPosY = MutableStateFlow(0.50)
    val localPosY: StateFlow<Double> = _localPosY.asStateFlow()

    private val _currentSpeedKmh = MutableStateFlow(0)
    val currentSpeedKmh: StateFlow<Int> = _currentSpeedKmh.asStateFlow()

    private var positionSyncJob: CoroutineJob? = null
    private var speedDecayJob: CoroutineJob? = null
    private var initializedPos = false

    val citizenState: StateFlow<UiState<Citizen?>> = repository.observeCitizen(currentUserId)
        .asUiState("Falha ao carregar seu personagem.")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val housesState: StateFlow<UiState<List<House>>> = repository.observeHouses(currentUserId)
        .asUiState("Falha ao carregar os imóveis da cidade.")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val vehiclesState: StateFlow<UiState<List<Vehicle>>> = repository.observeVehicles(currentUserId)
        .asUiState("Falha ao carregar a concessionária.")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownedVehiclesState: StateFlow<UiState<List<OwnedVehicle>>> =
        repository.observeOwnedVehicles(currentUserId, initialIsAdmin)
            .asUiState("Falha ao carregar a garagem.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val jobsState: StateFlow<UiState<List<Job>>> = repository.observeJobs(currentUserId)
        .asUiState("Falha ao carregar os empregos.")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<CityMessage>>> = repository.observeMessages(currentUserId)
        .asUiState("Falha ao carregar o rádio RP.")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allCitizensState: StateFlow<UiState<List<Citizen>>> =
        if (initialIsAdmin) {
            repository.observeAllCitizens(currentUserId)
                .asUiState("Falha ao carregar cidadãos.")
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminLogsState: StateFlow<UiState<List<AdminLog>>> =
        if (initialIsAdmin) {
            repository.observeAdminLogs(currentUserId)
                .asUiState("Falha ao carregar logs ADM.")
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    init {
        viewModelScope.launch {
            val markerAdmin = if (initialIsAdmin) true else repository.checkAdminMarker(currentUserId)
            _isAdmin.value = markerAdmin
            repository.ensureCitizenProfile(currentUserId, initialDisplayName, markerAdmin)
                .onFailure { emitError(it, "Erro ao criar personagem inicial.") }
        }
        viewModelScope.launch {
            citizenState.collect { state ->
                if (state is UiState.Success && state.data != null && !initializedPos) {
                    initializedPos = true
                    _localPosX.value = state.data.posX
                    _localPosY.value = state.data.posY
                }
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error, fallbackError)))
            }

    private fun emitMessage(text: String) {
        _feedback.tryEmit(text)
    }

    private fun emitError(error: Throwable, fallback: String) {
        _feedback.tryEmit(friendlyFirestoreMessage(error, fallback))
    }

    fun driveTo(targetX: Double, targetY: Double, maxVehicleSpeedKmh: Int) {
        val clampedX = targetX.coerceIn(0.06, 0.94)
        val clampedY = targetY.coerceIn(0.06, 0.94)
        val dx = clampedX - _localPosX.value
        val dy = clampedY - _localPosY.value
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        _localPosX.value = clampedX
        _localPosY.value = clampedY

        val estimatedSpeed = (dist * maxVehicleSpeedKmh * 2.4)
            .toInt()
            .coerceIn(if (maxVehicleSpeedKmh > 60) 42 else 12, maxVehicleSpeedKmh)
        _currentSpeedKmh.value = estimatedSpeed

        speedDecayJob?.cancel()
        speedDecayJob = viewModelScope.launch {
            delay(1400L)
            _currentSpeedKmh.value = 0
        }

        positionSyncJob?.cancel()
        positionSyncJob = viewModelScope.launch {
            delay(450L)
            repository.updateCitizenPosition(currentUserId, clampedX, clampedY)
        }
    }

    fun nudgePosition(dx: Double, dy: Double, maxVehicleSpeedKmh: Int) {
        driveTo(_localPosX.value + dx, _localPosY.value + dy, maxVehicleSpeedKmh)
    }

    fun equipVehicle(ownedId: String?) {
        _activeVehicleId.value = ownedId
        emitMessage(if (ownedId == null) "Você saiu do veículo e está a pé." else "Veículo pronto para rodar no mapa!")
    }

    // --- Citizen Actions ---

    fun selectJob(displayName: String, job: Job) = runAction("Cargo atualizado: ${job.title}") {
        repository.selectJobAndFaction(currentUserId, displayName, job)
    }

    fun claimPaycheck(citizen: Citizen, jobs: List<Job>) {
        val job = jobs.firstOrNull { it.id == citizen.jobId }
        val baseSalary = if (citizen.salaryOverride > 0L) citizen.salaryOverride else job?.salary ?: 2000L
        val bonus = job?.shiftBonus ?: 0L
        val total = baseSalary + bonus
        val raiseWanted = citizen.faction == "GANGUE" && (0..2).random() == 0
        runAction(
            if (raiseWanted) "Salário recebido (+${formatMoney(total)}) • Atenção: +1 estrela de procurado!"
            else "Turno concluído! +${formatMoney(total)} depositado no banco."
        ) {
            repository.claimShiftPaycheck(citizen, total, raiseWanted)
        }
    }

    fun transferMoney(citizen: Citizen, toBank: Boolean, amount: Long) = runAction(
        if (toBank) "${formatMoney(amount)} depositado no banco."
        else "${formatMoney(amount)} sacado para a carteira."
    ) {
        repository.transferCashToBank(citizen, toBank, amount)
    }

    fun payBail(citizen: Citizen) {
        val bail = citizen.wantedLevel * 2500L
        if (bail <= 0L) return
        runAction("Fiança paga (${formatMoney(bail)}). Ficha limpa!") {
            repository.clearWantedWithBail(citizen, bail)
        }
    }

    fun buyHouse(citizen: Citizen, house: House) = runAction("Parabéns! ${house.name} agora é sua.") {
        repository.buyHouse(citizen, house)
    }

    fun sellHouse(citizen: Citizen, house: House) = runAction("Casa vendida por ${formatMoney((house.price * 75L) / 100L)}.") {
        repository.sellHouse(citizen, house)
    }

    fun toggleHouseLock(house: House) = runAction(if (house.locked) "Porta destrancada." else "Porta trancada.") {
        repository.toggleHouseLock(house)
    }

    fun buyVehicle(citizen: Citizen, vehicle: Vehicle) = runAction("${vehicle.brand} ${vehicle.name} entregue na garagem!") {
        repository.buyVehicle(citizen, vehicle)
    }

    fun customizeVehicle(ownedId: String, plate: String, colorHex: String) = runAction("Placa e pintura salvas!") {
        repository.customizeOwnedVehicle(ownedId, plate, colorHex)
    }

    fun sellVehicle(citizen: Citizen, owned: OwnedVehicle) {
        if (_activeVehicleId.value == owned.id) _activeVehicleId.value = null
        runAction("Veículo vendido por ${formatMoney((owned.purchasePrice * 65L) / 100L)}.") {
            repository.sellOwnedVehicle(citizen, owned)
        }
    }

    fun sendMessage(senderName: String, faction: String, channel: MessageChannel, text: String, isAnnouncement: Boolean = false) =
        runAction(if (isAnnouncement) "Decreto oficial publicado!" else "Mensagem enviada no rádio.") {
            repository.sendCityMessage(senderName, faction, channel, text, isAnnouncement)
        }

    // --- ADM Total Power Actions ---

    fun seedCity() = runAction("Cidade populada com casas, carros e empregos iniciais!") {
        repository.seedInitialCity()
    }

    fun adminSaveHouse(existingId: String?, house: House) = runAction(
        if (existingId.isNullOrBlank()) "Casa criada com sucesso!" else "Casa atualizada pelo ADM!"
    ) {
        repository.adminSaveHouse(existingId, house)
    }

    fun adminDeleteHouse(house: House) = runAction("Casa removida da cidade.") {
        repository.adminDeleteHouse(house)
    }

    fun adminEvictHouse(house: House) = runAction("Imóvel retomado e colocado à venda!") {
        repository.adminSaveHouse(
            house.id,
            house.copy(ownerId = "", ownerName = "", forSale = true, locked = false)
        )
    }

    fun adminAssignHouse(house: House, citizen: Citizen) = runAction("${house.name} transferida para ${citizen.displayName}!") {
        repository.adminSaveHouse(
            house.id,
            house.copy(ownerId = citizen.userId, ownerName = citizen.displayName, forSale = false, locked = false)
        )
    }

    fun adminSaveVehicle(existingId: String?, vehicle: Vehicle) = runAction(
        if (existingId.isNullOrBlank()) "Veículo adicionado à concessionária!" else "Veículo atualizado pelo ADM!"
    ) {
        repository.adminSaveVehicle(existingId, vehicle)
    }

    fun adminDeleteVehicle(vehicle: Vehicle) = runAction("Veículo removido da concessionária.") {
        repository.adminDeleteVehicle(vehicle)
    }

    fun adminGrantVehicle(citizen: Citizen, vehicle: Vehicle) = runAction(
        "${vehicle.name} entregue direto na garagem de ${citizen.displayName}!"
    ) {
        repository.adminGrantVehicleToCitizen(citizen, vehicle)
    }

    fun adminConfiscateVehicle(owned: OwnedVehicle) = runAction("Veículo confiscado pelo ADM.") {
        repository.adminConfiscateVehicle(owned)
    }

    fun adminSaveJob(existingId: String?, job: Job) = runAction(
        if (existingId.isNullOrBlank()) "Emprego criado com salário definido!" else "Salário e cargo atualizados!"
    ) {
        repository.adminSaveJob(existingId, job)
    }

    fun adminDeleteJob(job: Job) = runAction("Emprego removido da prefeitura.") {
        repository.adminDeleteJob(job)
    }

    fun adminUpdateCitizen(
        target: Citizen,
        cash: Long,
        bank: Long,
        salaryOverride: Long,
        faction: String,
        jobTitle: String,
        wantedLevel: Long,
        frozen: Boolean,
        notes: String
    ) = runAction("Ficha de ${target.displayName} atualizada pelo ADM!") {
        repository.adminUpdateCitizen(target, cash, bank, salaryOverride, faction, jobTitle, wantedLevel, frozen, notes)
    }

    fun adminPayAllSalaries(citizens: List<Citizen>, jobs: List<Job>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminPayAllSalaries(citizens, jobs)
                .onSuccess { count -> emitMessage("Folha salarial paga para $count cidadão(s)!") }
                .onFailure { emitError(it, "Falha ao pagar folha geral.") }
            _isBusy.value = false
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess { emitMessage(successMessage) }
                .onFailure { emitError(it, "Não foi possível concluir a ação.") }
            _isBusy.value = false
        }
    }
}
