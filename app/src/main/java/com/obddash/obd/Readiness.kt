package com.obddash.obd

/** Um autoteste de emissões ("monitor de prontidão") e se foi concluído desde a última limpeza dos códigos. */
data class Monitor(val name: String, val complete: Boolean, val continuous: Boolean)

/**
 * Modo 01 PID 01, "status dos monitores desde a limpeza dos DTCs": luz de avaria do motor,
 * quantidade de códigos armazenados e monitores de prontidão verificados em uma inspeção de emissões.
 */
data class Readiness(
    val milOn: Boolean,
    val dtcCount: Int,
    /** Ignição por compressão (diesel): os bits dos monitores não contínuos representam testes diferentes. */
    val diesel: Boolean,
    /** Somente os monitores compatíveis com este veículo. */
    val monitors: List<Monitor>,
) {
    val incomplete: List<Monitor> get() = monitors.filterNot { it.complete }
    val completeCount: Int get() = monitors.count { it.complete }
    val allComplete: Boolean get() = monitors.isNotEmpty() && incomplete.isEmpty()

    companion object {
        private val CONTINUOUS = listOf("Falhas de combustão", "Sistema de combustível", "Componentes")

        /** Bits 0 a 7 dos bytes C (compatíveis) e D (incompletos). Null = bit reservado. */
        private val SPARK = listOf(
            "Catalisador", "Catalisador aquecido", "Sistema evaporativo", "Sistema de injeção de ar secundário",
            "Refrigerante do ar-condicionado", "Sensor de oxigênio", "Aquecedor do sensor de oxigênio", "Sistema EGR",
        )
        private val COMPRESSION = listOf(
            "Catalisador de NMHC", "Pós-tratamento de NOx / SCR", null, "Pressão de sobrealimentação",
            null, "Sensor de gases de escape", "Filtro de partículas", "Sistema EGR / VVT",
        )

        /**
         * Decodifica uma ou mais respostas do PID 01 (uma por central eletrônica que respondeu).
         * As respostas são combinadas: um monitor é considerado compatível se qualquer central o
         * oferecer, e incompleto se alguma central compatível ainda não o tiver concluído.
         * Retorna null se nenhuma resposta tiver os 4 bytes necessários.
         */
        fun parse(replies: List<IntArray>): Readiness? {
            val full = replies.filter { it.size >= 4 }
            if (full.isEmpty()) return null
            val milOn = full.any { it[0] and 0x80 != 0 }
            val dtcCount = full.sumOf { it[0] and 0x7F }
            val diesel = full.any { it[1] and 0x08 != 0 }

            val monitors = mutableListOf<Monitor>()
            // Byte B: bits 0–2 indicam suporte; bits 4–6 indicam testes incompletos.
            CONTINUOUS.forEachIndexed { bit, name ->
                val supporting = full.filter { it[1] and (1 shl bit) != 0 }
                if (supporting.isNotEmpty()) {
                    val complete = supporting.none { it[1] and (1 shl (bit + 4)) != 0 }
                    monitors += Monitor(name, complete, continuous = true)
                }
            }
            // Bytes C (suporte) e D (incompletos).
            (if (diesel) COMPRESSION else SPARK).forEachIndexed { bit, name ->
                if (name == null) return@forEachIndexed
                val supporting = full.filter { it[2] and (1 shl bit) != 0 }
                if (supporting.isNotEmpty()) {
                    val complete = supporting.none { it[3] and (1 shl bit) != 0 }
                    monitors += Monitor(name, complete, continuous = false)
                }
            }
            return Readiness(milOn, dtcCount, diesel, monitors)
        }

        /** Analisa uma string hexadecimal, como "81 07 65 04" (usada nos valores de demonstração/brutos). */
        fun parseHex(hex: String): Readiness? {
            val bytes = hex.trim().split(Regex("\\s+")).mapNotNull { it.toIntOrNull(16) }.toIntArray()
            return parse(listOf(bytes))
        }
    }
}
