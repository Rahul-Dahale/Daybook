package com.rahuldahale.daybook

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val QUOTES = mapOf(
    1 to listOf("Tough day, and that’s okay. It doesn’t define you, and tomorrow is a fresh page.", "Be gentle with yourself tonight. Hard days pass, and you’re stronger than they are.", "Write it out, let it go, and rest. Better days are on their way."),
    2 to listOf("Not every day has to be a highlight. Steady days build strong lives.", "A middle-of-the-road day is still a step forward. Keep going.", "Balance counts as a good day too. Rest up, and tomorrow will have room to shine."),
    3 to listOf("Quiet days have their own value. Sometimes nothing special is a peaceful thing.", "An ordinary day is a calm one. Maybe tomorrow brings a small surprise.", "There’s nothing wrong with a plain day. Every good story has pages like this."),
    4 to listOf("Hold on to this feeling. Days like this are proof that good things happen.", "A good day is worth writing down. Let it remind you what you’re capable of.", "Wonderful! Let today’s energy carry you into tomorrow."),
    5 to listOf("What a day! Capture every detail so you can relive it later.", "Special days deserve to be remembered. Add a photo and keep this one forever.", "Savor this one. Moments like this are what a diary is for.")
)
val RATING_LABELS = listOf("Bad day", "Not great", "Okay", "Good day", "Special day")
val Gold = Color(0xFFF5B301)

fun entryDate(e: Entry): LocalDate = Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).toLocalDate()

fun streak(entries: List<Entry>): Int {
    val days = entries.map { entryDate(it) }.toSet()
    var d = LocalDate.now()
    if (d !in days) d = d.minusDays(1)
    var n = 0
    while (d in days) { n++; d = d.minusDays(1) }
    return n
}

@Composable
fun paperColor(): Color {
    val c = MaterialTheme.colorScheme
    return if (LocalIsDark.current) c.surfaceContainerHigh.copy(alpha = 0.55f) else Color(0xFFFFFCF4).copy(alpha = 0.86f)
}

@Composable
fun RatingStar(filled: Boolean, desc: String, onClick: () -> Unit) {
    val s by animateFloatAsState(if (filled) 1.15f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "star")
    val col by animateColorAsState(if (filled) Gold else MaterialTheme.colorScheme.onSurfaceVariant, tween(250), label = "starc")
    Icon(
        if (filled) Icons.Filled.Star else Icons.Filled.StarBorder, desc,
        Modifier.graphicsLayer { scaleX = s; scaleY = s }.bounceClick(onClick).size(40.dp).padding(3.dp), tint = col
    )
}

@Composable
fun DiaryScreen(user: User) {
    val data = Store.data
    val c = MaterialTheme.colorScheme
    var month by remember { mutableStateOf(YearMonth.now()) }
    var sel by remember { mutableStateOf(LocalDate.now()) }
    var newEntry by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }
    var viewer by remember { mutableStateOf<String?>(null) }

    val entries = data.entries.filter { it.uid == user.id }
    val events = data.events.filter { it.uid == user.id }
    val entryDays = entries.map { entryDate(it) }.toSet()
    val eventDays = events.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
    fun ratingOf(d: LocalDate): Int = data.ratings["${user.id}|$d"] ?: 0
    val bday = runCatching { LocalDate.parse(user.dob) }.getOrNull()
    val cur = ratingOf(sel)
    var lastRating by remember { mutableIntStateOf(3) }
    LaunchedEffect(cur) { if (cur > 0) lastRating = cur }
    val dayEntries = entries.filter { entryDate(it) == sel }.sortedByDescending { it.ts }
    val dayEvents = events.filter { it.date == sel.toString() }
    val bdayMode = isBirthday(user)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 130.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val shape = RoundedCornerShape(26.dp)
                Row(
                    Modifier.appear(0).fillMaxWidth()
                        .shadow(16.dp, shape, ambientColor = c.primary.copy(alpha = 0.4f), spotColor = c.primary.copy(alpha = 0.4f))
                        .clip(shape)
                        .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.95f), c.tertiary.copy(alpha = 0.85f))))
                        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))), shape)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(user, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            (if (bdayMode) "Happy Birthday, " else "Hello, ") + user.name.substringBefore(" "),
                            style = headingStyle(30.sp, 36.sp).copy(color = c.onPrimary)
                        )
                        Text(
                            "${entries.size} ${if (entries.size == 1) "entry" else "entries"}",
                            color = c.onPrimary.copy(alpha = 0.9f), fontFamily = PaperFont, fontSize = 15.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${streak(entries)}", color = c.onPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("day streak", color = c.onPrimary.copy(alpha = 0.9f), fontSize = 12.sp)
                    }
                }
            }
            items(occasionsOn(sel), key = { sel.toString() + it.name }) { WishCard(it, Modifier.animateItem()) }
            item {
                Row(Modifier.appear(80), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
                    AnimatedContent(
                        targetState = month, modifier = Modifier.weight(1f),
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(300)) { it * dir / 3 } + fadeIn(tween(300))) togetherWith
                                (slideOutHorizontally(tween(240)) { -it * dir / 3 } + fadeOut(tween(200)))
                        },
                        label = "monthTitle"
                    ) { m ->
                        Text(
                            m.format(DateTimeFormatter.ofPattern("MMMM yyyy")), Modifier.fillMaxWidth(),
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                        )
                    }
                    IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
                }
            }
            item {
                AnimatedContent(
                    targetState = month, modifier = Modifier.appear(140),
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(320)) { it * dir / 2 } + fadeIn(tween(320))) togetherWith
                            (slideOutHorizontally(tween(260)) { -it * dir / 2 } + fadeOut(tween(200)))
                    },
                    label = "month"
                ) { m ->
                    CalendarGrid(m, sel, entryDays, eventDays, { d -> ratingOf(d) }, bday) { sel = it }
                }
            }
            item {
                Glass(Modifier.fillMaxWidth().appear(200)) {
                    Text(
                        "Rate your day" + if (cur > 0) " — ${RATING_LABELS[cur - 1]}" else "",
                        color = c.onSurfaceVariant, fontSize = 15.sp, fontFamily = PaperFont
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        (1..5).forEach { i ->
                            RatingStar(i <= cur, RATING_LABELS[i - 1]) {
                                val key = "${user.id}|$sel"
                                Store.update { d ->
                                    val m = d.ratings.toMutableMap()
                                    if (cur == i) m.remove(key) else m[key] = i
                                    d.copy(ratings = m)
                                }
                            }
                        }
                    }
                    AnimatedVisibility(cur > 0, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        val q = QUOTES.getValue(lastRating)
                        Text(q[(sel.toString().sumOf { it.code }) % q.size], style = inkStyle(21.sp, 30.sp), modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            items(dayEvents, key = { it.id }) { e ->
                Glass(Modifier.fillMaxWidth().animateItem()) {
                    Text("Event", color = c.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = PaperFont)
                    Text(e.title + (e.time?.let { "  ·  $it" } ?: ""), style = inkStyle(22.sp, 30.sp, bold = true))
                    if (e.note.isNotBlank()) Text(e.note, color = c.onSurfaceVariant, fontFamily = PaperFont, fontSize = 17.sp)
                }
            }
            if (dayEntries.isEmpty()) {
                item {
                    Text(
                        "No diary page for this day yet. Tap + to write one.", color = c.onSurfaceVariant,
                        fontFamily = PaperFont, fontSize = 17.sp,
                        modifier = Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center
                    )
                }
            }
            items(dayEntries, key = { it.id }) { e ->
                EntryCard(e, Modifier.animateItem(), { editing = e }, { deleting = e }) { viewer = it }
            }
        }
        GlassFab({ newEntry = true }, Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 96.dp))
    }

    if (newEntry) EntryDialog(null, sel, user) { newEntry = false }
    editing?.let { EntryDialog(it, sel, user) { editing = null } }
    deleting?.let { e ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete entry?") },
            text = { Text("This page and its photos will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    e.photos.forEach { runCatching { File(it).delete() } }
                    Store.update { d -> d.copy(entries = d.entries.filter { it.id != e.id }) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
    viewer?.let { p ->
        Dialog(onDismissRequest = { viewer = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { viewer = null }, contentAlignment = Alignment.Center) {
                AsyncImage(File(p), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
fun EntryCard(e: Entry, modifier: Modifier, onEdit: () -> Unit, onDelete: () -> Unit, onPhoto: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    val shape = RoundedCornerShape(24.dp)
    val holes = c.outlineVariant.copy(alpha = 0.7f)
    Column(
        modifier.fillMaxWidth().clip(shape).background(paperColor())
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (dark) 0.3f else 0.9f), Color.White.copy(alpha = 0.05f))), shape)
            .drawBehind {
                val r = 5.dp.toPx()
                var y = 30.dp.toPx()
                while (y < size.height) {
                    drawCircle(holes, r, Offset(14.dp.toPx(), y))
                    y += 110.dp.toPx()
                }
            }
            .padding(start = 32.dp, end = 12.dp, top = 6.dp, bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a")),
                Modifier.weight(1f), color = c.onSurfaceVariant, fontSize = 15.sp, fontFamily = PaperFont
            )
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit") }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete", tint = c.error) }
        }
        Column(Modifier.paperLines(34.sp, 6.dp, c.outlineVariant.copy(alpha = 0.55f))) {
            if (e.title.isNotBlank()) Text(e.title, style = headingStyle(32.sp, 40.sp))
            if (e.text.isNotBlank()) Text(e.text, style = inkStyle(23.sp, 34.sp))
        }
        if (e.photos.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            // Three polaroids per row; the grid grows with the number of photos (up to MAX_PHOTOS).
            e.photos.chunked(3).forEachIndexed { row, chunk ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunk.forEachIndexed { j, p ->
                        val i = row * 3 + j
                        Polaroid(p, if (i % 2 == 0) -2.5f else 2.5f, Modifier.weight(1f).aspectRatio(0.9f), onClick = { onPhoto(p) })
                    }
                    repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun CalendarGrid(
    month: YearMonth, sel: LocalDate, entryDays: Set<LocalDate>, eventDays: Set<LocalDate>,
    rating: (LocalDate) -> Int, bday: LocalDate?, onSel: (LocalDate) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val lead = month.atDay(1).dayOfWeek.value % 7
    val days = month.lengthOfMonth()
    val rows = (lead + days + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Text(it, Modifier.weight(1f), color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0..6) {
                    val n = r * 7 + col - lead + 1
                    if (n < 1 || n > days) Spacer(Modifier.weight(1f).aspectRatio(1f))
                    else {
                        val date = month.atDay(n)
                        DayCell(
                            date, date == sel, date == LocalDate.now(), date in entryDays, date in eventDays,
                            rating(date), bday != null && bday.monthValue == date.monthValue && bday.dayOfMonth == date.dayOfMonth
                        ) { onSel(date) }
                    }
                }
            }
        }
    }
}

@Composable
fun RowScope.DayCell(
    date: LocalDate, selected: Boolean, today: Boolean, hasEntry: Boolean, hasEvent: Boolean,
    rating: Int, birthday: Boolean, onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val fg by animateColorAsState(if (selected) c.onPrimary else c.onSurface, tween(250), label = "cellfg")
    val fill = if (selected) Modifier.clip(shape).background(Brush.linearGradient(listOf(c.primary, c.tertiary))) else Modifier.glass(shape)
    Box(
        Modifier.weight(1f).aspectRatio(1f).bounceClick(onClick).then(fill)
            .then(if (today) Modifier.border(2.dp, c.primary, shape) else Modifier)
            .padding(5.dp)
    ) {
        Text("${date.dayOfMonth}", color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.TopStart))
        if (rating > 0) {
            Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, Modifier.size(10.dp), tint = Gold)
                Text("$rating", color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        occasionsOn(date).firstOrNull()?.let {
            Box(Modifier.align(Alignment.BottomStart).size(8.dp).clip(CircleShape).background(Brush.linearGradient(listOf(it.a, it.b))))
        }
        Row(Modifier.align(Alignment.BottomEnd), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (birthday) Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(Gold))
            if (hasEvent) Box(Modifier.size(6.dp).rotate(45f).background(fg))
            if (hasEntry) Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
        }
    }
}

@Composable
fun EntryDialog(entry: Entry?, day: LocalDate, user: User, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var title by remember { mutableStateOf(entry?.title ?: "") }
    var text by remember { mutableStateOf(entry?.text ?: "") }
    val photos = remember { mutableStateListOf<String>().apply { addAll(entry?.photos ?: emptyList()) } }
    val scope = rememberCoroutineScope()
    // Photos are decoded off the main thread, one by one, so a batch of big pictures stays smooth.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)) { uris ->
        scope.launch {
            for (u in uris) {
                if (photos.size >= MAX_PHOTOS) break
                withContext(Dispatchers.IO) { Photos.save(ctx, u) }?.let { photos.add(it) }
            }
        }
    }
    val pageShape = RoundedCornerShape(28.dp)
    val shownDate = entry?.let { entryDate(it) } ?: day
    val holes = c.outlineVariant
    val marginLine = c.primary.copy(alpha = 0.5f)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassBackground {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(Icons.Filled.Close, "Close", onClose)
                    Spacer(Modifier.weight(1f))
                    GradientButton("Save", Modifier.width(120.dp), height = 46.dp) {
                        if (title.isNotBlank() || text.isNotBlank() || photos.isNotEmpty()) {
                            val ts = entry?.ts ?: if (day == LocalDate.now()) System.currentTimeMillis()
                            else day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            val e = Entry(entry?.id ?: newId(), user.id, ts, title.trim(), text.trim(), photos.toList())
                            Store.update { d ->
                                d.copy(entries = if (entry == null) d.entries + e else d.entries.map { if (it.id == e.id) e else it })
                            }
                            onClose()
                        }
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)
                        .shadow(14.dp, pageShape, ambientColor = c.primary.copy(alpha = 0.25f), spotColor = c.primary.copy(alpha = 0.25f))
                        .clip(pageShape).background(paperColor())
                        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.05f))), pageShape)
                        .drawBehind {
                            drawLine(marginLine, Offset(44.dp.toPx(), 0f), Offset(44.dp.toPx(), size.height), 1.5.dp.toPx())
                            var y = 40.dp.toPx()
                            while (y < size.height) {
                                drawCircle(holes, 5.dp.toPx(), Offset(18.dp.toPx(), y))
                                y += 130.dp.toPx()
                            }
                        }
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Text(
                            shownDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                            Modifier.padding(start = 56.dp, end = 16.dp, top = 18.dp),
                            style = inkStyle(20.sp, 28.sp).copy(color = c.primary)
                        )
                        BasicTextField(
                            value = title, onValueChange = { title = it }, singleLine = true,
                            textStyle = headingStyle(32.sp, 42.sp), cursorBrush = SolidColor(c.primary),
                            modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (title.isEmpty()) Text("Headline", style = headingStyle(32.sp, 42.sp).copy(color = c.onSurfaceVariant.copy(alpha = 0.5f)))
                                    inner()
                                }
                            }
                        )
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            val minH = maxHeight
                            Column(
                                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minH)
                                    .paperLines(34.sp, 6.dp, c.outlineVariant.copy(alpha = 0.55f))
                            ) {
                                BasicTextField(
                                    value = text, onValueChange = { text = it },
                                    textStyle = inkStyle(23.sp, 34.sp), cursorBrush = SolidColor(c.primary),
                                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 18.dp),
                                    decorationBox = { inner ->
                                        Box {
                                            if (text.isEmpty()) Text("Dear diary…", style = inkStyle(23.sp, 34.sp).copy(color = c.onSurfaceVariant.copy(alpha = 0.5f)))
                                            inner()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                LazyRow(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(photos) { i, p ->
                        Polaroid(p, if (i % 2 == 0) -3f else 3f, Modifier.size(74.dp), onRemove = { photos.remove(p) })
                    }
                    if (photos.size < MAX_PHOTOS) {
                        item {
                            Box(
                                Modifier.bounceClick { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                    .size(62.dp).glass(RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.PhotoLibrary, "Add photos", tint = c.primary) }
                        }
                    }
                    item { Text("${photos.size}/$MAX_PHOTOS", color = c.onSurfaceVariant, fontSize = 12.sp) }
                }
            }
        }
    }
}
