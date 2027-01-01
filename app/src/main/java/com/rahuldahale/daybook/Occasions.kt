package com.rahuldahale.daybook

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class Occasion(val name: String, val emoji: String, val wish: String, val a: Color, val b: Color)

// "MM-dd" repeats yearly. "yyyy-MM-dd" entries follow lunar calendars: add new ones each year.
private val OCCASIONS: List<Pair<String, Occasion>> = listOf(
    "01-01" to Occasion("New Year", "🎉", "A fresh page. May this year be kind to you.", Color(0xFFEC4899), Color(0xFF8B5CF6)),
    "01-26" to Occasion("Republic Day", "🇮🇳", "Happy Republic Day. Jai Hind!", Color(0xFFF97316), Color(0xFF16A34A)),
    "02-14" to Occasion("Valentine's Day", "💝", "Tell someone they matter today.", Color(0xFFF43F5E), Color(0xFFEC4899)),
    "03-08" to Occasion("Women's Day", "🌷", "Celebrating every woman who shapes your story.", Color(0xFFA855F7), Color(0xFFEC4899)),
    "04-14" to Occasion("Ambedkar Jayanti", "📘", "Remembering Dr. Ambedkar. Keep learning.", Color(0xFF2563EB), Color(0xFF06B6D4)),
    "05-01" to Occasion("Maharashtra Day", "🚩", "Jai Maharashtra! Also a happy Labour Day.", Color(0xFFF97316), Color(0xFFDC2626)),
    "06-05" to Occasion("Environment Day", "🌱", "Plant something, or simply save something.", Color(0xFF16A34A), Color(0xFF14B8A6)),
    "06-21" to Occasion("Yoga Day", "🧘", "Breathe deep and stretch a little.", Color(0xFF0EA5E9), Color(0xFF8B5CF6)),
    "08-15" to Occasion("Independence Day", "🇮🇳", "Happy Independence Day!", Color(0xFFF97316), Color(0xFF16A34A)),
    "09-05" to Occasion("Teachers' Day", "🍎", "Thank a teacher who made a difference.", Color(0xFFDC2626), Color(0xFFF59E0B)),
    "10-02" to Occasion("Gandhi Jayanti", "🕊️", "May your day be peaceful and truthful.", Color(0xFF0D9488), Color(0xFF65A30D)),
    "11-14" to Occasion("Children's Day", "🎈", "Stay curious, like a child.", Color(0xFF3B82F6), Color(0xFFF59E0B)),
    "12-25" to Occasion("Christmas", "🎄", "Merry Christmas! Joy to you and yours.", Color(0xFFDC2626), Color(0xFF15803D)),
    "12-31" to Occasion("New Year's Eve", "✨", "Look back gently. Tomorrow is new.", Color(0xFF4F46E5), Color(0xFFDB2777)),
    "2027-01-15" to Occasion("Makar Sankranti", "🪁", "Tilgul ghya, god god bola!", Color(0xFFF59E0B), Color(0xFF0EA5E9)),
    "2027-03-10" to Occasion("Eid al-Fitr", "🌙", "Eid Mubarak!", Color(0xFF059669), Color(0xFF0891B2)),
    "2027-03-23" to Occasion("Holi", "🎨", "Happy Holi! May your day be full of colour.", Color(0xFFDB2777), Color(0xFF7C3AED)),
    "2027-04-07" to Occasion("Gudi Padwa", "🌼", "Gudi Padwa and happy new year!", Color(0xFFF59E0B), Color(0xFFEA580C)),
    "2027-04-15" to Occasion("Ram Navami", "🪔", "Happy Ram Navami.", Color(0xFFEA580C), Color(0xFFCA8A04)),
    "2027-05-17" to Occasion("Eid al-Adha", "🌙", "Eid Mubarak!", Color(0xFF059669), Color(0xFF4F46E5)),
    "2027-08-17" to Occasion("Raksha Bandhan", "🧵", "Happy Raksha Bandhan.", Color(0xFFE11D48), Color(0xFFF97316)),
    "2027-09-04" to Occasion("Ganesh Chaturthi", "🐘", "Ganpati Bappa Morya!", Color(0xFFEA580C), Color(0xFFE11D48)),
    "2027-10-09" to Occasion("Dussehra", "🏹", "Happy Dussehra. May good win.", Color(0xFFD97706), Color(0xFFB91C1C)),
    "2027-10-29" to Occasion("Diwali", "🪔", "Happy Diwali! Light and prosperity to you.", Color(0xFFF59E0B), Color(0xFF9333EA))
)

fun occasionsOn(d: LocalDate): List<Occasion> {
    val full = d.toString()
    return OCCASIONS.filter { it.first == full || it.first == full.substring(5) }.map { it.second }
}

@Composable
fun WishCard(o: Occasion, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(26.dp)
    val t = rememberInfiniteTransition(label = "wish")
    val k by t.animateFloat(0.9f, 1.15f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "pulse")
    Row(
        modifier.appear(60).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(o.a, o.b)))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)))
            .border(1.dp, Color.White.copy(alpha = 0.6f), shape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(o.emoji, fontSize = 38.sp, modifier = Modifier.graphicsLayer { scaleX = k; scaleY = k })
        Spacer(Modifier.width(14.dp))
        Column {
            Text(o.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(o.wish, color = Color.White, fontSize = 14.sp)
        }
    }
}

@Composable
fun ImportantDays() {
    val days = remember(LocalDate.now()) {
        (0L..365L).map { LocalDate.now().plusDays(it) }.flatMap { d -> occasionsOn(d).map { d to it } }.take(8)
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(days) { (d, o) ->
            Column(
                Modifier.width(132.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(o.a, o.b))).padding(14.dp)
            ) {
                Text(o.emoji, fontSize = 26.sp)
                Text(o.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                Text(d.format(DateTimeFormatter.ofPattern("d MMM yyyy")), color = Color.White, fontSize = 11.sp)
            }
        }
    }
}
