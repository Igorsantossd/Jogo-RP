package com.example.ui.world

import androidx.compose.ui.graphics.Color
import com.example.data.House
import com.example.ui.theme.AdminGold
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PoliceBlue
import kotlin.math.atan2
import kotlin.math.hypot

object WorldConfig {
    const val WORLD_SIZE = 2800f
    const val INTERACT_RADIUS = 135f
    val ROAD_POSITIONS = listOf(560f, 1120f, 1680f, 2240f)
    const val ROAD_WIDTH = 148f
}

enum class LandmarkAction {
    POLICE_JOBS,
    BANK_JOBS,
    DEALERSHIP,
    ADMIN_CITY,
    BEACH_CHILL
}

data class WorldLandmark(
    val id: String,
    val label: String,
    val shortCode: String,
    val actionLabel: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val action: LandmarkAction
)

data class CityBuilding(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val color: Color,
    val roofColor: Color,
    val hasHelipad: Boolean = false
)

data class NpcCar(
    val id: Int,
    var x: Float,
    var y: Float,
    val horizontal: Boolean,
    val speed: Float,
    val direction: Float, // +1f or -1f
    val color: Color
)

sealed interface NearbyTarget {
    data class HouseTarget(val house: House) : NearbyTarget
    data class LandmarkTarget(val landmark: WorldLandmark) : NearbyTarget
}

object OpenWorldData {
    val landmarks = listOf(
        WorldLandmark(
            id = "lm_dp",
            label = "Delegacia (DP)",
            shortCode = "DP",
            actionLabel = "Entrar na DP • Cargos",
            x = 920f,
            y = 1420f,
            width = 180f,
            height = 140f,
            color = PoliceBlue,
            action = LandmarkAction.POLICE_JOBS
        ),
        WorldLandmark(
            id = "lm_bank",
            label = "Nova Bank",
            shortCode = "BANCO",
            actionLabel = "Abrir Banco & Salário",
            x = 1400f,
            y = 1400f,
            width = 190f,
            height = 150f,
            color = EmeraldCash,
            action = LandmarkAction.BANK_JOBS
        ),
        WorldLandmark(
            id = "lm_dealer",
            label = "Concessionária",
            shortCode = "LOJA",
            actionLabel = "Ver Carros à Venda",
            x = 1960f,
            y = 1920f,
            width = 210f,
            height = 150f,
            color = AdminGold,
            action = LandmarkAction.DEALERSHIP
        ),
        WorldLandmark(
            id = "lm_adm",
            label = "Prefeitura / ADM",
            shortCode = "ADM",
            actionLabel = "Abrir Painel ADM",
            x = 1400f,
            y = 840f,
            width = 220f,
            height = 160f,
            color = AdminGold,
            action = LandmarkAction.ADMIN_CITY
        ),
        WorldLandmark(
            id = "lm_beach",
            label = "Píer Praia do Sol",
            shortCode = "PRAIA",
            actionLabel = "Curtir Orla",
            x = 340f,
            y = 1960f,
            width = 170f,
            height = 110f,
            color = NeonCyan,
            action = LandmarkAction.BEACH_CHILL
        )
    )

    val buildings = listOf(
        // Financial Center towers
        CityBuilding(700f, 700f, 200f, 180f, Color(0xFF1A2538), Color(0xFF24334D)),
        CityBuilding(950f, 720f, 100f, 160f, Color(0xFF1E2A40), Color(0xFF2B3C59)),
        CityBuilding(1240f, 1240f, 95f, 160f, Color(0xFF1D2940), Color(0xFF2B3B5A), hasHelipad = true),
        CityBuilding(1800f, 700f, 200f, 160f, Color(0xFF182436), Color(0xFF24344D), hasHelipad = true),
        CityBuilding(1820f, 1240f, 190f, 170f, Color(0xFF1B273B), Color(0xFF263752)),
        CityBuilding(2050f, 1240f, 120f, 180f, Color(0xFF172133), Color(0xFF22314A)),
        CityBuilding(700f, 1800f, 180f, 150f, Color(0xFF1A2438), Color(0xFF263650)),
        CityBuilding(1250f, 1820f, 190f, 170f, Color(0xFF19243A), Color(0xFF24344E)),
        CityBuilding(1240f, 2380f, 210f, 160f, Color(0xFF1B263B), Color(0xFF263652)),
        CityBuilding(1800f, 2380f, 220f, 150f, Color(0xFF1A2537), Color(0xFF25354F))
    )

    val trees = listOf(
        // Vinewood Hills park
        Pair(1820f, 260f), Pair(1960f, 310f), Pair(2100f, 240f), Pair(2280f, 340f), Pair(2440f, 280f),
        Pair(2520f, 410f), Pair(2360f, 470f), Pair(1760f, 430f),
        // West park
        Pair(260f, 300f), Pair(390f, 260f), Pair(470f, 390f), Pair(300f, 430f),
        // Palms along the beach
        Pair(420f, 1520f), Pair(420f, 1740f), Pair(420f, 2160f), Pair(420f, 2380f),
        // Street medians
        Pair(1400f, 420f), Pair(1560f, 420f), Pair(1000f, 2000f), Pair(1560f, 2000f)
    )

    fun initialTraffic(): List<NpcCar> = listOf(
        NpcCar(1, 300f, 525f, true, 125f, 1f, Color(0xFF38BDF8)),
        NpcCar(2, 2300f, 595f, true, 145f, -1f, Color(0xFFF43F5E)),
        NpcCar(3, 800f, 1085f, true, 115f, 1f, Color(0xFF9AA8C1)),
        NpcCar(4, 1900f, 1155f, true, 160f, -1f, Color(0xFFF5B942)),
        NpcCar(5, 500f, 1645f, true, 130f, 1f, Color(0xFF34D399)),
        NpcCar(6, 1700f, 2205f, true, 110f, 1f, Color(0xFFE2E8F0)),
        NpcCar(7, 595f, 900f, false, 135f, 1f, Color(0xFF60A5FA)),
        NpcCar(8, 1155f, 2100f, false, 140f, -1f, Color(0xFFFB7185)),
        NpcCar(9, 1715f, 1400f, false, 155f, 1f, Color(0xFFFBBF24)),
        NpcCar(10, 2205f, 400f, false, 120f, 1f, Color(0xFF94A3B8))
    )

    fun updateTraffic(cars: List<NpcCar>, dt: Float) {
        for (car in cars) {
            if (car.horizontal) {
                car.x += car.speed * car.direction * dt
                if (car.direction > 0 && car.x > WorldConfig.WORLD_SIZE + 80f) car.x = -80f
                if (car.direction < 0 && car.x < -80f) car.x = WorldConfig.WORLD_SIZE + 80f
            } else {
                car.y += car.speed * car.direction * dt
                if (car.direction > 0 && car.y > WorldConfig.WORLD_SIZE + 80f) car.y = -80f
                if (car.direction < 0 && car.y < -80f) car.y = WorldConfig.WORLD_SIZE + 80f
            }
        }
    }

    fun findNearestTarget(
        playerX: Float,
        playerY: Float,
        houses: List<House>
    ): NearbyTarget? {
        var bestDist = WorldConfig.INTERACT_RADIUS
        var best: NearbyTarget? = null

        for (house in houses) {
            val hx = house.mapX.toFloat() * WorldConfig.WORLD_SIZE
            val hy = house.mapY.toFloat() * WorldConfig.WORLD_SIZE
            val d = hypot(playerX - hx, playerY - hy)
            if (d < bestDist) {
                bestDist = d
                best = NearbyTarget.HouseTarget(house)
            }
        }

        for (lm in landmarks) {
            val d = hypot(playerX - lm.x, playerY - lm.y)
            if (d < bestDist + 35f) {
                bestDist = d
                best = NearbyTarget.LandmarkTarget(lm)
            }
        }
        return best
    }

    fun headingDegrees(dx: Float, dy: Float): Float =
        Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
}
