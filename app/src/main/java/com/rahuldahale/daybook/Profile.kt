package com.rahuldahale.daybook

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun KV(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(k, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Glass(Modifier.fillMaxWidth().appear(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(c.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = c.onPrimaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(sub, color = c.onSurfaceVariant, fontSize = 12.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfileScreen(user: User, onOpen: (String) -> Unit, onLock: () -> Unit, onLogout: () -> Unit) {
    val d = Store.data
    val c = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val entries = d.entries.filter { it.uid == user.id }
    var askLogout by remember { mutableStateOf(false) }
    val last = Prefs.lastBackup(ctx)
    val backupOld = System.currentTimeMillis() - last > 30L * 24 * 60 * 60 * 1000
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 130.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            Glass(Modifier.fillMaxWidth().appear()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user, 64.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(user.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(user.mobile, color = c.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(
                        "${entries.size}" to "Entries",
                        "${d.tasks.count { it.uid == user.id && !it.done }}" to "Open tasks",
                        "${d.events.count { it.uid == user.id }}" to "Events",
                        "${streak(entries)}" to "Streak"
                    ).forEach { (n, l) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(n, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.primary)
                            Text(l, fontSize = 12.sp, color = c.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // Uninstalling can't show a prompt, so remind the person until a backup has been saved.
        if (backupOld) item {
            Glass(Modifier.fillMaxWidth().appear(), onClick = { onOpen("backup") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Backup, null, tint = c.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (last == 0L) "Back up your diary" else "Your last backup is a while old", fontWeight = FontWeight.SemiBold)
                        Text("Uninstalling Daybook deletes everything on this phone. Tap to save a copy.", color = c.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }
        item { SettingRow(Icons.Filled.Person, "Account", "Details and editing") { onOpen("account") } }
        item { SettingRow(Icons.Filled.Security, "Privacy", "PIN, fingerprint and password") { onOpen("privacy") } }
        item { SettingRow(Icons.Filled.Backup, "Backup and restore", "Save a copy of your diary to a file") { onOpen("backup") } }
        item { SettingRow(Icons.Filled.Palette, "Appearance", "Theme color, mode and app icon") { onOpen("appearance") } }
        item { SettingRow(Icons.Filled.Notifications, "Notifications", "Reminders and tones") { onOpen("notifications") } }
        item { SettingRow(Icons.Filled.Info, "About app", "Version and creator") { onOpen("about") } }
        if (user.pinHash != null) item { SettingRow(Icons.Filled.Lock, "Lock app", "Ask for your PIN now") { onLock() } }
        item { SettingRow(Icons.AutoMirrored.Filled.ExitToApp, "Log out", "Save a backup, keep your data or delete it") { askLogout = true } }
    }
    if (askLogout) LogoutDialog(user, onDone = { askLogout = false }, onLogout = onLogout)
}

/** Asked every time you log out: save a backup, log out and keep the data, or delete this account's data. */
@Composable
fun LogoutDialog(user: User, onDone: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val ok = Backup.write(ctx, uri)
            busy = false
            if (ok) onLogout() else err = "Could not save the backup. Please try again."
        }
    }
    Dialog(onDismissRequest = { if (!busy) onDone() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Glass(Modifier.fillMaxWidth()) {
                if (!confirmDelete) {
                    Text("Log out of Daybook?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Your diary stays on this phone unless you delete it. Choose what happens before you log out.", color = c.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    GradientButton("Save backup and log out", busy = busy) {
                        save.launch("Daybook-backup-${LocalDate.now()}.zip")
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassButton("Log out and keep my data", icon = Icons.AutoMirrored.Filled.ExitToApp) { onLogout() }
                    Spacer(Modifier.height(10.dp))
                    GlassButton("Delete my data and log out", icon = Icons.Filled.Delete) { confirmDelete = true }
                    if (err.isNotEmpty()) Text(err, color = c.error, modifier = Modifier.padding(top = 10.dp))
                    TextButton(onClick = onDone, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
                } else {
                    Text(
                        "Delete everything for ${user.name.substringBefore(" ")}?",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "All diary pages, photos, tasks and events for this account will be removed from this phone. This cannot be undone. Save a backup first if you want to keep them.",
                        color = c.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    GradientButton("Yes, delete my data") {
                        if (Prefs.rememberedMobile(ctx) == user.mobile) Prefs.forget(ctx)
                        Backup.deleteAccount(ctx, user.id)
                        onLogout()
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassButton("Back", icon = Icons.AutoMirrored.Filled.ArrowBack) { confirmDelete = false }
                }
            }
        }
    }
}

@Composable
fun BackupPage() {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(Prefs.lastBackup(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val ok = Backup.write(ctx, uri)
            busy = false
            if (ok) last = Prefs.lastBackup(ctx)
            msg = if (ok) "Backup saved. Keep it somewhere safe, such as Downloads or Google Drive." else "Could not save the backup. Please try again."
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val added = Backup.restore(ctx, uri)
            busy = false
            msg = when {
                added == null -> "That file is not a Daybook backup."
                added == 0 -> "Nothing new to add. Everything in this backup is already on this phone."
                else -> "Restored. Added $added diary ${if (added == 1) "page" else "pages"}."
            }
        }
    }
    val stamp = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a").format(Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()))
    val lastText = if (last == 0L) "No backup saved from this phone yet." else "Last backup: $stamp"

    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Save a backup", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(4.dp))
        Text(
            "One file with every account, diary page, photo, task and event on this phone. Save it somewhere that survives uninstalling Daybook, such as Downloads or Google Drive.",
            color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Text(lastText, color = c.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        GradientButton("Save backup", busy = busy) { save.launch("Daybook-backup-${LocalDate.now()}.zip") }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Restore a backup", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(4.dp))
        Text("Pick a Daybook backup file. Accounts already on this phone are kept, and anything missing is added.", color = c.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        GlassButton("Choose backup file", icon = Icons.Filled.Restore) {
            open.launch(arrayOf("application/zip", "application/octet-stream"))
        }
    }
    if (msg.isNotEmpty()) Text(msg, color = c.onSurface, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
fun SettingsHost(user: User, page: String, onBack: () -> Unit) {
    val title = when (page) {
        "account" -> "Account"
        "privacy" -> "Privacy"
        "appearance" -> "Appearance"
        "notifications" -> "Notifications"
        "backup" -> "Backup and restore"
        else -> "About app"
    }
    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    "account" -> AccountPage(user)
                    "privacy" -> PrivacyPage(user)
                    "appearance" -> AppearancePage(user)
                    "notifications" -> NotificationsPage(user)
                    "backup" -> BackupPage()
                    else -> AboutPage(user)
                }
            }
        }
    }
}

@Composable
fun AccountPage(user: User) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val d = Store.data
    val entries = d.entries.filter { it.uid == user.id }
    var name by remember { mutableStateOf(user.name) }
    var mobile by remember { mutableStateOf(user.mobile) }
    var dob by remember { mutableStateOf(runCatching { LocalDate.parse(user.dob) }.getOrDefault(LocalDate.of(2000, 1, 1))) }
    var photo by remember { mutableStateOf(user.photo) }
    var msg by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) Photos.save(ctx, uri, 512)?.let { photo = it }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Account details", fontWeight = FontWeight.Bold, color = c.primary)
        KV("Name", user.name)
        KV("Mobile", user.mobile)
        KV("Date of birth", runCatching { LocalDate.parse(user.dob).format(DateTimeFormatter.ofPattern("d MMMM yyyy")) }.getOrDefault(user.dob))
        KV("Diary entries", "${entries.size}")
        KV("Day streak", "${streak(entries)}")
        KV("Tasks", "${d.tasks.count { it.uid == user.id }}")
        KV("Events", "${d.events.count { it.uid == user.id }}")
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Edit account", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.align(Alignment.CenterHorizontally).clickable {
            pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Avatar(user.copy(name = name.ifBlank { "?" }, photo = photo), 88.dp) }
        Text("Tap the photo to change it", Modifier.align(Alignment.CenterHorizontally), color = c.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            mobile, { mobile = it }, label = { Text("Mobile number") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { pickDate(ctx, dob) { dob = it } }, modifier = Modifier.fillMaxWidth()) { Text("Date of birth: $dob") }
        Spacer(Modifier.height(8.dp))
        if (msg.isNotEmpty()) Text(msg, color = if (msg == "Saved.") c.primary else c.error)
        Button(onClick = {
            val m = mobile.filter { it.isDigit() }
            when {
                name.isBlank() -> msg = "Enter your name."
                m.length !in 10..13 -> msg = "Enter a valid mobile number (10 to 13 digits)."
                Store.data.users.any { it.id != user.id && it.mobile == m } -> msg = "That mobile number already has an account."
                else -> {
                    updateUser(user.id) { it.copy(name = name.trim(), mobile = m, dob = dob.toString(), photo = photo, wished = null) }
                    msg = "Saved."
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save changes") }
    }
}

@Composable
fun PrivacyPage(user: User) {
    val c = MaterialTheme.colorScheme
    var pinMode by remember { mutableStateOf<String?>(null) }
    var pwDialog by remember { mutableStateOf(false) }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("App PIN", fontWeight = FontWeight.Bold, color = c.primary)
        Text(
            if (user.pinHash != null) "On. Daybook asks for your PIN when it opens." else "Off. Set a 4 to 6 digit PIN to lock the app.",
            color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (user.pinHash == null) Button(onClick = { pinMode = "set" }) { Text("Set PIN") }
            else {
                Button(onClick = { pinMode = "change" }) { Text("Change PIN") }
                OutlinedButton(onClick = { pinMode = "off" }) { Text("Turn off") }
            }
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Password", fontWeight = FontWeight.Bold, color = c.primary)
        Text("Change the password you use to log in.", color = c.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Button(onClick = { pwDialog = true }) { Text("Change password") }
    }
    val act = LocalContext.current as? FragmentActivity
    val bioOk = act != null && Biometric.available(act)
    Glass(Modifier.fillMaxWidth().appear()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Fingerprint unlock", fontWeight = FontWeight.Bold, color = c.primary)
                Text(
                    when {
                        !bioOk -> "No fingerprint is set up on this phone."
                        user.pinHash == null -> "Set a PIN first, then turn this on."
                        else -> "Unlock Daybook with your fingerprint instead of typing the PIN."
                    },
                    color = c.onSurfaceVariant
                )
            }
            Switch(
                checked = user.bio,
                enabled = bioOk && user.pinHash != null,
                onCheckedChange = { on ->
                    if (on) act?.let { a -> Biometric.prompt(a, "Confirm your fingerprint", onOk = { updateUser(user.id) { it.copy(bio = true) } }) }
                    else updateUser(user.id) { it.copy(bio = false) }
                }
            )
        }
    }
    pinMode?.let { PinDialog(user, it) { pinMode = null } }
    if (pwDialog) PasswordDialog(user) { pwDialog = false }
}

@Composable
fun AppearancePage(user: User) {
    val c = MaterialTheme.colorScheme
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Mode", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (k, l) ->
                Pill(l, user.mode == k) { updateUser(user.id) { it.copy(mode = k) } }
            }
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Color", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(8.dp))
        Palettes.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { p ->
                    val sel = user.color == p.key
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).clickable { updateUser(user.id) { it.copy(color = p.key) } }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(p.seed)
                                .then(if (sel) Modifier.border(3.dp, c.onSurface, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) { if (sel) Icon(Icons.Filled.Check, null, tint = Color.White) }
                        Text(p.label, fontSize = 12.sp, color = if (sel) c.onSurface else c.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("The launcher icon may take a few seconds to refresh on your home screen.", color = c.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
fun NotificationsPage(user: User) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var enabled by remember { mutableStateOf(NotificationManagerCompat.from(ctx).areNotificationsEnabled()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        enabled = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Device notifications", fontWeight = FontWeight.Bold, color = c.primary)
        Text(
            if (enabled) "Allowed. Reminders appear in your notification shade and on the lock screen." else "Turned off. Allow notifications to receive reminders.",
            color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!enabled && Build.VERSION.SDK_INT >= 33) Button(onClick = { launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow") }
            OutlinedButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }) { Text("System settings") }
        }
    }
    if (Build.VERSION.SDK_INT >= 31 && !Notifier.canExact(ctx)) {
        Glass(Modifier.fillMaxWidth().appear()) {
            Text("Exact reminder time", fontWeight = FontWeight.Bold, color = c.primary)
            Text("Allow alarms and reminders so notifications arrive at the exact minute.", color = c.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }) { Text("Allow exact alarms") }
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Event reminder tone", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(8.dp))
        Notifier.tones.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                row.forEach { t ->
                    Pill(Notifier.label(t), user.toneEvent == t) {
                        updateUser(user.id) { it.copy(toneEvent = t) }
                        Notifier.ensureChannel(ctx, "event", t)
                        Notifier.preview(ctx, t)
                        Notifier.rescheduleAll(ctx)
                    }
                }
            }
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("To-do reminder tone", fontWeight = FontWeight.Bold, color = c.primary)
        Spacer(Modifier.height(8.dp))
        Notifier.tones.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                row.forEach { t ->
                    Pill(Notifier.label(t), user.toneTask == t) {
                        updateUser(user.id) { it.copy(toneTask = t) }
                        Notifier.ensureChannel(ctx, "task", t)
                        Notifier.preview(ctx, t)
                        Notifier.rescheduleAll(ctx)
                    }
                }
            }
        }
    }
    Button(onClick = {
        Notifier.show(ctx, "test", "event", "Test reminder", "Daybook notifications are working.", user.toneEvent)
    }, modifier = Modifier.fillMaxWidth()) { Text("Send a test notification") }
    Text(
        "Set a reminder time on a task or an event and Daybook will notify you at that time, even when the app is closed.",
        color = c.onSurfaceVariant, fontSize = 12.sp
    )
}

@Composable
fun AboutPage(user: User) {
    val c = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    Glass(Modifier.fillMaxWidth().appear()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(user.color, 104.dp, 28.dp)
            Spacer(Modifier.height(10.dp))
            Text("Daybook", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
            Text("Personal diary, to-do list and events", color = c.onSurfaceVariant)
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        KV("Created by", "Rahul Dahale")
        KV("Version", BuildConfig.VERSION_NAME)
        KV("Build", "${BuildConfig.VERSION_CODE}")
        KV("Package", "com.rahuldahale.daybook")
        KV("Works offline", "Yes")
        KV("Data storage", "On this device only")
        KV("Requires", "Android 8.0 or newer")
    }
    Glass(Modifier.fillMaxWidth().appear().clickable {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Rahul-Dahale/Daybook")))
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Source code on GitHub", fontWeight = FontWeight.SemiBold)
                Text("github.com/Rahul-Dahale/Daybook", color = c.primary, fontSize = 13.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.onSurfaceVariant)
        }
    }
    Glass(Modifier.fillMaxWidth().appear()) {
        Text("Your entries, photos, tasks and events never leave your device. There is no server, no sync and no tracking.", color = c.onSurfaceVariant)
    }
}
