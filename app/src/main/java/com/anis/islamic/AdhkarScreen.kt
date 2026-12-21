package com.anis.islamic

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DhikrEntry(
    val id: String,
    val text: String,
    val virtue: String,
    val target: Int
)

private data class DhikrGroup(
    val title: String,
    val subtitle: String,
    val entries: List<DhikrEntry>
)

private val dhikrGroups = listOf(
    DhikrGroup(
        "أذكار الصباح", "ابدأ يومك بذكر الله",
        listOf(
            DhikrEntry("m1", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", "ذكر الصباح", 1),
            DhikrEntry("m2", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ", "دعاء الصباح", 1),
            DhikrEntry("m3", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "كرر الذكر مئة مرة", 100),
            DhikrEntry("m4", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا", "ثلاث مرات", 3)
        )
    ),
    DhikrGroup(
        "أذكار المساء", "اختم يومك بذكر الله",
        listOf(
            DhikrEntry("e1", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", "ذكر المساء", 1),
            DhikrEntry("e2", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ", "دعاء المساء", 1),
            DhikrEntry("e3", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "كرر الذكر مئة مرة", 100),
            DhikrEntry("e4", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا", "ثلاث مرات", 3)
        )
    ),
    DhikrGroup(
        "أذكار بعد الصلاة", "أذكار تقال بعد السلام",
        listOf(
            DhikrEntry("p1", "أَسْتَغْفِرُ اللَّهَ", "ثلاث مرات", 3),
            DhikrEntry("p2", "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", "مرة واحدة", 1),
            DhikrEntry("p3", "سُبْحَانَ اللَّهِ", "ثلاث وثلاثون مرة", 33),
            DhikrEntry("p4", "الْحَمْدُ لِلَّهِ", "ثلاث وثلاثون مرة", 33),
            DhikrEntry("p5", "اللَّهُ أَكْبَرُ", "أربع وثلاثون مرة", 34)
        )
    ),
    DhikrGroup(
        "أذكار متنوعة", "أذكار قصيرة في يومك",
        listOf(
            DhikrEntry("d1", "لَا إِلَهَ إِلَّا اللَّهُ", "ذكر عظيم", 100),
            DhikrEntry("d2", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", "استغفار", 100),
            DhikrEntry("d3", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "الصلاة على النبي ﷺ", 10)
        )
    )
)

@Composable
internal fun AdhkarLibraryScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("anis_adhkar_progress", 0) }
    val counts = remember {
        mutableStateMapOf<String, Int>().apply {
            dhikrGroups.flatMap { it.entries }.forEach { entry ->
                val saved = preferences.getInt(entry.id, 0)
                if (saved > 0) put(entry.id, saved.coerceAtMost(entry.target))
            }
        }
    }
    fun saveCount(id: String, value: Int) {
        counts[id] = value
        preferences.edit().putInt(id, value).apply()
    }
    val selectedIndex = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val group = dhikrGroups[selectedIndex.intValue]
    val completed = group.entries.count { (counts[it.id] ?: 0) >= it.target }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("وِردك اليومي", color = ink, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text("لحظات قصيرة… وأثر جميل في يومك", color = muted, fontSize = 13.sp)
                }
                androidx.compose.material3.Surface(color = primary.copy(alpha = .12f), shape = RoundedCornerShape(18.dp)) {
                    Text("أنيس", color = primary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = primary), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(primary, primary.copy(red = (primary.red * .78f).coerceIn(0f, 1f)), Color(0xFF123C35)))).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("﴿ وَاذْكُرُوا اللَّهَ كَثِيرًا ﴾", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text("اجعل للذكر موعداً جميلاً في يومك", color = Color.White.copy(alpha = .82f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = .22f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إنجاز هذا الورد", color = Color.White, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("$completed / " + group.entries.size, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = { completed.toFloat() / group.entries.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = Color.White, trackColor = Color.White.copy(alpha = .22f))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dhikrGroups.forEachIndexed { index, item ->
                    FilterChip(selected = selectedIndex.intValue == index, onClick = { selectedIndex.intValue = index }, label = { Text(item.title.removePrefix("أذكار ").removePrefix("أذكار")) })
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(group.title, color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(group.subtitle, color = muted, fontSize = 12.sp)
            }
        }
        items(group.entries, key = { it.id }) { entry ->
            val count = counts[entry.id] ?: 0
            val done = count >= entry.target
            Card(Modifier.fillMaxWidth().animateContentSize(), colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(25.dp), border = androidx.compose.foundation.BorderStroke(1.dp, primary.copy(alpha = if (done) .28f else .10f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Surface(color = primary.copy(alpha = .10f), shape = RoundedCornerShape(12.dp)) {
                            Text("ذِكر", color = primary, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(if (done) "اكتمل ✓" else entry.virtue, color = if (done) primary else muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(entry.text, Modifier.fillMaxWidth(), color = ink, fontSize = 22.sp, lineHeight = 42.sp, textAlign = TextAlign.Center)
                    LinearProgressIndicator(progress = { (count.toFloat() / entry.target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = primary, trackColor = primary.copy(alpha = .10f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("$count / " + entry.target, color = primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("مرات التكرار", color = muted, fontSize = 10.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { saveCount(entry.id, 0) }) { Text("إعادة", color = muted) }
                        Button(onClick = { saveCount(entry.id, (count + 1).coerceAtMost(entry.target)) }, enabled = !done, colors = ButtonDefaults.buttonColors(containerColor = primary), shape = RoundedCornerShape(15.dp)) {
                            Text(if (done) "تمّ الورد" else "سبّح  +")
                        }
                    }
                }
            }
        }
        item { Text("الأذكار وأعداد التكرار تحتاج دائماً إلى مراجعة مصدر موثوق.", color = muted, fontSize = 10.sp, lineHeight = 16.sp) }
    }
}
