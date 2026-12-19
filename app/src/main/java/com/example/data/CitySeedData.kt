package com.example.data

object CitySeedData {
    data class SeedHouse(
        val id: String,
        val name: String,
        val district: String,
        val tier: String,
        val price: Long,
        val garageSlots: Long,
        val mapX: Double,
        val mapY: Double,
        val description: String
    )

    data class SeedVehicle(
        val id: String,
        val name: String,
        val brand: String,
        val category: String,
        val price: Long,
        val topSpeedKmh: Long,
        val acceleration: Double,
        val colorHex: String,
        val stockCount: Long
    )

    data class SeedJob(
        val id: String,
        val title: String,
        val faction: String,
        val salary: Long,
        val shiftBonus: Long,
        val description: String
    )

    val initialHouses = listOf(
        SeedHouse("house_praia_01", "Bangalô Brisa Azul", "Praia do Sol", "POPULAR", 45000L, 1L, 0.20, 0.72, "Perto da orla com varanda e vaga coberta."),
        SeedHouse("house_centro_02", "Loft Avenida Neon", "Centro Financeiro", "MEDIA", 135000L, 2L, 0.48, 0.48, "Apartamento moderno no coração da cidade."),
        SeedHouse("house_porto_03", "Galpão & Casa Porto", "Porto Sul", "MEDIA", 98000L, 3L, 0.78, 0.78, "Ótimo para guardar carros e projetos de facção."),
        SeedHouse("house_jardim_04", "Villa Jardim Imperial", "Jardim Imperial", "LUXO", 320000L, 4L, 0.30, 0.32, "Condomínio fechado com segurança reforçada."),
        SeedHouse("house_hills_05", "Mansão Sol Nascente", "Vinewood Hills", "MANSAO", 890000L, 6L, 0.74, 0.20, "Piscina infinita, heliponto e vista panorâmica."),
        SeedHouse("house_mirante_06", "Cobertura Sky Tower", "Distrito Alto", "LUXO", 540000L, 4L, 0.56, 0.28, "Triplex espelhado com elevador privativo.")
    )

    val initialVehicles = listOf(
        SeedVehicle("veh_pulse", "Pulse Street 1.6", "Nova Motors", "POPULAR", 18000L, 185L, 9.2, "#38BDF8", 25L),
        SeedVehicle("veh_shadow_r1", "Shadow R1 1000cc", "Kuro Bike", "MOTO", 42000L, 295L, 3.1, "#FF4D6A", 12L),
        SeedVehicle("veh_titan_suv", "Titan 4x4 Blindado", "Valiant", "SUV", 165000L, 235L, 5.4, "#9AA8C1", 8L),
        SeedVehicle("veh_interceptor", "Viatura Interceptor V8", "Nova Police", "POLICIA", 210000L, 290L, 3.8, "#3B82F6", 10L),
        SeedVehicle("veh_veloce_gtr", "Veloce GT-R Twin Turbo", "Kuro", "ESPORTIVO", 340000L, 325L, 2.9, "#00D4FF", 6L),
        SeedVehicle("veh_aurelia_v12", "Aurelia Apex V12", "Aurelia", "SUPERCARRO", 780000L, 385L, 2.3, "#F5B942", 3L)
    )

    val initialJobs = listOf(
        SeedJob("job_driver", "Motorista Executivo", "CIVIL", 2200L, 600L, "Corridas VIP entre os bairros de Nova State."),
        SeedJob("job_mechanic", "Mecânico Chefe", "CIVIL", 2900L, 800L, "Tuning, reparos e atendimento na oficina central."),
        SeedJob("job_police", "Polícia Militar", "POLICIA", 4500L, 1400L, "Patrulha ostensiva, blitz e perseguições."),
        SeedJob("job_medic", "Médico / SAMU", "PARAMEDICO", 4200L, 1100L, "Resgates rápidos e atendimento de emergência."),
        SeedJob("job_gang", "Correio da Facção", "GANGUE", 5200L, 1800L, "Rotas noturnas de alto risco no Porto Sul."),
        SeedJob("job_judge", "Juiz da Cidade", "POLICIA", 7500L, 2000L, "Audiências, mandados e leis do distrito.")
    )
}
