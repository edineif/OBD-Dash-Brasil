package com.obddash.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obddash.ConnState
import com.obddash.UiState
import com.obddash.obd.Dtc
import com.obddash.obd.Monitor
import com.obddash.obd.Readiness

@Composable
fun CodesScreen(s: UiState, onRead: () -> Unit, onClear: () -> Unit) {
    val c = s.codes
    val connected = s.conn == ConnState.Connected
    var confirmClear by remember { mutableStateOf(false) }

    // Read automatically the first time the tab is opened while connected.
    LaunchedEffect(connected) {
        if (connected && !c.read && !c.loading) onRead()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!connected) {
                DashCard {
                    Text("Códigos de falha", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Conecte o adaptador na aba Ao vivo (ou inicie o modo de demonstração) para ler e apagar os códigos de falha.",
                        color = DashColors.Muted,
                    )
                }
            } else {
                StatusCard(
                    milOn = c.milOn, storedCount = c.storedCount, read = c.read, loading = c.loading,
                    onRead = onRead, onClear = { confirmClear = true },
                )

                if (c.loading) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Lendo dados do veículo…", color = DashColors.Muted)
                    }
                }
                c.error?.let { DashCard(accent = DashColors.Red) { Text(it) } }
                c.info?.let { DashCard(accent = DashColors.Green) { Text(it) } }

                if (c.read && !c.loading) {
                    if (c.stored.isEmpty() && c.pending.isEmpty()) {
                        DashCard(accent = DashColors.Green) {
                            Text("Nenhum código de falha", fontWeight = FontWeight.SemiBold, color = DashColors.Green)
                            Text("O veículo não está informando falhas confirmadas ou pendentes.")
                        }
                    } else {
                        CodeSection("Confirmados", "Falhas confirmadas. Elas podem acender a luz de anomalia do motor.", c.stored)
                        CodeSection("Pendentes", "Falhas detectadas, mas que ainda não foram confirmadas.", c.pending)
                    }
                    c.readiness?.takeIf { it.monitors.isNotEmpty() }?.let { ReadinessCard(it) }
                }
            }

            Text(
                "As descrições seguem os significados genéricos da SAE. Códigos específicos do fabricante (por exemplo, P1xxx) " +
                    "podem ter significados diferentes conforme a marca. Consulte a documentação específica do seu veículo.",
                color = DashColors.Muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Apagar códigos de falha?") },
            text = {
                Text(
                    "Isso pode apagar a luz de anomalia do motor e reiniciar os monitores de prontidão de emissões. " +
                        "Isso não corrige o problema. O veículo pode precisar de vários trajetos antes de " +
                        "estar pronto para uma inspeção de emissões. O procedimento deve ser feito com o motor desligado e a ignição ligada."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClear() }) { Text("Apagar códigos", color = DashColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun StatusCard(
    milOn: Boolean?,
    storedCount: Int?,
    read: Boolean,
    loading: Boolean,
    onRead: () -> Unit,
    onClear: () -> Unit,
) {
    DashCard(accent = if (milOn == true) DashColors.Amber else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("LUZ DE ANOMALIA DO MOTOR", color = DashColors.Muted, style = MaterialTheme.typography.labelSmall)
                Text(
                    when (milOn) { true -> "ON"; false -> "OFF"; null -> "—" },
                    fontSize = 36.sp,
                    fontFamily = DashFonts.Display,
                    fontWeight = FontWeight.Bold,
                    color = when (milOn) { true -> DashColors.Amber; false -> DashColors.Green; null -> DashColors.Text },
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("CÓDIGOS CONFIRMADOS", color = DashColors.Muted, style = MaterialTheme.typography.labelSmall)
                Text(
                    storedCount?.toString() ?: "—",
                    fontSize = 36.sp,
                    fontFamily = DashFonts.Display,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton(
                if (read) "Ler novamente" else "Ler códigos", onRead, Modifier.weight(1f), enabled = !loading,
            )
            GhostButton(
                "Apagar códigos",
                onClick = { if (!loading && read) onClear() },
                modifier = Modifier.weight(1f),
                color = if (!loading && read) DashColors.Red else DashColors.Muted,
            )
        }
    }
}

@Composable
private fun ReadinessCard(r: Readiness) {
    val notReady = r.incomplete.size
    DashCard(accent = if (r.allComplete) DashColors.Green else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PRONTIDÃO DO SISTEMA DE EMISSÕES", color = DashColors.Muted, style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${r.completeCount} / ${r.monitors.size}",
                        fontSize = 36.sp,
                        fontFamily = DashFonts.Display,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("concluídos", color = DashColors.Muted, modifier = Modifier.padding(bottom = 8.dp))
                }
            }
            if (r.allComplete) Pill("Todos concluídos", DashColors.Green)
            else Pill("$notReady pendentes", DashColors.Amber)
        }
        Column {
            r.monitors.forEachIndexed { i, m ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(DashColors.Border))
                MonitorRow(m)
            }
        }
        Text(
            "Estes são os autotestes do sistema de emissões do veículo${if (r.diesel) " (conjunto diesel)" else ""}. " +
                "Apagar os códigos ou desconectar a bateria reinicia esses testes. Eles serão concluídos novamente após alguns dias " +
                "de condução normal. As regras de inspeção variam conforme a região; algumas permitem um ou dois monitores incompletos.",
            color = DashColors.Muted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MonitorRow(m: Monitor) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (m.complete) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DashColors.Green, modifier = Modifier.size(20.dp))
        } else {
            Box(Modifier.size(20.dp).padding(2.dp).border(2.dp, DashColors.Amber, CircleShape))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name)
            if (m.continuous) Text("Funciona continuamente", color = DashColors.Muted, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            if (m.complete) "Concluído" else "Não concluído",
            color = if (m.complete) DashColors.Green else DashColors.Amber,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun CodeSection(title: String, subtitle: String, codes: List<Dtc>) {
    if (codes.isEmpty()) return
    Column(Modifier.padding(top = 4.dp)) {
        Text("$title (${codes.size})", style = MaterialTheme.typography.titleMedium)
        Text(subtitle, color = DashColors.Muted, style = MaterialTheme.typography.bodySmall)
    }
    codes.forEach { DtcRow(it) }
}

@Composable
private fun DtcRow(d: Dtc) {
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                d.code,
                fontFamily = DashFonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                style = androidx.compose.ui.text.TextStyle(brush = DashBrushes.Accent),
                modifier = Modifier.width(84.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(d.description)
                if (d.manufacturerSpecific) Pill("Específico do fabricante", DashColors.Muted)
            }
        }
    }
}
