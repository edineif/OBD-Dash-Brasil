package com.obddash.obd

/**
 * Mode 01 PIDs the app can decode. Values are decoded into metric units;
 * the UI converts to imperial if requested.
 *
 * Polling priority: [fast] PIDs every cycle, [dashboard] PIDs next (they have tiles
 * and running graphs), everything else round-robins in the background for the Sensors tab.
 */
enum class Pid(
    val code: Int,
    val label: String,
    val unit: String,
    val min: Float,
    val max: Float,
    val bytes: Int,
    val decimals: Int,
    val decode: (IntArray) -> Float,
    val fast: Boolean = false,
    val dashboard: Boolean = false,
) {
    // --- Dashboard ---------------------------------------------------------------
    RPM(0x0C, "RPM", "rpm", 0f, 8000f, 2, 0, { (it[0] * 256 + it[1]) / 4f }, fast = true, dashboard = true),
    SPEED(0x0D, "Velocidade", "km/h", 0f, 240f, 1, 0, { it[0].toFloat() }, fast = true, dashboard = true),
    THROTTLE(0x11, "Acelerador", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }, fast = true, dashboard = true),
    LOAD(0x04, "Carga do motor", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }, dashboard = true),
    COOLANT(0x05, "Líquido de arrefecimento", "°C", -40f, 130f, 1, 0, { it[0] - 40f }, dashboard = true),
    INTAKE_TEMP(0x0F, "Ar de admissão", "°C", -40f, 80f, 1, 0, { it[0] - 40f }, dashboard = true),
    MAP(0x0B, "Pressão do coletor de admissão", "kPa", 0f, 255f, 1, 0, { it[0].toFloat() }, dashboard = true),
    MAF(0x10, "Fluxo de ar", "g/s", 0f, 200f, 2, 1, { (it[0] * 256 + it[1]) / 100f }, dashboard = true),
    TIMING(0x0E, "Avanço de ignição", "°", -20f, 50f, 1, 1, { it[0] / 2f - 64f }, dashboard = true),
    FUEL_LEVEL(0x2F, "Nível de combustível", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }, dashboard = true),

    // --- Fuel system -------------------------------------------------------------
    STFT_B1(0x06, "Correção de combustível de curto prazo (banco 1)", "%", -100f, 100f, 1, 1, { it[0] / 1.28f - 100f }),
    LTFT_B1(0x07, "Correção de combustível de longo prazo (banco 1)", "%", -100f, 100f, 1, 1, { it[0] / 1.28f - 100f }),
    STFT_B2(0x08, "Correção de combustível de curto prazo (banco 2)", "%", -100f, 100f, 1, 1, { it[0] / 1.28f - 100f }),
    LTFT_B2(0x09, "Correção de combustível de longo prazo (banco 2)", "%", -100f, 100f, 1, 1, { it[0] / 1.28f - 100f }),
    FUEL_PRESSURE(0x0A, "Pressão do combustível", "kPa", 0f, 765f, 1, 0, { it[0] * 3f }),
    FUEL_RAIL_REL(0x22, "Pressão do rail de combustível (em relação ao coletor)", "kPa", 0f, 5178f, 2, 1, { (it[0] * 256 + it[1]) * 0.079f }),
    FUEL_RAIL_GAUGE(0x23, "Pressão manométrica do rail de combustível", "kPa", 0f, 655350f, 2, 0, { (it[0] * 256 + it[1]) * 10f }),
    FUEL_RAIL_ABS(0x59, "Pressão absoluta do rail de combustível", "kPa", 0f, 655350f, 2, 0, { (it[0] * 256 + it[1]) * 10f }),
    ETHANOL(0x52, "Teor de etanol no combustível", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    INJECTION_TIMING(0x5D, "Tempo de injeção de combustível", "°", -210f, 302f, 2, 1, { (it[0] * 256 + it[1]) / 128f - 210f }),
    FUEL_RATE(0x5E, "Consumo de combustível do motor", "L/h", 0f, 3277f, 2, 2, { (it[0] * 256 + it[1]) / 20f }),
    COMMANDED_LAMBDA(0x44, "Relação ar-combustível solicitada", "λ", 0f, 2f, 2, 3, { (it[0] * 256 + it[1]) * 2f / 65536f }),

    // --- Oxygen sensors ----------------------------------------------------------
    O2_1(0x14, "Tensão do sensor de O2 1", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_2(0x15, "Tensão do sensor de O2 2", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_3(0x16, "Tensão do sensor de O2 3", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_4(0x17, "Tensão do sensor de O2 4", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_5(0x18, "Tensão do sensor de O2 5", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_6(0x19, "Tensão do sensor de O2 6", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_7(0x1A, "Tensão do sensor de O2 7", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),
    O2_8(0x1B, "Tensão do sensor de O2 8", "V", 0f, 1.275f, 1, 3, { it[0] / 200f }),

    // --- Air, throttle & pedal ---------------------------------------------------
    BAROMETRIC(0x33, "Pressão barométrica", "kPa", 0f, 255f, 1, 0, { it[0].toFloat() }),
    AMBIENT_TEMP(0x46, "Temperatura do ar ambiente", "°C", -40f, 215f, 1, 0, { it[0] - 40f }),
    ABSOLUTE_LOAD(0x43, "Carga absoluta", "%", 0f, 25700f, 2, 0, { (it[0] * 256 + it[1]) * 100f / 255f }),
    RELATIVE_THROTTLE(0x45, "Posição relativa do acelerador", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    THROTTLE_B(0x47, "Posição absoluta do acelerador B", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    THROTTLE_C(0x48, "Posição absoluta do acelerador C", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    PEDAL_D(0x49, "Posição do pedal do acelerador D", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    PEDAL_E(0x4A, "Posição do pedal do acelerador E", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    PEDAL_F(0x4B, "Posição do pedal do acelerador F", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    COMMANDED_THROTTLE(0x4C, "Atuador do acelerador solicitado", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    RELATIVE_PEDAL(0x5A, "Posição relativa do pedal do acelerador", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),

    // --- Emissions ---------------------------------------------------------------
    COMMANDED_EGR(0x2C, "EGR solicitada", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    EGR_ERROR(0x2D, "Erro da EGR", "%", -100f, 100f, 1, 1, { it[0] / 1.28f - 100f }),
    EVAP_PURGE(0x2E, "Purga do sistema de evaporação solicitada", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    CAT_TEMP_B1S1(0x3C, "Temperatura do catalisador (banco 1, sensor 1)", "°C", -40f, 6514f, 2, 0, { (it[0] * 256 + it[1]) / 10f - 40f }),
    CAT_TEMP_B2S1(0x3D, "Temperatura do catalisador (banco 2, sensor 1)", "°C", -40f, 6514f, 2, 0, { (it[0] * 256 + it[1]) / 10f - 40f }),
    CAT_TEMP_B1S2(0x3E, "Temperatura do catalisador (banco 1, sensor 2)", "°C", -40f, 6514f, 2, 0, { (it[0] * 256 + it[1]) / 10f - 40f }),
    CAT_TEMP_B2S2(0x3F, "Temperatura do catalisador (banco 2, sensor 2)", "°C", -40f, 6514f, 2, 0, { (it[0] * 256 + it[1]) / 10f - 40f }),

    // --- Engine ------------------------------------------------------------------
    OIL_TEMP(0x5C, "Temperatura do óleo do motor", "°C", -40f, 210f, 1, 0, { it[0] - 40f }),
    CONTROL_VOLTAGE(0x42, "Tensão do módulo de controle", "V", 0f, 65.5f, 2, 2, { (it[0] * 256 + it[1]) / 1000f }),
    HYBRID_BATTERY(0x5B, "Carga restante da bateria híbrida", "%", 0f, 100f, 1, 0, { it[0] * 100f / 255f }),
    DEMAND_TORQUE(0x61, "Torque solicitado pelo motorista", "%", -125f, 130f, 1, 0, { it[0] - 125f }),
    ACTUAL_TORQUE(0x62, "Torque real do motor", "%", -125f, 130f, 1, 0, { it[0] - 125f }),
    REFERENCE_TORQUE(0x63, "Torque de referência do motor", "Nm", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() }),

    // --- Counters ----------------------------------------------------------------
    RUN_TIME(0x1F, "Tempo de funcionamento desde a partida do motor", "s", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() }),
    DISTANCE_MIL_ON(0x21, "Distância percorrida com a luz da injeção acesa", "km", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() }),
    WARMUPS_SINCE_CLEAR(0x30, "Ciclos de aquecimento desde a limpeza dos códigos", "", 0f, 255f, 1, 0, { it[0].toFloat() }),
    DISTANCE_SINCE_CLEAR(0x31, "Distância percorrida desde a limpeza dos códigos", "km", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() }),
    TIME_MIL_ON(0x4D, "Tempo de funcionamento com a luz da injeção acesa", "min", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() }),
    TIME_SINCE_CLEAR(0x4E, "Tempo desde a limpeza dos códigos", "min", 0f, 65535f, 2, 0, { (it[0] * 256 + it[1]).toFloat() });

    val command: String get() = "01%02X".format(code)

    companion object {
        val byCode: Map<Int, Pid> = entries.associateBy { it.code }

        /** Names for supported PIDs that aren't numeric sensors; shown as raw bytes. */
        val rawNames: Map<Int, String> = mapOf(
            0x01 to "Status dos monitores desde a limpeza dos códigos",
            0x02 to "Código de falha do quadro congelado (Freeze Frame)",
            0x03 to "Status do sistema de combustível",
            0x12 to "Status do sistema secundário de ar solicitado",
            0x13 to "Sensores de O2 disponíveis",
            0x1C to "Padrão OBD",
            0x1D to "Sensores de O2 disponíveis (4 bancos)",
            0x1E to "Status da entrada auxiliar",
            0x41 to "Status dos monitores neste ciclo de condução",
            0x4F to "Valores máximos (relação, tensão, corrente e pressão do coletor)",
            0x50 to "Taxa máxima de fluxo de ar",
            0x51 to "Tipo de combustível",
            0x5F to "Requisitos de emissões",
        )

        /** "Supported PIDs" bitmask requests (0x00, 0x20, 0x40…) aren't sensors. */
        fun isBitmask(code: Int) = code % 0x20 == 0
    }
}
