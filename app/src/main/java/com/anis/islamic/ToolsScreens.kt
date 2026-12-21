package com.anis.islamic

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

@Composable
internal fun PrayerTimesScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("anis_prayer", 0) }
    var city by remember { mutableStateOf(prefs.getString("city", "Casablanca") ?: "Casablanca") }
    var country by remember { mutableStateOf(prefs.getString("country", "Morocco") ?: "Morocco") }
    var times by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var hijri by remember { mutableStateOf("") }
    var gregorian by remember { mutableStateOf("") }
    var method by remember { mutableIntStateOf(3) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        if (city.isBlank() || country.isBlank()) { error = "أدخل المدينة والدولة أولاً"; return }
        scope.launch {
            loading = true; error = null
            prefs.edit().putString("city", city.trim()).putString("country", country.trim()).apply()
            try {
                val result = withContext(Dispatchers.IO) {
                    val address = "https://api.aladhan.com/v1/timingsByCity?city=${java.net.URLEncoder.encode(city.trim(), "UTF-8")}&country=${java.net.URLEncoder.encode(country.trim(), "UTF-8")}&method=$method"
                    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15000; readTimeout = 20000
                    }
                    try {
                        val code = connection.responseCode
                        val body = (if (code in 200..299) connection.inputStream else connection.errorStream).bufferedReader().use { it.readText() }
                        if (code !in 200..299) throw IllegalStateException("HTTP $code")
                        val root = JSONObject(body)
                        if (root.optInt("code") != 200) throw IllegalStateException("تعذر جلب المواقيت")
                        val data = root.getJSONObject("data")
                        val raw = data.getJSONObject("timings")
                        val keys = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                        val names = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
                        val values = keys.mapIndexed { i, key -> names[i] to raw.optString(key).substringBefore(" ") }.toMap()
                        val date = data.getJSONObject("date")
                        Triple(values, date.getJSONObject("hijri").optString("date"), date.getJSONObject("gregorian").optString("date"))
                    } finally { connection.disconnect() }
                }
                times = result.first; hijri = result.second; gregorian = result.third
            } catch (_: Exception) {
                error = "تعذر تحميل المواقيت. تحقق من اسم المدينة والإنترنت ثم أعد المحاولة."
            } finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { load() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("مواقيت الصلاة", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("مواقيت يومية حسب المدينة • المصدر: AlAdhan", color = muted, fontSize = 12.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(city, { city = it }, Modifier.fillMaxWidth(), label = { Text("المدينة") }, singleLine = true)
                    OutlinedTextField(country, { country = it }, Modifier.fillMaxWidth(), label = { Text("الدولة") }, singleLine = true)
                    Text("طريقة الحساب", color = muted, fontSize = 12.sp)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) {
                            Text(if (method == 3) "رابطة العالم الإسلامي" else "الهيئة المصرية العامة للمساحة")
                            Icon(Icons.Rounded.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded, { expanded = false }) {
                            DropdownMenuItem(text = { Text("رابطة العالم الإسلامي") }, onClick = { method = 3; expanded = false; load() })
                            DropdownMenuItem(text = { Text("الهيئة المصرية") }, onClick = { method = 5; expanded = false; load() })
                        }
                    }
                    Button(onClick = { load() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Rounded.Refresh, null)
                        Spacer(Modifier.width(8.dp)); Text("تحديث المواقيت")
                    }
                }
            }
        }
        if (hijri.isNotBlank()) item {
            Card(colors = CardDefaults.cardColors(containerColor = primary), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("التاريخ الهجري", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                    Text(hijri, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("الميلادي: $gregorian", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                }
            }
        }
        error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
        times.forEach { (name, time) ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(17.dp)) {
                    Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccessTime, null, tint = primary)
                        Spacer(Modifier.width(12.dp))
                        Text(name, color = ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(time, color = primary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Text("قد تختلف المواقيت حسب طريقة الحساب والجهة المحلية المعتمدة.", color = muted, fontSize = 11.sp) }
    }
}

@Composable
internal fun QiblaScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("anis_qibla", 0) }
    var latitude by remember { mutableStateOf(prefs.getString("lat", "") ?: "") }
    var longitude by remember { mutableStateOf(prefs.getString("lon", "") ?: "") }
    var bearing by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("اتجاه القبلة", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("أدخل إحداثيات موقعك لحساب الاتجاه بدقة.", color = muted, fontSize = 12.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(latitude, { latitude = it }, Modifier.fillMaxWidth(), label = { Text("خط العرض Latitude") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(longitude, { longitude = it }, Modifier.fillMaxWidth(), label = { Text("خط الطول Longitude") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Button(onClick = {
                        val lat = latitude.toDoubleOrNull(); val lon = longitude.toDoubleOrNull()
                        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                            error = "تحقق من الإحداثيات: العرض بين -90 و90 والطول بين -180 و180."
                            bearing = null
                        } else {
                            val phi1 = Math.toRadians(lat); val phi2 = Math.toRadians(21.4225)
                            val delta = Math.toRadians(39.8262 - lon)
                            val y = sin(delta)
                            val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(delta)
                            bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
                            error = null
                            prefs.edit().putString("lat", latitude).putString("lon", longitude).apply()
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("احسب اتجاه القبلة") }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            }
        }
        bearing?.let { angle ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = primary), shape = RoundedCornerShape(26.dp)) {
                    Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Explore, null, tint = Color.White, modifier = Modifier.size(58.dp))
                        Text(String.format(Locale.US, "%.1f°", angle), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                        Text("من اتجاه الشمال الجغرافي مع عقارب الساعة", color = Color.White.copy(alpha = .85f), textAlign = TextAlign.Center, fontSize = 12.sp)
                    }
                }
            }
        }
        item { Text("هذه نتيجة حساب جغرافي وليست بوصلة حية؛ لا تعتمد عليها وحدها دون التحقق من اتجاه الشمال ودقة إحداثياتك.", color = muted, fontSize = 11.sp) }
    }
}

@Composable
internal fun DuasScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    val duas = listOf(
        "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ" to "البقرة • 201",
        "رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي" to "طه • 25–26",
        "رَبِّ زِدْنِي عِلْمًا" to "طه • 114",
        "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً" to "آل عمران • 8",
        "رَبَّنَا ظَلَمْنَا أَنْفُسَنَا وَإِنْ لَمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ" to "الأعراف • 23",
        "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ" to "إبراهيم • 41"
    )
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val prefs = remember { context.getSharedPreferences("anis_duas", 0) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var onlyFavorites by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("الأدعية القرآنية", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("أدعية واردة في القرآن الكريم مع مراجع الآيات.", color = muted, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = !onlyFavorites, onClick = { onlyFavorites = false }, label = { Text("الكل") })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = onlyFavorites, onClick = { onlyFavorites = true }, label = { Text("المفضلة") })
            }
        }
        items(duas.filterIndexed { index, _ -> !onlyFavorites || index.toString() in favorites }) { dua ->
            val index = duas.indexOf(dua)
            Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(21.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(dua.first, color = ink, fontSize = 21.sp, lineHeight = 38.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(dua.second, color = muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(dua.first)) }) { Icon(Icons.Rounded.ContentCopy, "نسخ الدعاء", tint = primary) }
                        IconButton(onClick = {
                            favorites = favorites.toMutableSet().apply {
                                if (index.toString() in this) remove(index.toString()) else add(index.toString())
                            }
                            prefs.edit().putStringSet("favorites", favorites).apply()
                        }) { Icon(if (index.toString() in favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "إضافة للمفضلة", tint = primary) }
                    }
                }
            }
        }
        if (onlyFavorites && favorites.isEmpty()) item { Text("لم تضف أدعية إلى المفضلة بعد.", color = muted) }
    }
}

@Composable
internal fun HijriCalendarScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    val today = remember { LocalDate.now() }
    val hijri = remember { HijrahDate.now() }
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", Locale("ar")) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("التقويم الهجري", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("التاريخ الحالي حسب تقويم الجهاز.", color = muted, fontSize = 12.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = primary), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(42.dp))
                    Text(hijri.toString(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("التاريخ الهجري التقريبي وفق تقويم Android", color = Color.White.copy(alpha = .85f), fontSize = 11.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("التاريخ الميلادي", color = muted, fontSize = 12.sp)
                    Text(today.format(formatter), color = ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { Text("قد يختلف التاريخ الهجري بيوم حسب رؤية الهلال والبلد.", color = muted, fontSize = 11.sp) }
    }
}
