package com.rahuldahale.daybook

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.absoluteValue

@Composable
fun DaybookRoot() {
    val d = Store.data
    val ctx = LocalContext.current
    val user = d.users.firstOrNull { it.id == d.session }
    val themeUser = user ?: d.users.firstOrNull { it.id == d.lastUser }
    var locked by rememberSaveable { mutableStateOf(true) }
    val palette = when {
        themeUser == null -> Palettes[0]
        user != null && isBirthday(user) -> BirthdayPalette
        else -> paletteOf(themeUser.color)
    }
    val mode = themeUser?.mode ?: "system"
    LaunchedEffect(themeUser?.color) { themeUser?.let { LauncherIcons.apply(ctx, it.color) } }

    DaybookTheme(palette, mode) {
        GlassBackground {
            Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
                val screen = when {
                    user == null -> 0
                    user.pinHash != null && locked -> 1
                    else -> 2
                }
                Crossfade(targetState = screen, animationSpec = tween(450), label = "root") { s ->
                    val shown = user ?: themeUser
                    when (s) {
                        0 -> AuthScreen(onDone = { locked = false })
                        1 -> shown?.let { PinScreen(it, onUnlock = { locked = false }) }
                        else -> shown?.let { MainScreen(it, onLock = { locked = true }) }
                    }
                }
            }
        }
    }
}

@Composable
fun NavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(32.dp)
    val items: List<Pair<ImageVector, String>> = listOf(
        Icons.Filled.Book to "Diary",
        Icons.Filled.CheckCircle to "To-do",
        Icons.Filled.Event to "Events",
        Icons.Filled.Person to "Profile"
    )
    Row(
        modifier.shadow(18.dp, shape, ambientColor = c.primary.copy(alpha = 0.25f), spotColor = c.primary.copy(alpha = 0.35f))
            .glass(shape).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, item ->
            val on = i == selected
            val bg by animateColorAsState(if (on) listOf(Color(0xFF7C3AED), Color(0xFF059669), Color(0xFFDB2777), Color(0xFFEA580C))[i] else Color.Transparent, tween(300), label = "nb")
            val fg by animateColorAsState(if (on) Color.White else c.onSurfaceVariant, tween(300), label = "nf")
            val sc by animateFloatAsState(if (on) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "ns")
            Row(
                Modifier.bounceClick { onSelect(i) }.clip(CircleShape).background(bg)
                    .padding(horizontal = if (on) 16.dp else 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(item.first, item.second, tint = fg, modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc })
                AnimatedVisibility(on, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                    Row {
                        Spacer(Modifier.width(6.dp))
                        Text(item.second, color = fg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen(user: User, onLock: () -> Unit) {
    val ctx = LocalContext.current
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    var pinDialog by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now().toString()
    BackHandler(page != null) { page = null }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (targetState != null)
                    (slideInHorizontally(tween(380)) { it / 4 } + fadeIn(tween(380))) togetherWith (fadeOut(tween(220)) + scaleOut(tween(300), targetScale = 0.95f))
                else
                    fadeIn(tween(320)) togetherWith (slideOutHorizontally(tween(320)) { it / 4 } + fadeOut(tween(260)))
            },
            label = "settings"
        ) { p ->
            if (p == null) {
                Box(Modifier.fillMaxSize()) {
                    HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                        val offset = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                alpha = 1f - 0.55f * offset
                                val s = 1f - 0.07f * offset
                                scaleX = s; scaleY = s
                                rotationY = ((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f) * -12f
                            }
                        ) {
                            when (i) {
                                0 -> DiaryScreen(user)
                                1 -> TasksScreen(user)
                                2 -> EventsScreen(user)
                                else -> ProfileScreen(
                                    user, onOpen = { page = it }, onLock = onLock,
                                    onLogout = { Store.update { it.copy(session = null) } }
                                )
                            }
                        }
                    }
                    NavBar(
                        pager.currentPage, { scope.launch { pager.animateScrollToPage(it) } },
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                    )
                }
            } else {
                SettingsHost(user, p) { page = null }
            }
        }
    }

    if (isBirthday(user) && user.wished != today) {
        AlertDialog(
            onDismissRequest = { updateUser(user.id) { it.copy(wished = today) } },
            title = { Text("Happy Birthday, ${user.name.substringBefore(" ")}!") },
            text = { Text("Wishing you a wonderful year ahead. Make today a good one.") },
            confirmButton = { TextButton(onClick = { updateUser(user.id) { it.copy(wished = today) } }) { Text("Thank you") } }
        )
    } else if (!user.pinAsked && user.pinHash == null) {
        AlertDialog(
            onDismissRequest = { updateUser(user.id) { it.copy(pinAsked = true) } },
            title = { Text("Set a quick PIN?") },
            text = { Text("Open Daybook with a 4 to 6 digit PIN next time instead of typing your password. If this phone has a fingerprint sensor, you can use it too. You can change this anytime in Privacy.") },
            confirmButton = { TextButton(onClick = { updateUser(user.id) { it.copy(pinAsked = true) }; pinDialog = "set" }) { Text("Set PIN") } },
            dismissButton = { TextButton(onClick = { updateUser(user.id) { it.copy(pinAsked = true) } }) { Text("Not now") } }
        )
    }
    pinDialog?.let { PinDialog(user, it) { pinDialog = null } }
}
