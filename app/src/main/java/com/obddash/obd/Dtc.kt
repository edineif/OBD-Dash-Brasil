package com.obddash.obd

data class Dtc(val code: String) {
    val description: String get() = DtcParser.describe(code)
    val manufacturerSpecific: Boolean
        get() = code.length == 5 && if (code[0] == 'P') code[1] in "13" else code[1] in "12"
}

object DtcParser {

    private fun Char.isHex() = this in '0'..'9' || this in 'A'..'F'
    private val frameLine = Regex("^([0-9A-F]):(.*)$")

    /**
     * Parses a mode 03/07 reply. Handles:
     *  - non-CAN: one or more lines "43 AABB CCDD EEFF" (3 codes per line, padded with 0000)
     *  - CAN single frame: "43 NN AABB …" where NN is the code count
     *  - CAN multi-frame: "00A" / "0: 43 NN …" / "1: …"
     *  - several ECUs answering at once
     */
    fun parse(raw: String, responseMode: Int, isCan: Boolean): List<String> {
        val marker = "%02X".format(responseMode)
        val lines = raw.uppercase().split('\r', '\n').map { it.replace(" ", "").trim() }.filter { it.isNotEmpty() }

        val messages = mutableListOf<String>()
        var multi: StringBuilder? = null
        for (line in lines) {
            val frame = frameLine.find(line)
            when {
                frame != null -> {
                    val (index, data) = frame.destructured
                    if (index == "0") {
                        multi?.let { messages += it.toString() }
                        multi = StringBuilder(data)
                    } else {
                        multi?.append(data)
                    }
                }
                line.startsWith(marker) -> {
                    multi?.let { messages += it.toString() }
                    multi = null
                    messages += line
                }
                // anything else is a byte-count header, "NO DATA", "SEARCHING", etc.
            }
        }
        multi?.let { messages += it.toString() }

        val codes = linkedSetOf<String>()
        for (msg in messages) {
            if (!msg.startsWith(marker)) continue
            var hex = msg.substring(marker.length).takeWhile { it.isHex() }
            if (isCan) {
                val count = hex.take(2).toIntOrNull(16) ?: continue
                hex = hex.drop(2).take(count * 4)
            }
            hex.chunked(4).filter { it.length == 4 && it != "0000" }.forEach { codes += decode(it) }
        }
        return codes.toList()
    }

    /** "0133" -> "P0133", "C123" -> "U0123" etc. */
    fun decode(fourHex: String): String {
        val a = fourHex.substring(0, 2).toInt(16)
        val letter = "PCBU"[a shr 6]
        val digit = (a shr 4) and 0x3
        return "$letter$digit${fourHex[1]}${fourHex.substring(2)}"
    }

    fun describe(code: String): String {
        KNOWN[code]?.let { return it }
        if (code.length != 5) return "Código desconhecido"
        return when (code[0]) {
            'P' -> when (code[1]) {
                '0', '2' -> when (code[2]) {
                    '0', '1', '2' -> "Medição de combustível e ar"
                    '3' -> "Sistema de ignição ou falha de combustão"
                    '4' -> "Controles auxiliares de emissões"
                    '5' -> "Velocidade do veículo, controle de marcha lenta ou entradas auxiliares"
                    '6' -> "Módulo eletrônico ou circuito de saída"
                    '7', '8', '9' -> "Transmissão"
                    'A' -> "Propulsão híbrida"
                    else -> "Conjunto do motor e transmissão"
                }
                else -> "Código específico do fabricante (motor/transmissão)"
            }
            'C' -> "Chassi (ABS, direção, suspensão)"
            'B' -> "Carroceria (airbags, climatização, iluminação etc.)"
            else -> "Comunicação de rede ou entre módulos"
        }
    }

    private val KNOWN: Map<String, String> = buildMap {
        put("P0010", "Circuito do atuador de posição do comando de válvulas de admissão (banco 1)")
        put("P0011", "Sincronismo do comando de válvulas de admissão excessivamente avançado (banco 1)")
        put("P0016", "Correlação entre as posições do virabrequim e do comando de válvulas (banco 1)")
        put("P0030", "Circuito de controle do aquecedor do sensor de oxigênio (banco 1, sensor 1)")
        put("P0100", "Circuito do sensor de fluxo de massa de ar (MAF)")
        put("P0101", "Faixa de operação/desempenho do sensor de fluxo de massa de ar (MAF)")
        put("P0102", "Sinal baixo no circuito do sensor de fluxo de massa de ar (MAF)")
        put("P0103", "Sinal alto no circuito do sensor de fluxo de massa de ar (MAF)")
        put("P0106", "Faixa de operação/desempenho do sensor de pressão do coletor (MAP)")
        put("P0107", "Sinal baixo no circuito do sensor de pressão do coletor (MAP)")
        put("P0108", "Sinal alto no circuito do sensor de pressão do coletor (MAP)")
        put("P0110", "Circuito do sensor de temperatura do ar de admissão")
        put("P0112", "Sinal baixo no circuito do sensor de temperatura do ar de admissão")
        put("P0113", "Sinal alto no circuito do sensor de temperatura do ar de admissão")
        put("P0115", "Circuito do sensor de temperatura do líquido de arrefecimento do motor")
        put("P0116", "Faixa de operação/desempenho do sensor de temperatura do líquido de arrefecimento")
        put("P0117", "Sinal baixo no circuito do sensor de temperatura do líquido de arrefecimento")
        put("P0118", "Sinal alto no circuito do sensor de temperatura do líquido de arrefecimento")
        put("P0120", "Circuito do sensor de posição da borboleta do acelerador")
        put("P0121", "Faixa de operação/desempenho do sensor de posição da borboleta do acelerador")
        put("P0122", "Sinal baixo no circuito do sensor de posição da borboleta do acelerador")
        put("P0123", "Sinal alto no circuito do sensor de posição da borboleta do acelerador")
        put("P0125", "Temperatura do líquido de arrefecimento insuficiente para o controle de combustível em malha fechada")
        put("P0128", "Termostato: líquido de arrefecimento abaixo da temperatura de regulagem")
        put("P0130", "Circuito do sensor de oxigênio (banco 1, sensor 1)")
        put("P0131", "Tensão baixa no circuito do sensor de oxigênio (banco 1, sensor 1)")
        put("P0132", "Tensão alta no circuito do sensor de oxigênio (banco 1, sensor 1)")
        put("P0133", "Resposta lenta do sensor de oxigênio (banco 1, sensor 1)")
        put("P0134", "Sem atividade do sensor de oxigênio (banco 1, sensor 1)")
        put("P0135", "Circuito do aquecedor do sensor de oxigênio (banco 1, sensor 1)")
        put("P0136", "Circuito do sensor de oxigênio (banco 1, sensor 2)")
        put("P0137", "Tensão baixa no circuito do sensor de oxigênio (banco 1, sensor 2)")
        put("P0138", "Tensão alta no circuito do sensor de oxigênio (banco 1, sensor 2)")
        put("P0141", "Circuito do aquecedor do sensor de oxigênio (banco 1, sensor 2)")
        put("P0155", "Circuito do aquecedor do sensor de oxigênio (banco 2, sensor 1)")
        put("P0171", "Mistura ar/combustível muito pobre (banco 1)")
        put("P0172", "Mistura ar/combustível muito rica (banco 1)")
        put("P0174", "Mistura ar/combustível muito pobre (banco 2)")
        put("P0175", "Mistura ar/combustível muito rica (banco 2)")
        put("P0200", "Circuito dos injetores")
        for (c in 1..8) put("P020$c", "Circuito do injetor do cilindro $c")
        put("P0217", "Superaquecimento do motor")
        put("P0230", "Circuito primário da bomba de combustível")
        put("P0234", "Pressão excessiva do turbocompressor/supercompressor")
        put("P0299", "Pressão insuficiente do turbocompressor/supercompressor")
        put("P0300", "Falhas de combustão aleatórias ou em vários cilindros")
        for (c in 1..8) put("P030$c", "Falha de combustão detectada no cilindro $c")
        put("P0325", "Circuito do sensor de detonação 1 (banco 1)")
        put("P0327", "Sinal baixo no circuito do sensor de detonação 1 (banco 1)")
        put("P0335", "Circuito do sensor de posição do virabrequim A")
        put("P0340", "Circuito do sensor de posição do comando de válvulas A (banco 1)")
        for ((i, c) in "ABCDEFGH".withIndex()) put("P035${i + 1}", "Circuito primário/secundário da bobina de ignição $c")
        put("P0400", "Falha no fluxo da recirculação dos gases de escape (EGR)")
        put("P0401", "Fluxo insuficiente da recirculação dos gases de escape (EGR)")
        put("P0402", "Fluxo excessivo da recirculação dos gases de escape (EGR)")
        put("P0411", "Injeção de ar secundário: fluxo incorreto")
        put("P0420", "Eficiência do catalisador abaixo do limite (banco 1)")
        put("P0430", "Eficiência do catalisador abaixo do limite (banco 2)")
        put("P0440", "Falha no sistema de controle de emissões evaporativas")
        put("P0441", "Sistema EVAP: fluxo incorreto de purga")
        put("P0442", "Sistema EVAP: pequeno vazamento detectado")
        put("P0443", "Circuito da válvula de controle de purga do sistema EVAP")
        put("P0446", "Circuito de controle da ventilação do sistema EVAP")
        put("P0449", "Circuito da válvula/solenoide de ventilação do sistema EVAP")
        put("P0455", "Sistema EVAP: grande vazamento detectado (verifique a tampa do tanque)")
        put("P0456", "Sistema EVAP: vazamento muito pequeno detectado")
        put("P0500", "Sensor de velocidade do veículo A")
        put("P0505", "Sistema de controle de ar da marcha lenta")
        put("P0506", "Rotação de marcha lenta abaixo do esperado")
        put("P0507", "Rotação de marcha lenta acima do esperado")
        put("P0562", "Tensão do sistema baixa")
        put("P0563", "Tensão do sistema alta")
        put("P0600", "Link de comunicação serial")
        put("P0601", "Erro na soma de verificação da memória do módulo de controle")
        put("P0606", "Falha no processador do módulo de controle")
        put("P0700", "Sistema de controle da transmissão (verifique os códigos do módulo da transmissão)")
        put("P0705", "Circuito do sensor de posição da transmissão")
        put("P0715", "Circuito do sensor de velocidade de entrada/turbina da transmissão")
        put("P0720", "Circuito do sensor de velocidade de saída da transmissão")
        put("P0730", "Relação de marchas incorreta")
        put("P0740", "Circuito da embreagem do conversor de torque")
        put("P0750", "Solenoide de mudança de marchas A")
        put("U0100", "Perda de comunicação com o módulo de controle do motor")
        put("U0101", "Perda de comunicação com o módulo de controle da transmissão")
        put("U0121", "Perda de comunicação com o módulo do ABS")
        put("U0140", "Perda de comunicação com o módulo de controle da carroceria")
    }
}
