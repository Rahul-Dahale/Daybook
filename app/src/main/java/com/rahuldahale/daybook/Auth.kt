package com.rahuldahale.daybook

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun PasswordField(label: String, value: String, show: Boolean, onToggle: () -> Unit, onChange: (String) -> Unit) {
    GlassField(value, onChange, label, icon = Icons.Filled.Lock, password = true, show = show, onToggle = onToggle)
}

@Composable
fun AuthScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    val last = Store.data.users.firstOrNull { it.id == Store.data.lastUser }
    var signup by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    // Pre-filled from the login remembered on this phone, so a logged-out person only taps "Log in".
    var mobile by remember { mutableStateOf(Prefs.rememberedMobile(ctx) ?: "") }
    var dob by remember { mutableStateOf<LocalDate?>(null) }
    var pw by remember { mutableStateOf(Prefs.rememberedPassword(ctx) ?: "") }
    var pw2 by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var keepLogin by remember { mutableStateOf(true) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) Photos.save(ctx, uri, 512)?.let { photo = it }
    }
    val float = rememberInfiniteTransition(label = "float")
    val dy by float.animateFloat(-6f, 6f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy")

    Column(
        Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Box(Modifier.appear(0).offset(y = dy.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(190.dp).background(
                    Brush.radialGradient(listOf(c.primary.copy(alpha = 0.35f), Color.Transparent)), CircleShape
                )
            )
            AppLogo(last?.color ?: "blue", 112.dp, 30.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Daybook", Modifier.appear(80), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif,
            style = TextStyle(brush = Brush.linearGradient(listOf(c.primary, c.tertiary)))
        )
        Text(
            if (signup) "Create your private account" else "Welcome back. Log in to open your diary.",
            Modifier.appear(120), color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        Glass(Modifier.fillMaxWidth().appear(180)) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(48.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)).border(1.dp, c.outlineVariant.copy(alpha = 0.5f), CircleShape).padding(4.dp)
            ) {
                val w = maxWidth / 2
                val x by animateDpAsState(if (signup) w else 0.dp, spring(dampingRatio = 0.75f, stiffness = 300f), label = "seg")
                Box(
                    Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(c.primary, c.tertiary)))
                )
                Row(Modifier.fillMaxSize()) {
                    listOf(false, true).forEach { s ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable { signup = s; err = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (s) "Sign up" else "Log in",
                                color = if (signup == s) c.onPrimary else c.onSurfaceVariant, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(signup, enter = expandVertically(spring(stiffness = 300f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(84.dp).clip(CircleShape).glass(CircleShape)
                            .clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photo != null) Avatar(User("", name.ifBlank { "?" }, "", "", photo, "", ""), 84.dp)
                        else Text("Add photo", color = c.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                    GlassField(name, { name = it }, "Full name", icon = Icons.Filled.Person)
                }
            }
            if (signup) Spacer(Modifier.height(10.dp))
            GlassField(mobile, { mobile = it }, "Mobile number", icon = Icons.Filled.Phone, keyboard = KeyboardType.Phone)
            AnimatedVisibility(signup, enter = expandVertically(spring(stiffness = 300f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    GlassButton(if (dob == null) "Date of birth" else "Date of birth: $dob", Icons.Filled.Cake) {
                        pickDate(ctx, dob ?: LocalDate.of(2000, 1, 1)) { dob = it }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            PasswordField("Password", pw, show, { show = !show }) { pw = it }
            AnimatedVisibility(signup, enter = expandVertically(spring(stiffness = 300f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    PasswordField("Confirm password", pw2, show, { show = !show }) { pw2 = it }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp).clickable { keepLogin = !keepLogin },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = keepLogin, onCheckedChange = { keepLogin = it })
                Text("Remember my login on this phone", color = c.onSurfaceVariant, fontSize = 13.sp)
            }
            AnimatedVisibility(err.isNotEmpty()) {
                Text(err, color = c.error, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(if (signup) "Create account" else "Log in", busy = busy) {
                if (busy) return@GradientButton
                err = ""
                val m = mobile.filter { it.isDigit() }
                scope.launch {
                    busy = true
                    if (signup) {
                        when {
                            name.isBlank() -> err = "Enter your name."
                            m.length !in 10..13 -> err = "Enter a valid mobile number (10 to 13 digits)."
                            Store.data.users.any { it.mobile == m } -> err = "That mobile number already has an account."
                            dob == null -> err = "Pick your date of birth."
                            pw.length < 4 -> err = "Password needs at least 4 characters."
                            pw != pw2 -> err = "Passwords don’t match."
                            else -> {
                                val salt = Security.newSalt()
                                val h = Security.hash(pw, salt)
                                val u = User(newId(), name.trim(), m, dob!!.toString(), photo, salt, h)
                                Store.update { it.copy(users = it.users + u, session = u.id, lastUser = u.id) }
                                if (keepLogin) Prefs.remember(ctx, m, pw) else Prefs.forget(ctx)
                                onDone()
                            }
                        }
                    } else {
                        val u = Store.data.users.firstOrNull { it.mobile == m }
                        if (u == null) err = "No account with that number. Sign up first."
                        else if (Security.hash(pw, u.salt) != u.hash) err = "Wrong password."
                        else {
                            Store.update { it.copy(session = u.id, lastUser = u.id) }
                            if (keepLogin) Prefs.remember(ctx, m, pw) else Prefs.forget(ctx)
                            onDone()
                        }
                    }
                    busy = false
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Accounts and diaries are stored privately on this device.", Modifier.appear(300),
            color = c.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
fun KeyBtn(k: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ok = k == "ok"
    Box(
        Modifier.bounceClick(onClick).size(70.dp).let {
            if (ok) it.clip(CircleShape).background(Brush.linearGradient(listOf(c.primary, c.tertiary))) else it.glass(CircleShape)
        },
        contentAlignment = Alignment.Center
    ) {
        when (k) {
            "del" -> Text("⌫", fontSize = 22.sp)
            "ok" -> Icon(Icons.Filled.Check, "OK", tint = c.onPrimary)
            else -> Text(k, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun Keypad(onDigit: (String) -> Unit, onDel: () -> Unit, onOk: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("del", "0", "ok"))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEachIndexed { ri, r ->
            Row(Modifier.appear(ri * 60), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                r.forEach { k -> KeyBtn(k) { when (k) { "del" -> onDel(); "ok" -> onOk(); else -> onDigit(k) } } }
            }
        }
    }
}

@Composable
fun PinScreen(user: User, onUnlock: () -> Unit) {
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }
    val act = LocalContext.current as? FragmentActivity
    LaunchedEffect(Unit) {
        if (user.bio && act != null && Biometric.available(act)) Biometric.prompt(act, "Unlock Daybook", onOk = onUnlock)
    }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(tick) {
        if (tick > 0) {
            repeat(3) { shake.animateTo(14f, tween(45)); shake.animateTo(-14f, tween(45)) }
            shake.animateTo(0f, tween(45))
        }
    }
    fun verify(p: String) {
        scope.launch {
            if (Security.hash(p, user.pinSalt ?: "") == user.pinHash) onUnlock()
            else { err = "Wrong PIN. Try again."; pin = ""; tick++ }
        }
    }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.appear(0)) { Avatar(user, 84.dp) }
        Spacer(Modifier.height(12.dp))
        Text("Welcome back, ${user.name.substringBefore(" ")}", Modifier.appear(60), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Enter your PIN (4 to 6 digits)", Modifier.appear(100), color = c.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(maxOf(4, pin.length)) { i ->
                val filled = i < pin.length
                val sz by animateDpAsState(if (filled) 18.dp else 12.dp, spring(dampingRatio = 0.45f, stiffness = 500f), label = "dot")
                Box(
                    Modifier.size(sz).clip(CircleShape)
                        .background(if (filled) c.primary else c.outlineVariant)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(err, color = c.error, modifier = Modifier.height(22.dp))
        Spacer(Modifier.height(10.dp))
        Keypad(
            onDigit = { if (pin.length < 6) { pin += it; err = ""; if (pin.length == 6) verify(pin) } },
            onDel = { pin = pin.dropLast(1) },
            onOk = { if (pin.length >= 4) verify(pin) else { err = "PIN must be 4 to 6 digits."; tick++ } }
        )
        if (user.bio && act != null) {
            TextButton(onClick = { Biometric.prompt(act, "Unlock Daybook", onOk = onUnlock) }) {
                Icon(Icons.Filled.Fingerprint, null)
                Text("  Use fingerprint")
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { Store.update { it.copy(session = null) } }) { Text("Forgot PIN? Use mobile & password") }
    }
}

@Composable
fun PinField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.filter { ch -> ch.isDigit() }.take(6)) },
        label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation()
    )
}

@Composable
fun PinDialog(user: User, mode: String, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val act = LocalContext.current as? FragmentActivity
    val bioOk = act != null && Biometric.available(act)
    var cur by remember { mutableStateOf("") }
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var useBio by remember { mutableStateOf(user.bio || mode == "set") }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(when (mode) { "set" -> "Set app PIN"; "change" -> "Change PIN"; else -> "Turn off PIN" }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mode != "set") PinField("Current PIN", cur) { cur = it }
                if (mode != "off") {
                    PinField("New PIN (4 to 6 digits)", p1) { p1 = it }
                    PinField("Confirm PIN", p2) { p2 = it }
                }
                if (mode != "off" && bioOk) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp).clickable { useBio = !useBio },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = useBio, onCheckedChange = { useBio = it })
                        Column {
                            Text("Also unlock with fingerprint")
                            Text(
                                "Your fingerprint opens Daybook. The PIN always works too.",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    if (mode != "set" && Security.hash(cur, user.pinSalt ?: "") != user.pinHash) { err = "Current PIN is wrong."; return@launch }
                    if (mode == "off") { updateUser(user.id) { it.copy(pinHash = null, pinSalt = null, bio = false) }; onDone(); return@launch }
                    if (p1.length !in 4..6) { err = "PIN must be 4 to 6 digits."; return@launch }
                    if (p1 != p2) { err = "PINs don’t match."; return@launch }
                    val s = Security.newSalt()
                    val h = Security.hash(p1, s)
                    val wantBio = useBio && bioOk
                    updateUser(user.id) { it.copy(pinSalt = s, pinHash = h, pinAsked = true, bio = if (wantBio) it.bio else false) }
                    // Confirm the fingerprint once with the system sheet before switching it on.
                    if (wantBio && !user.bio && act != null) {
                        Biometric.prompt(act, "Confirm your fingerprint", onOk = { updateUser(user.id) { it.copy(bio = true) } })
                    }
                    onDone()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } }
    )
}

@Composable
fun PasswordDialog(user: User, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var cur by remember { mutableStateOf("") }
    var n1 by remember { mutableStateOf("") }
    var n2 by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Change password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField("Current password", cur, show, { show = !show }) { cur = it }
                PasswordField("New password", n1, show, { show = !show }) { n1 = it }
                PasswordField("Confirm new password", n2, show, { show = !show }) { n2 = it }
                if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    if (Security.hash(cur, user.salt) != user.hash) { err = "Current password is wrong."; return@launch }
                    if (n1.length < 4) { err = "New password needs at least 4 characters."; return@launch }
                    if (n1 != n2) { err = "Passwords don’t match."; return@launch }
                    val s = Security.newSalt()
                    val h = Security.hash(n1, s)
                    updateUser(user.id) { it.copy(salt = s, hash = h) }
                    onDone()
                }
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } }
    )
}
