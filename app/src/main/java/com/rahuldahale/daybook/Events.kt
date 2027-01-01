package com.rahuldahale.daybook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun EventCard(e: Event, onEdit: () -> Unit, onDelete: () -> Unit, mod: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val d = LocalDate.parse(e.date)
    Glass(mod.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).background(c.primary).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(d.format(DateTimeFormatter.ofPattern("MMM")).uppercase(), color = c.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${d.dayOfMonth}", color = c.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    (e.time?.let { "$it  ·  " } ?: "") + d.format(DateTimeFormatter.ofPattern("EEEE")),
                    color = c.onSurfaceVariant, fontSize = 12.sp
                )
                if (e.note.isNotBlank()) Text(e.note)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit event") }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete event", tint = c.error) }
        }
    }
}

@Composable
fun EventsScreen(user: User) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val all = Store.data.events.filter { it.uid == user.id }.sortedBy { it.date + (it.time ?: "") }
    val today = LocalDate.now().toString()
    val upcoming = all.filter { it.date >= today }
    val past = all.filter { it.date < today }.reversed()
    var dialog by remember { mutableStateOf<Event?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Event?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 130.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Events", Modifier.appear(0), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
            item { Text("Important days", color = c.primary, fontWeight = FontWeight.Bold) }
            item { ImportantDays() }
            if (all.isEmpty()) item {
                Text("No events yet. Tap + to add one.", color = c.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center)
            }
            if (upcoming.isNotEmpty()) item { Text("Upcoming", color = c.primary, fontWeight = FontWeight.Bold) }
            items(upcoming, key = { it.id }) { e -> EventCard(e, { dialog = e }, { deleting = e }, Modifier.animateItem()) }
            if (past.isNotEmpty()) item { Text("Past", color = c.onSurfaceVariant, fontWeight = FontWeight.Bold) }
            items(past, key = { it.id }) { e -> EventCard(e, { dialog = e }, { deleting = e }, Modifier.animateItem()) }
        }
        GlassFab({ creating = true }, Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 96.dp))
    }

    if (creating) EventDialog(null, user) { creating = false }
    dialog?.let { EventDialog(it, user) { dialog = null } }
    deleting?.let { e ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete event?") },
            text = { Text(e.title) },
            confirmButton = {
                TextButton(onClick = {
                    Notifier.cancel(ctx, "event_${e.id}", "event")
                    Store.update { d -> d.copy(events = d.events.filter { it.id != e.id }) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun EventDialog(event: Event?, user: User, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf(event?.title ?: "") }
    var date by remember { mutableStateOf(event?.date?.let { LocalDate.parse(it) } ?: LocalDate.now()) }
    var time by remember { mutableStateOf(event?.time?.let { LocalTime.parse(it) }) }
    var note by remember { mutableStateOf(event?.note ?: "") }
    var err by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (event == null) "New event" else "Edit event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { pickDate(ctx, date) { date = it } }, modifier = Modifier.fillMaxWidth()) { Text("Date: $date") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { pickTime(ctx, time ?: LocalTime.of(9, 0)) { time = it } }, modifier = Modifier.weight(1f)) {
                        Text(time?.let { "Time: $it" } ?: "Time (optional)")
                    }
                    if (time != null) TextButton(onClick = { time = null }) { Text("Clear") }
                }
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
                if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) { err = "Add a title."; return@TextButton }
                val e = Event(event?.id ?: newId(), user.id, title.trim(), date.toString(), time?.toString(), note.trim())
                Store.update { d -> d.copy(events = if (event == null) d.events + e else d.events.map { if (it.id == e.id) e else it }) }
                Notifier.syncEvent(ctx, e)
                onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
