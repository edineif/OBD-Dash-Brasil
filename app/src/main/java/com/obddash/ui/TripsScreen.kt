package com.obddash.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obddash.Profile
import com.obddash.UiState
import com.obddash.trips.Trip
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun TripsScreen(s: UiState, logFile: (Long) -> File, onShare: (Trip) -> Unit, onDelete: (Long) -> Unit) {
    var pendingDelete by remember { mutableStateOf<Trip?>(null) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val open = openId?.let { id -> s.trips.firstOrNull { it.id == id } }
    val itemModifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()

    // One card per trip; shared by the recent list and the full list.
    fun LazyListScope.tripItems(trips: List<Trip>) {
        items(trips, key = { it.id }) { trip ->
            val recording = trip.id == s.recordingTripId
            Box(itemModifier) {
                TripCard(
                    trip = trip,
                    imperial = s.imperial,
                    profile = s.profile,
                    recording = recording,
                    // Only the recording trip gets the live distance, so the others don't redraw with live data.
                    liveDistanceKm = if (recording) s.tripDistanceKm else 0.0,
                    onOpen = { openId = trip.id },
                    onShare = { onShare(trip) },
                    onDelete = { pendingDelete = trip },
                )
            }
        }
    }

    if (open != null) {
        TripDetailScreen(
            trip = open,
            logFile = logFile(open.id),
            profile = s.profile,
            imperial = s.imperial,
            recording = open.id == s.recordingTripId,
            liveDistanceKm = s.tripDistanceKm,
            onBack = { openId = null },
            onShare = { onShare(open) },
            onDelete = { pendingDelete = open },
        )
    } else if (showAll) {
        BackHandler { showAll = false }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "all-header") {
                Row(itemModifier, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showAll = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar às viagens", tint = DashColors.Text)
                    }
                    Column {
                        Text("Todas as viagens", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${s.trips.size} viagens, da mais recente à mais antiga",
                            color = DashColors.Muted, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            tripItems(s.trips)
        }
    } else {
        // Lazy so only visible cards are built. While connected the state updates many times a
        // second; cards and the overview only redraw when their own inputs change.
        val realTrips = s.trips.count { !it.demo }
        val recent = s.trips.take(RECENT_TRIPS)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") {
                Column(itemModifier) {
                    Text("Viagens", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "As viagens são registradas automaticamente enquanto você está conectado. Cada uma mantém um " +
                            "registro de dados feito a cada segundo, que você pode exportar como arquivo CSV.",
                        color = DashColors.Muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (s.recordingTripId != null && s.trips.none { it.id == s.recordingTripId }) {
                item(key = "recording") {
                    Box(itemModifier) {
                        DashCard(accent = DashColors.Red) {
                            Text("Viagem em andamento · ${Fmt.distance(s.tripDistanceKm, s.imperial)} percorridos")
                        }
                    }
                }
            }
            if (realTrips > 0) {
                item(key = "history") {
                    Box(itemModifier) { TripHistory(s.trips, s.profile, s.imperial) }
                }
            }
            if (s.trips.isEmpty() && s.recordingTripId == null) {
                item(key = "empty") {
                    Box(itemModifier) {
                        DashCard { Text("Nenhuma viagem ainda. Conecte-se ao veículo e dirija. Suas viagens aparecerão aqui.") }
                    }
                }
            } else if (s.trips.isNotEmpty()) {
                item(key = "list-label") {
                    SectionLabel(
                        if (s.trips.size > RECENT_TRIPS) "Viagens recentes · últimas $RECENT_TRIPS" else "Viagens recentes",
                        itemModifier,
                    ) {
                        if (s.trips.size > RECENT_TRIPS) {
                            Text(
                                "Ver todas",
                                color = DashColors.Accent,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showAll = true }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            tripItems(recent)
            if (s.trips.size > RECENT_TRIPS) {
                item(key = "show-all") {
                    GhostButton("Mostrar todas as ${s.trips.size} viagens", { showAll = true }, itemModifier)
                }
            }
        }
    }

    pendingDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir esta viagem?") },
            text = { Text("O resumo da viagem e seu registro de dados serão removidos.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(trip.id)
                    pendingDelete = null
                    if (openId == trip.id) openId = null
                }) {
                    Text("Excluir", color = DashColors.Red)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
}

/** How many trips the Trips tab lists before "Mostrar todas". */
private const val RECENT_TRIPS = 20

@Composable
private fun TripCard(
    trip: Trip,
    imperial: Boolean,
    profile: Profile,
    recording: Boolean,
    liveDistanceKm: Double,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val started = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(trip.id))
    val distance = if (recording) liveDistanceKm else trip.distanceKm

    DashCard(accent = if (recording) DashColors.Red else null) {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(started, fontWeight = FontWeight.SemiBold)
                Text(Fmt.duration(trip.durationSeconds), color = DashColors.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                trip.score?.let { Pill("Pontuação ${it.score}", scoreTint(it.score)) }
                when {
                    recording -> Pill("Gravando", DashColors.Red)
                    trip.demo -> Pill("Demonstração", DashColors.Muted)
                }
            }
        }
        Row {
            Stat("Distância", Fmt.distance(distance, imperial), Modifier.weight(1f))
            Stat("Velocidade média", Fmt.speed(trip.avgSpeedKmh, imperial), Modifier.weight(1f))
            Stat("Velocidade máxima", Fmt.speed(trip.maxSpeedKmh.toDouble(), imperial), Modifier.weight(1f))
        }
        Row {
            Stat("Combustível usado*", Fmt.fuel(trip.fuelLiters, imperial), Modifier.weight(1f))
            Stat("Consumo*", Fmt.economy(trip.litersPer100Km, imperial), Modifier.weight(1f))
            val cost = trip.cost(profile.pricePerLiter)
            if (cost != null) Stat("Custo*", Fmt.money(cost, profile.currencySymbol), Modifier.weight(1f))
            else Stat("RPM máximo", "%.0f".format(trip.maxRpm), Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "*estimado pelo fluxo de ar, considerando ${trip.fuelLabel.lowercase()}",
                color = DashColors.Muted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpen) { Text("Detalhes") }
            TextButton(onClick = onShare) { Text("Exportar CSV") }
            if (!recording) TextButton(onClick = onDelete) { Text("Excluir", color = DashColors.Muted) }
        }
    }
}

private fun scoreTint(score: Int) = when {
    score >= 85 -> DashColors.Green
    score >= 70 -> DashColors.Accent
    score >= 50 -> DashColors.Amber
    else -> DashColors.Red
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 2.dp)) {
        Text(label.uppercase(), color = DashColors.Muted, style = MaterialTheme.typography.labelSmall)
        Text(value, fontSize = 18.sp, fontFamily = DashFonts.Display, fontWeight = FontWeight.SemiBold)
    }
}
