package com.rahuldahale.daybook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun dueLabel(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))

@Composable
fun TasksScreen(user: User) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val tasks = Store.data.tasks.filter { it.uid == user.id }
    val active = tasks.filter { !it.done }
    val done = tasks.filter { it.done }
    var text by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<Long?>(null) }

    fun add() {
        if (text.isBlank()) return
        val t = Task(newId(), user.id, text.trim(), false, due)
        Store.update { it.copy(tasks = it.tasks + t) }
        Notifier.syncTask(ctx, t)
        text = ""
        due = null
    }

    @Composable
    fun TaskRow(t: Task, mod: Modifier = Modifier) {
        Glass(mod.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val n = t.copy(done = !t.done)
                    Store.update { d -> d.copy(tasks = d.tasks.map { if (it.id == t.id) n else it }) }
                    Notifier.syncTask(ctx, n)
                }) {
                    Icon(
                        if (t.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, "Toggle done",
                        tint = if (t.done) c.primary else c.onSurfaceVariant
                    )
                }
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(
                        t.text, color = if (t.done) c.onSurfaceVariant else c.onSurface,
                        textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (t.due != null) Text("Reminder: ${dueLabel(t.due)}", color = c.onSurfaceVariant, fontSize = 12.sp)
                }
                IconButton(onClick = {
                    Notifier.cancel(ctx, "task_${t.id}", "task")
                    Store.update { d -> d.copy(tasks = d.tasks.filter { it.id != t.id }) }
                }) { Icon(Icons.Filled.Close, "Delete task", tint = c.error) }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 130.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("To-do list", Modifier.appear(0), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            Glass(Modifier.fillMaxWidth().appear(80)) {
                OutlinedTextField(
                    text, { text = it }, label = { Text("Add a task") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        pickDate(ctx, LocalDate.now()) { d ->
                            pickTime(ctx, LocalTime.now().plusMinutes(5)) { t ->
                                due = LocalDateTime.of(d, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            }
                        }
                    }) { Text(due?.let { dueLabel(it) } ?: "Add reminder") }
                    if (due != null) TextButton(onClick = { due = null }) { Text("Clear") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { add() }) { Text("Add") }
                }
            }
        }
        if (tasks.isEmpty()) item { Text("No tasks yet. Add your first one above.", color = c.onSurfaceVariant) }
        items(active, key = { it.id }) { TaskRow(it, Modifier.animateItem()) }
        if (done.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Completed (${done.size})", Modifier.weight(1f), color = c.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        done.forEach { Notifier.cancel(ctx, "task_${it.id}", "task") }
                        Store.update { d -> d.copy(tasks = d.tasks.filter { !(it.uid == user.id && it.done) }) }
                    }) { Text("Clear") }
                }
            }
            items(done, key = { it.id }) { TaskRow(it, Modifier.animateItem()) }
        }
    }
}
