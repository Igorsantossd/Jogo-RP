package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para continuar.")

    private fun <T> Flow<T>.logFirestoreErrors(operation: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, operation, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeCitizen(uid: String): Flow<Citizen?> = flow {
        require(uid.isNotBlank())
        val path = "citizens/$uid"
        emitAll(
            db.collection("citizens").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(Citizen::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeAllCitizens(expectedUid: String): Flow<List<Citizen>> = flow {
        val path = "citizens"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Citizen::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.bank + it.cash }
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    fun observeHouses(expectedUid: String): Flow<List<House>> = flow {
        val path = "houses"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(House::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.price }
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    fun observeVehicles(expectedUid: String): Flow<List<Vehicle>> = flow {
        val path = "vehicles"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Vehicle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.price }
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    fun observeOwnedVehicles(uid: String, isAdmin: Boolean): Flow<List<OwnedVehicle>> = flow {
        val path = "owned_vehicles"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("ownerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(OwnedVehicle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.purchasePrice }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeJobs(expectedUid: String): Flow<List<Job>> = flow {
        val path = "jobs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Job::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.salary }
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    fun observeMessages(expectedUid: String): Flow<List<CityMessage>> = flow {
        val path = "city_messages"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CityMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(80)
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    fun observeAdminLogs(expectedUid: String): Flow<List<AdminLog>> = flow {
        val path = "admin_logs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(60)
                }
                .logFirestoreErrors(OperationType.LIST, path, expectedUid)
        )
    }

    suspend fun checkAdminMarker(uid: String): Boolean = try {
        val doc = db.collection("admins").document(uid).get().await()
        doc.exists()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    // --- Citizen Setup & Gameplay ---

    suspend fun ensureCitizenProfile(uid: String, displayName: String, isAdmin: Boolean): Result<Unit> {
        val path = "citizens/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val docRef = db.collection("citizens").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { if (isAdmin) "Fundador ADM" else "Cidadão" }
                    .take(32).let { if (it.length < 2) "Cidadão" else it }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "faction" to Faction.CIVIL.name,
                    "jobId" to "job_driver",
                    "jobTitle" to "Motorista Executivo",
                    "cash" to if (isAdmin) 50000L else 5000L,
                    "bank" to if (isAdmin) 500000L else 15000L,
                    "salaryOverride" to 0L,
                    "wantedLevel" to 0L,
                    "shiftsCompleted" to 0L,
                    "posX" to 0.50,
                    "posY" to 0.50,
                    "role" to if (isAdmin) "ADMIN" else "CITIZEN",
                    "frozen" to false,
                    "lastPaydayAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCitizenPosition(uid: String, posX: Double, posY: Double): Result<Unit> {
        val path = "citizens/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("citizens").document(uid).update(
                mapOf(
                    "posX" to posX.coerceIn(0.05, 0.95),
                    "posY" to posY.coerceIn(0.05, 0.95),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectJobAndFaction(uid: String, displayName: String, job: Job): Result<Unit> {
        val path = "citizens/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val safeName = displayName.trim().take(32)
            require(safeName.length >= 2) { "O nome deve ter pelo menos 2 caracteres." }
            db.collection("citizens").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "faction" to job.faction,
                    "jobId" to job.id,
                    "jobTitle" to job.title.take(48),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimShiftPaycheck(citizen: Citizen, amount: Long, raiseWanted: Boolean): Result<Unit> {
        val path = "citizens/${citizen.userId}"
        return try {
            val authUid = requireUserId()
            check(authUid == citizen.userId)
            val newBank = (citizen.bank + amount).coerceAtMost(1_000_000_000L)
            val newWanted = if (raiseWanted) (citizen.wantedLevel + 1L).coerceAtMost(5L) else citizen.wantedLevel
            db.collection("citizens").document(citizen.userId).update(
                mapOf(
                    "bank" to newBank,
                    "wantedLevel" to newWanted,
                    "shiftsCompleted" to citizen.shiftsCompleted + 1L,
                    "lastPaydayAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferCashToBank(citizen: Citizen, toBank: Boolean, amount: Long): Result<Unit> {
        val path = "citizens/${citizen.userId}"
        return try {
            val authUid = requireUserId()
            check(authUid == citizen.userId)
            require(amount > 0L) { "Informe um valor maior que zero." }
            val newCash: Long
            val newBank: Long
            if (toBank) {
                require(citizen.cash >= amount) { "Dinheiro insuficiente na carteira." }
                newCash = citizen.cash - amount
                newBank = citizen.bank + amount
            } else {
                require(citizen.bank >= amount) { "Saldo insuficiente no banco." }
                newCash = citizen.cash + amount
                newBank = citizen.bank - amount
            }
            db.collection("citizens").document(citizen.userId).update(
                mapOf(
                    "cash" to newCash,
                    "bank" to newBank,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearWantedWithBail(citizen: Citizen, bailAmount: Long): Result<Unit> {
        val path = "citizens/${citizen.userId}"
        return try {
            requireUserId()
            require(citizen.bank >= bailAmount) { "Saldo bancário insuficiente para fiança." }
            db.collection("citizens").document(citizen.userId).update(
                mapOf(
                    "bank" to citizen.bank - bailAmount,
                    "wantedLevel" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Houses (Citizen Actions) ---

    suspend fun buyHouse(citizen: Citizen, house: House): Result<Unit> {
        val path = "houses/${house.id}"
        return try {
            val uid = requireUserId()
            require(house.forSale && house.ownerId.isBlank()) { "Este imóvel não está à venda." }
            require(citizen.bank >= house.price) { "Saldo bancário insuficiente (${formatMoney(house.price)})." }
            val batch = db.batch()
            batch.update(
                db.collection("houses").document(house.id),
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to citizen.displayName.take(48),
                    "forSale" to false,
                    "locked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("citizens").document(uid),
                mapOf(
                    "bank" to citizen.bank - house.price,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sellHouse(citizen: Citizen, house: House): Result<Unit> {
        val path = "houses/${house.id}"
        return try {
            val uid = requireUserId()
            require(house.ownerId == uid) { "Você não é dono deste imóvel." }
            val refund = (house.price * 75L) / 100L
            val batch = db.batch()
            batch.update(
                db.collection("houses").document(house.id),
                mapOf(
                    "ownerId" to "",
                    "ownerName" to "",
                    "forSale" to true,
                    "locked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("citizens").document(uid),
                mapOf(
                    "bank" to citizen.bank + refund,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHouseLock(house: House): Result<Unit> {
        val path = "houses/${house.id}"
        return try {
            requireUserId()
            db.collection("houses").document(house.id).update(
                mapOf(
                    "locked" to !house.locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Vehicles (Citizen Garage Actions) ---

    suspend fun buyVehicle(citizen: Citizen, vehicle: Vehicle): Result<Unit> {
        val path = "owned_vehicles"
        return try {
            val uid = requireUserId()
            require(vehicle.inStock && vehicle.stockCount > 0L) { "Veículo sem estoque na concessionária." }
            require(citizen.bank >= vehicle.price) { "Saldo bancário insuficiente (${formatMoney(vehicle.price)})." }
            val ownedId = "ov_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val plate = "NV${(1000..9999).random()}"
            val batch = db.batch()
            batch.set(
                db.collection("owned_vehicles").document(ownedId),
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to citizen.displayName.take(48),
                    "vehicleId" to vehicle.id,
                    "name" to vehicle.name,
                    "brand" to vehicle.brand,
                    "category" to vehicle.category,
                    "topSpeedKmh" to vehicle.topSpeedKmh,
                    "purchasePrice" to vehicle.price,
                    "colorHex" to validHexColor(vehicle.colorHex),
                    "plate" to plate,
                    "parked" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("citizens").document(uid),
                mapOf(
                    "bank" to citizen.bank - vehicle.price,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun customizeOwnedVehicle(ownedId: String, plate: String, colorHex: String): Result<Unit> {
        val path = "owned_vehicles/$ownedId"
        return try {
            requireUserId()
            val cleanPlate = plate.trim().uppercase().take(10)
            require(cleanPlate.length >= 3) { "A placa precisa ter pelo menos 3 caracteres." }
            db.collection("owned_vehicles").document(ownedId).update(
                mapOf(
                    "plate" to cleanPlate,
                    "colorHex" to validHexColor(colorHex),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sellOwnedVehicle(citizen: Citizen, owned: OwnedVehicle): Result<Unit> {
        val path = "owned_vehicles/${owned.id}"
        return try {
            val uid = requireUserId()
            require(owned.ownerId == uid) { "Você não é dono deste veículo." }
            val refund = (owned.purchasePrice * 65L) / 100L
            val batch = db.batch()
            batch.delete(db.collection("owned_vehicles").document(owned.id))
            batch.update(
                db.collection("citizens").document(uid),
                mapOf(
                    "bank" to citizen.bank + refund,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- City Radio / Messages ---

    suspend fun sendCityMessage(
        senderName: String,
        faction: String,
        channel: MessageChannel,
        text: String,
        isAnnouncement: Boolean
    ): Result<Unit> {
        val path = "city_messages"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(280)
            require(clean.isNotEmpty()) { "Digite uma mensagem." }
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection(path).document(msgId).set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(40).ifBlank { "Cidadão" },
                    "faction" to faction,
                    "channel" to channel.name,
                    "text" to clean,
                    "announcement" to isAnnouncement,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADM TOTAL POWER ACTIONS ---

    private suspend fun writeAdminLog(action: String, target: String, details: String) {
        val uid = auth.currentUser?.uid ?: return
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("admin_logs").document(logId).set(
            mapOf(
                "adminId" to uid,
                "action" to action.take(48),
                "target" to target.take(64),
                "details" to details.take(240),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun seedInitialCity(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            CitySeedData.initialHouses.forEach { h ->
                batch.set(
                    db.collection("houses").document(h.id),
                    mapOf(
                        "name" to h.name,
                        "district" to h.district,
                        "tier" to h.tier,
                        "price" to h.price,
                        "garageSlots" to h.garageSlots,
                        "mapX" to h.mapX,
                        "mapY" to h.mapY,
                        "ownerId" to "",
                        "ownerName" to "",
                        "forSale" to true,
                        "locked" to false,
                        "description" to h.description,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            CitySeedData.initialVehicles.forEach { v ->
                batch.set(
                    db.collection("vehicles").document(v.id),
                    mapOf(
                        "name" to v.name,
                        "brand" to v.brand,
                        "category" to v.category,
                        "price" to v.price,
                        "topSpeedKmh" to v.topSpeedKmh,
                        "acceleration" to v.acceleration,
                        "colorHex" to v.colorHex,
                        "inStock" to true,
                        "stockCount" to v.stockCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            CitySeedData.initialJobs.forEach { j ->
                batch.set(
                    db.collection("jobs").document(j.id),
                    mapOf(
                        "title" to j.title,
                        "faction" to j.faction,
                        "salary" to j.salary,
                        "shiftBonus" to j.shiftBonus,
                        "hiringOpen" to true,
                        "description" to j.description,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAdminLog("CIDADE_INICIAL", "Nova State RP", "6 casas, 6 carros e 6 empregos criados.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_city")
            Result.failure(e)
        }
    }

    suspend fun adminSaveHouse(existingId: String?, house: House): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: "house_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "houses/$docId"
        return try {
            requireUserId()
            val cleanName = house.name.trim().take(48)
            val cleanDistrict = house.district.trim().take(40)
            require(cleanName.length >= 2) { "Nome da casa inválido." }
            require(cleanDistrict.length >= 2) { "Bairro inválido." }
            val ref = db.collection("houses").document(docId)
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "district" to cleanDistrict,
                        "tier" to house.tier,
                        "price" to house.price.coerceIn(0L, 500_000_000L),
                        "garageSlots" to house.garageSlots.coerceIn(0L, 20L),
                        "mapX" to house.mapX.coerceIn(0.05, 0.95),
                        "mapY" to house.mapY.coerceIn(0.05, 0.95),
                        "ownerId" to house.ownerId,
                        "ownerName" to house.ownerName.take(48),
                        "forSale" to house.forSale,
                        "locked" to house.locked,
                        "description" to house.description.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("CASA_CRIADA", cleanName, "Preço ${formatMoney(house.price)} • $cleanDistrict")
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "district" to cleanDistrict,
                        "tier" to house.tier,
                        "price" to house.price.coerceIn(0L, 500_000_000L),
                        "garageSlots" to house.garageSlots.coerceIn(0L, 20L),
                        "mapX" to house.mapX.coerceIn(0.05, 0.95),
                        "mapY" to house.mapY.coerceIn(0.05, 0.95),
                        "ownerId" to house.ownerId,
                        "ownerName" to house.ownerName.take(48),
                        "forSale" to house.forSale,
                        "locked" to house.locked,
                        "description" to house.description.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("CASA_EDITADA", cleanName, "Preço ${formatMoney(house.price)} • Venda: ${if (house.forSale) "Sim" else "Não"}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteHouse(house: House): Result<Unit> {
        val path = "houses/${house.id}"
        return try {
            requireUserId()
            db.collection("houses").document(house.id).delete().await()
            writeAdminLog("CASA_EXCLUIDA", house.name, "Removida do mapa pelo ADM.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveVehicle(existingId: String?, vehicle: Vehicle): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: "veh_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "vehicles/$docId"
        return try {
            requireUserId()
            val cleanName = vehicle.name.trim().take(40)
            val cleanBrand = vehicle.brand.trim().take(32)
            require(cleanName.length >= 2 && cleanBrand.length >= 2) { "Nome e marca obrigatórios." }
            val ref = db.collection("vehicles").document(docId)
            val safeColor = validHexColor(vehicle.colorHex)
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "brand" to cleanBrand,
                        "category" to vehicle.category,
                        "price" to vehicle.price.coerceIn(0L, 500_000_000L),
                        "topSpeedKmh" to vehicle.topSpeedKmh.coerceIn(40L, 550L),
                        "acceleration" to vehicle.acceleration.coerceIn(1.0, 20.0),
                        "colorHex" to safeColor,
                        "inStock" to vehicle.inStock,
                        "stockCount" to vehicle.stockCount.coerceIn(0L, 9999L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("CARRO_CRIADO", "$cleanBrand $cleanName", "Preço ${formatMoney(vehicle.price)} • ${vehicle.topSpeedKmh} km/h")
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "brand" to cleanBrand,
                        "category" to vehicle.category,
                        "price" to vehicle.price.coerceIn(0L, 500_000_000L),
                        "topSpeedKmh" to vehicle.topSpeedKmh.coerceIn(40L, 550L),
                        "acceleration" to vehicle.acceleration.coerceIn(1.0, 20.0),
                        "colorHex" to safeColor,
                        "inStock" to vehicle.inStock,
                        "stockCount" to vehicle.stockCount.coerceIn(0L, 9999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("CARRO_EDITADO", "$cleanBrand $cleanName", "Preço ${formatMoney(vehicle.price)} • ${vehicle.topSpeedKmh} km/h")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteVehicle(vehicle: Vehicle): Result<Unit> {
        val path = "vehicles/${vehicle.id}"
        return try {
            requireUserId()
            db.collection("vehicles").document(vehicle.id).delete().await()
            writeAdminLog("CARRO_EXCLUIDO", vehicle.name, "Removido da concessionária.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminGrantVehicleToCitizen(citizen: Citizen, vehicle: Vehicle): Result<Unit> {
        val ownedId = "ov_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "owned_vehicles/$ownedId"
        return try {
            requireUserId()
            db.collection("owned_vehicles").document(ownedId).set(
                mapOf(
                    "ownerId" to citizen.userId,
                    "ownerName" to citizen.displayName.take(48),
                    "vehicleId" to vehicle.id,
                    "name" to vehicle.name,
                    "brand" to vehicle.brand,
                    "category" to vehicle.category,
                    "topSpeedKmh" to vehicle.topSpeedKmh,
                    "purchasePrice" to vehicle.price,
                    "colorHex" to validHexColor(vehicle.colorHex),
                    "plate" to "ADM${(100..999).random()}",
                    "parked" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAdminLog("CARRO_ENTREGUE", citizen.displayName, "Recebeu ${vehicle.brand} ${vehicle.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminConfiscateVehicle(owned: OwnedVehicle): Result<Unit> {
        val path = "owned_vehicles/${owned.id}"
        return try {
            requireUserId()
            db.collection("owned_vehicles").document(owned.id).delete().await()
            writeAdminLog("CARRO_CONFISCADO", owned.ownerName, "${owned.name} (${owned.plate}) apreendido.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveJob(existingId: String?, job: Job): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: "job_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "jobs/$docId"
        return try {
            requireUserId()
            val cleanTitle = job.title.trim().take(48)
            require(cleanTitle.length >= 2) { "Nome do cargo inválido." }
            val ref = db.collection("jobs").document(docId)
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to cleanTitle,
                        "faction" to job.faction,
                        "salary" to job.salary.coerceIn(0L, 10_000_000L),
                        "shiftBonus" to job.shiftBonus.coerceIn(0L, 5_000_000L),
                        "hiringOpen" to job.hiringOpen,
                        "description" to job.description.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("EMPREGO_CRIADO", cleanTitle, "Salário ${formatMoney(job.salary)} + Bônus ${formatMoney(job.shiftBonus)}")
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "faction" to job.faction,
                        "salary" to job.salary.coerceIn(0L, 10_000_000L),
                        "shiftBonus" to job.shiftBonus.coerceIn(0L, 5_000_000L),
                        "hiringOpen" to job.hiringOpen,
                        "description" to job.description.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAdminLog("SALARIO_EDITADO", cleanTitle, "Novo salário ${formatMoney(job.salary)} + Bônus ${formatMoney(job.shiftBonus)}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteJob(job: Job): Result<Unit> {
        val path = "jobs/${job.id}"
        return try {
            requireUserId()
            db.collection("jobs").document(job.id).delete().await()
            writeAdminLog("EMPREGO_EXCLUIDO", job.title, "Cargo removido da prefeitura.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCitizen(
        target: Citizen,
        cash: Long,
        bank: Long,
        salaryOverride: Long,
        faction: String,
        jobTitle: String,
        wantedLevel: Long,
        frozen: Boolean,
        notes: String
    ): Result<Unit> {
        val path = "citizens/${target.userId}"
        return try {
            requireUserId()
            db.collection("citizens").document(target.userId).update(
                mapOf(
                    "cash" to cash.coerceIn(0L, 1_000_000_000L),
                    "bank" to bank.coerceIn(0L, 1_000_000_000L),
                    "salaryOverride" to salaryOverride.coerceIn(0L, 10_000_000L),
                    "faction" to faction,
                    "jobTitle" to jobTitle.trim().take(48).ifBlank { target.jobTitle },
                    "wantedLevel" to wantedLevel.coerceIn(0L, 5L),
                    "frozen" to frozen,
                    "notes" to notes.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAdminLog(
                "CIDADAO_EDITADO",
                target.displayName,
                "Banco ${formatMoney(bank)} • Sal. ${if (salaryOverride > 0) formatMoney(salaryOverride) else "padrão"}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPayAllSalaries(citizens: List<Citizen>, jobs: List<Job>): Result<Int> {
        return try {
            requireUserId()
            val jobsById = jobs.associateBy { it.id }
            val batch = db.batch()
            var count = 0
            citizens.filter { !it.frozen }.forEach { citizen ->
                val base = if (citizen.salaryOverride > 0L) citizen.salaryOverride
                else jobsById[citizen.jobId]?.salary ?: 2000L
                val bonus = jobsById[citizen.jobId]?.shiftBonus ?: 0L
                val total = base + bonus
                batch.update(
                    db.collection("citizens").document(citizen.userId),
                    mapOf(
                        "bank" to (citizen.bank + total).coerceAtMost(1_000_000_000L),
                        "lastPaydayAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            if (count > 0) {
                batch.commit().await()
                writeAdminLog("FOLHA_GERAL", "$count cidadãos", "Pagamento salarial geral executado pelo ADM.")
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "payday_all")
            Result.failure(e)
        }
    }

    private fun validHexColor(raw: String): String {
        val cleaned = raw.trim()
        return if (cleaned.matches(Regex("^#[0-9a-fA-F]{6}$"))) cleaned else "#00D4FF"
    }
}
