package com.anis.islamic

import android.media.MediaPlayer

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class QuranSurah(
    val number: Int,
    val name: String,
    val englishName: String,
    val revelationType: String,
    val ayahCount: Int
)

private data class QuranAyah(val numberInSurah: Int, val text: String)

@Composable
internal fun QuranBrowserScreen(
    surface: androidx.compose.ui.graphics.Color,
    ink: androidx.compose.ui.graphics.Color,
    muted: androidx.compose.ui.graphics.Color,
    primary: androidx.compose.ui.graphics.Color
) {
    var surahs by remember { mutableStateOf<List<QuranSurah>>(emptyList()) }
    var selected by remember { mutableStateOf<QuranSurah?>(null) }
    var ayahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("anis_quran_reader", 0) }
    var bookmarkedAyahs by remember { mutableStateOf(preferences.getStringSet("bookmarked_ayahs", emptySet())?.toSet() ?: emptySet()) }
    var savedSurahNumber by remember { mutableStateOf(preferences.getInt("last_surah", 0)) }
    val readingListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val reciters = listOf("مشاري العفاسي" to "ar.alafasy", "عبدالباسط عبدالصمد" to "ar.abdulbasitmurattal", "محمود خليل الحصري" to "ar.husary")
    var reciterIndex by remember { mutableIntStateOf(0) }
    var reciterMenuExpanded by remember { mutableStateOf(false) }
    var isPreparingAudio by remember { mutableStateOf(false) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var audioMessage by remember { mutableStateOf("اختر القارئ ثم اضغط تشغيل") }
    val playerRef = remember { androidx.compose.runtime.mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            playerRef.value?.release()
            playerRef.value = null
        }
    }
    val scope = rememberCoroutineScope()

    fun playSurahAudio(surah: QuranSurah) {
        playerRef.value?.release()
        isPlayingAudio = false
        isPreparingAudio = true
        audioMessage = "جارٍ تجهيز التلاوة…"
        val mediaPlayer = MediaPlayer()
        playerRef.value = mediaPlayer
        try {
            val edition = reciters[reciterIndex].second
            mediaPlayer.setDataSource("https://cdn.islamic.network/quran/audio-surah/128/$edition/${surah.number}.mp3")
            mediaPlayer.setOnPreparedListener { prepared ->
                isPreparingAudio = false
                isPlayingAudio = true
                audioMessage = "تلاوة ${reciters[reciterIndex].first}"
                prepared.start()
            }
            mediaPlayer.setOnCompletionListener {
                isPlayingAudio = false
                audioMessage = "اكتملت التلاوة"
            }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                isPreparingAudio = false
                isPlayingAudio = false
                audioMessage = "تعذر تشغيل الصوت. تحقق من اتصال الإنترنت."
                true
            }
            mediaPlayer.prepareAsync()
        } catch (_: Exception) {
            mediaPlayer.release()
            playerRef.value = null
            isPreparingAudio = false
            audioMessage = "تعذر تشغيل التلاوة. حاول مرة أخرى."
        }
    }

    fun loadSurahs() {
        scope.launch {
            loading = true
            error = null
            try {
                surahs = withContext(Dispatchers.IO) { fetchSurahs() }
            } catch (_: Exception) {
                error = "تعذر تحميل فهرس السور. تحقق من اتصال الإنترنت ثم أعد المحاولة."
            } finally {
                loading = false
            }
        }
    }

    fun loadSurah(surah: QuranSurah) {
        selected = surah
        savedSurahNumber = surah.number
        preferences.edit().putInt("last_surah", surah.number).putInt("last_ayah_${surah.number}", 1).apply()
        ayahs = emptyList()
        scope.launch {
            loading = true
            error = null
            try {
                ayahs = withContext(Dispatchers.IO) { fetchAyahs(surah.number) }
            } catch (_: Exception) {
                error = "تعذر تحميل السورة. تحقق من اتصال الإنترنت ثم أعد المحاولة."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(reload) {
        if (surahs.isEmpty() && selected == null) loadSurahs()
    }

    LaunchedEffect(selected?.number, ayahs.size) {
        val activeSurah = selected
        if (activeSurah != null && ayahs.isNotEmpty()) {
            val savedIndex = preferences.getInt("last_ayah_${activeSurah.number}", 1)
            readingListState.scrollToItem(savedIndex.coerceIn(1, ayahs.size))
        }
    }

    LaunchedEffect(selected?.number, ayahs.size) {
        val activeSurah = selected
        if (activeSurah != null && ayahs.isNotEmpty()) {
            snapshotFlow { readingListState.firstVisibleItemIndex }.collect { index ->
                if (index > 0) preferences.edit().putInt("last_ayah_${activeSurah.number}", index).apply()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                IconButton(onClick = {
                    selected = null
                    ayahs = emptyList()
                    error = null
                }) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = "العودة")
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    selected?.name ?: "القرآن الكريم",
                    color = ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (selected == null) "فهرس السور • المصحف الشريف"
                    else "${selected?.englishName} • ${selected?.ayahCount} آية",
                    color = muted,
                    fontSize = 12.sp
                )
            }
            if (selected == null) {
                IconButton(onClick = { loadSurahs() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = primary)
                }
            }
        }

        if (selected == null) {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                    .border(1.dp, Color(0xFFD9B978).copy(alpha = .48f), RoundedCornerShape(28.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF0C806A), Color(0xFF075044), Color(0xFF092F2A))))
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("۞", color = Color(0xFFD9B978), fontSize = 27.sp)
                    Text("الْقُرْآنُ الْكَرِيم", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("نُورٌ لِلْقُلُوبِ وَهُدًى لِلْحَيَاة", color = Color(0xFFE1EEE8), fontSize = 12.sp)
                    Text("١١٤ سورة  •  ابدأ رحلتك مع كتاب الله", color = Color(0xFFD9B978), fontSize = 11.sp)
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                singleLine = true, shape = RoundedCornerShape(18.dp),
                placeholder = { Text("ابحث باسم السورة أو رقمها") },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = primary, unfocusedBorderColor = muted.copy(alpha = .3f), focusedTextColor = ink, unfocusedTextColor = ink, cursorColor = primary)
            )
        }

        if (selected == null && savedSurahNumber > 0) {
            surahs.firstOrNull { it.number == savedSurahNumber }?.let { lastRead ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp), colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("متابعة القراءة", color = ink, fontWeight = FontWeight.Bold)
                            Text("سورة ${lastRead.name} • الآية ${preferences.getInt("last_ayah_${lastRead.number}", 1)}", color = muted, fontSize = 11.sp)
                        }
                        Button(onClick = { loadSurah(lastRead) }) { Text("متابعة") }
                    }
                }
            }
        }

        if (loading) {
            Column(
                Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(color = primary)
                Text("جارٍ تحميل بيانات المصحف…", color = muted, fontSize = 12.sp)
            }
        }

        error?.let {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = surface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(it, color = ink, fontSize = 13.sp)
                    Button(onClick = {
                        if (selected == null) loadSurahs() else selected?.let { s -> loadSurah(s) }
                    }) { Text("إعادة المحاولة") }
                }
            }
        }

        if (selected == null) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp, end = 20.dp, bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(surahs.filter { it.name.contains(query.trim(), ignoreCase = true) || it.englishName.contains(query.trim(), ignoreCase = true) || it.number.toString() == query.trim() }, key = { it.number }) { surah ->
                    Card(
                        Modifier.fillMaxWidth().animateContentSize()
                            .border(1.dp, primary.copy(alpha = .10f), RoundedCornerShape(21.dp))
                            .clickable { loadSurah(surah) },
                        colors = CardDefaults.cardColors(containerColor = surface.copy(alpha = .96f)),
                        shape = RoundedCornerShape(21.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Surface(color = primary.copy(alpha = .10f), shape = RoundedCornerShape(12.dp)) {
                                Text("%03d".format(surah.number), color = primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), fontSize = 11.sp)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(surah.name, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${surah.ayahCount} آية • ${if (surah.revelationType == "Meccan") "مكية" else "مدنية"}",
                                    color = muted,
                                    fontSize = 11.sp
                                )
                            }
                            Text(surah.englishName, color = muted, fontSize = 10.sp)
                        }
                    }
                }
                if (!loading && surahs.isEmpty() && error == null) {
                    item { Text("لا توجد بيانات لعرضها حالياً.", color = muted) }
                }
            }
        } else {
            selected?.let { activeSurah ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp), colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("استماع إلى السورة", color = ink, fontWeight = FontWeight.Bold)
                                Text(audioMessage, color = muted, fontSize = 11.sp)
                            }
                            TextButton(onClick = { reciterMenuExpanded = true }) { Text(reciters[reciterIndex].first, color = primary) }
                            DropdownMenu(expanded = reciterMenuExpanded, onDismissRequest = { reciterMenuExpanded = false }) {
                                reciters.forEachIndexed { index, reciter ->
                                    DropdownMenuItem(text = { Text(reciter.first) }, onClick = {
                                        reciterIndex = index
                                        reciterMenuExpanded = false
                                        audioMessage = "تم اختيار ${reciter.first}"
                                    })
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = {
                                if (isPlayingAudio) {
                                    playerRef.value?.pause()
                                    isPlayingAudio = false
                                    audioMessage = "تم إيقاف التلاوة مؤقتاً"
                                } else playSurahAudio(activeSurah)
                            }, enabled = !isPreparingAudio, modifier = Modifier.weight(1f)) {
                                if (isPreparingAudio) CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
                                else Text(if (isPlayingAudio) "إيقاف مؤقت" else "تشغيل التلاوة")
                            }
                            IconButton(onClick = {
                                playerRef.value?.release()
                                playerRef.value = null
                                isPreparingAudio = false
                                isPlayingAudio = false
                                audioMessage = "تم إيقاف التلاوة"
                            }) { Icon(Icons.Rounded.Refresh, contentDescription = "إيقاف الصوت", tint = primary) }
                        }
                    }
                }
            }
            LazyColumn(
                state = readingListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp, end = 20.dp, bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        Modifier.border(1.dp, Color(0xFFD9B978).copy(alpha = .45f), RoundedCornerShape(28.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                                .background(Brush.linearGradient(listOf(Color(0xFF0C806A), Color(0xFF06483F))))
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("سُورَةُ ${selected?.name}", color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${selected?.ayahCount} آية",
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                items(ayahs, key = { it.numberInSurah }) { ayah ->
                    var showTafsir by remember(ayah.numberInSurah) { mutableStateOf(false) }
                    var tafsirText by remember(ayah.numberInSurah) { mutableStateOf<String?>(null) }
                    var tafsirLoading by remember(ayah.numberInSurah) { mutableStateOf(false) }
                    var tafsirError by remember(ayah.numberInSurah) { mutableStateOf(false) }
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            ayah.text,
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            color = ink,
                            fontSize = 23.sp,
                            lineHeight = 43.sp,
                            textAlign = TextAlign.Justify
                        )
                        TextButton(onClick = {
                            showTafsir = !showTafsir
                            if (showTafsir && tafsirText == null && !tafsirLoading && !tafsirError) {
                                tafsirLoading = true
                                scope.launch {
                                    try {
                                        tafsirText = withContext(Dispatchers.IO) {
                                            val result = requestJson("https://api.alquran.cloud/v1/ayah/${selected?.number ?: 1}:${ayah.numberInSurah}/ar.muyassar")
                                            result.getJSONObject("data").getString("text")
                                        }
                                    } catch (_: Exception) {
                                        tafsirError = true
                                    } finally {
                                        tafsirLoading = false
                                    }
                                }
                            }
                        }) {
                            Text(if (showTafsir) "إخفاء التفسير" else "التفسير الميسر", color = primary)
                        }
                        if (showTafsir) {
                            Card(
                                Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = surface),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    when {
                                        tafsirLoading -> "جارٍ تحميل التفسير…"
                                        tafsirError -> "تعذر تحميل التفسير. تحقق من الإنترنت وحاول مجدداً."
                                        else -> tafsirText ?: ""
                                    },
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    color = muted,
                                    fontSize = 14.sp,
                                    lineHeight = 25.sp,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "﴿ ${ayah.numberInSurah} ﴾",
                                Modifier.weight(1f),
                                color = primary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )
                            val bookmarkKey = "${selected?.number ?: 1}:${ayah.numberInSurah}"
                            val isBookmarked = bookmarkedAyahs.contains(bookmarkKey)
                            IconButton(onClick = {
                                val updated = bookmarkedAyahs.toMutableSet()
                                if (isBookmarked) updated.remove(bookmarkKey) else updated.add(bookmarkKey)
                                bookmarkedAyahs = updated
                                preferences.edit().putStringSet("bookmarked_ayahs", updated).apply()
                            }) {
                                Icon(
                                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "إزالة من المحفوظات" else "حفظ الآية",
                                    tint = primary
                                )
                            }
                        }
                        HorizontalDivider(color = muted.copy(alpha = 0.16f))
                    }
                }
            }
        }
    }
}

private fun fetchSurahs(): List<QuranSurah> {
    val root = requestJson("https://api.alquran.cloud/v1/surah")
    val data = root.getJSONArray("data")
    return (0 until data.length()).map { index ->
        val item = data.getJSONObject(index)
        QuranSurah(
            number = item.getInt("number"),
            name = item.getString("name"),
            englishName = item.getString("englishName"),
            revelationType = item.getString("revelationType"),
            ayahCount = item.getInt("numberOfAyahs")
        )
    }
}

private fun fetchAyahs(number: Int): List<QuranAyah> {
    val root = requestJson("https://api.alquran.cloud/v1/surah/$number")
    val data = root.getJSONObject("data").getJSONArray("ayahs")
    return (0 until data.length()).map { index ->
        val item = data.getJSONObject(index)
        QuranAyah(
            numberInSurah = item.getInt("numberInSurah"),
            text = item.getString("text")
        )
    }
}

private fun requestJson(address: String): JSONObject {
    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("Accept", "application/json")
    }
    try {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (code !in 200..299) error("HTTP $code")
        val json = JSONObject(body)
        if (json.optString("status") != "OK") error("Quran service error")
        return json
    } finally {
        connection.disconnect()
    }
}
