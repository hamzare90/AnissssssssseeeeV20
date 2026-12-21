package com.anis.islamic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val Emerald = Color(0xFF087F68)
private val EmeraldDark = Color(0xFF075747)
private val Gold = Color(0xFFD9B978)
private val LightCanvas = Color(0xFFF5F7F4)
private val DarkCanvas = Color(0xFF101916)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AnisApp() }
    }
}

private data class NavItem(val title: String, val icon: ImageVector)
private data class Prayer(val name: String, val time: String, val icon: ImageVector)

@Composable
private fun AnisApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("anis_settings", 0) }
    var dark by remember { mutableStateOf(preferences.getBoolean("dark_mode", false)) }
    fun toggleTheme() {
        dark = !dark
        preferences.edit().putBoolean("dark_mode", dark).apply()
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val canvas = if (dark) DarkCanvas else LightCanvas
    val surface = if (dark) Color(0xFF1B2822) else Color.White
    val ink = if (dark) Color(0xFFEAF2ED) else Color(0xFF17251F)
    val muted = if (dark) Color(0xFFA5B7AC) else Color(0xFF718078)
    val primary = if (dark) Color(0xFF79CDB5) else Emerald
    val navItems = listOf(
        NavItem("الرئيسية", Icons.Rounded.Home),
        NavItem("القرآن", Icons.Rounded.MenuBook),
        NavItem("الأذكار", Icons.Rounded.AutoAwesome),
        NavItem("المزيد", Icons.Rounded.GridView)
    )

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            primary = primary, background = canvas, surface = surface,
            onBackground = ink, onSurface = ink
        ) else lightColorScheme(
            primary = primary, background = canvas, surface = surface,
            onBackground = ink, onSurface = ink
        )
    ) {
        Scaffold(
            containerColor = canvas,
            bottomBar = {
                // Frosted-glass navigation dock: translucent layers + a fine highlight stroke.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    surface.copy(alpha = if (dark) 0.88f else 0.82f),
                                    surface.copy(alpha = if (dark) 0.72f else 0.68f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            if (dark) Color.White.copy(alpha = 0.13f) else Emerald.copy(alpha = 0.13f),
                            RoundedCornerShape(27.dp)
                        )
                ) {
                    NavigationBar(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Color.Transparent,
                        contentColor = primary,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val active = selectedTab == index
                            NavigationBarItem(
                                selected = active,
                                onClick = { selectedTab = index },
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) primary.copy(alpha = 0.14f) else Color.Transparent)
                                            .padding(horizontal = 13.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            item.icon,
                                            contentDescription = item.title,
                                            modifier = Modifier.size(if (active) 23.dp else 21.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        item.title,
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = primary,
                                    selectedTextColor = primary,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = muted,
                                    unselectedTextColor = muted
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.fillMaxSize().padding(padding),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "main_tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(dark, { toggleTheme() }, surface, ink, muted, primary, { selectedTab = it })
                    1 -> QuranScreen(surface, ink, muted, primary)
                    2 -> AdhkarScreen(surface, ink, muted, primary)
                    else -> MoreScreen(dark, { toggleTheme() }, surface, ink, muted, primary)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    dark: Boolean, onTheme: () -> Unit, surface: Color, ink: Color,
    muted: Color, primary: Color, onNavigate: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("السلام عليكم ورحمة الله", color = muted, fontSize = 13.sp)
                    Text("أهلاً بك في أنيس", color = ink, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                    Text("رفيقك في رحلتك الإيمانية", color = primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                CircleIconButton(if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, "تغيير المظهر", surface, ink, onTheme)
                Spacer(Modifier.width(8.dp))
                CircleIconButton(Icons.Rounded.NotificationsNone, "الإشعارات", surface, ink) { }
            }
        }
        item { DailyVerseCard() }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                SectionHeader("مواقيت الصلاة", "عرض التفاصيل  ‹", ink, muted)
                PrayerSummaryCard(surface, ink, muted, primary)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                SectionHeader("رحلتك الإيمانية", "اكتشف المزيد", ink, muted)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    QuickAction("القرآن الكريم", Icons.Rounded.MenuBook, Color(0xFF16836B), Modifier.weight(1f)) { onNavigate(1) }
                    QuickAction("الأذكار", Icons.Rounded.AutoAwesome, Color(0xFFB18A4D), Modifier.weight(1f)) { onNavigate(2) }
                    QuickAction("السبحة", Icons.Rounded.Fingerprint, Color(0xFF637DA6), Modifier.weight(1f)) { onNavigate(3) }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("تابع من حيث وصلت", "متابعة", ink, muted)
                FeatureRow("آخر قراءة", "سورة الرحمن • أكمل تلاوتك", Icons.Rounded.BookmarkBorder, surface, ink, muted, primary) { onNavigate(1) }
                FeatureRow("أذكار الصباح", "ابدأ يومك بذكر الله وطمأنينة القلب", Icons.Rounded.WbSunny, surface, ink, muted, primary) { onNavigate(2) }
            }
        }
        item {
            Text("أنيس  •  سكينة تلازم يومك", Modifier.fillMaxWidth().padding(top = 3.dp), color = muted, textAlign = TextAlign.Center, fontSize = 11.sp)
        }
    }
}

@Composable
private fun DailyVerseCard() {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0D806B), Color(0xFF06483F), Color(0xFF092E2A))))
            .border(1.dp, Gold.copy(alpha = 0.42f), RoundedCornerShape(30.dp))
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).padding(15.dp).size(116.dp)
                .border(1.dp, Gold.copy(alpha = 0.20f), CircleShape)
        )
        Box(
            Modifier.align(Alignment.TopEnd).padding(31.dp).size(86.dp)
                .border(1.dp, Gold.copy(alpha = 0.17f), CircleShape)
        )
        Column(
            Modifier.fillMaxWidth().heightIn(min = 258.dp).padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Gold.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Gold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("وَرْدُ اليَوْم", color = Color(0xFFF3E3BE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("✦", color = Gold.copy(alpha = .85f), fontSize = 22.sp)
            }
            Text(
                "فَاذْكُرُونِي أَذْكُرْكُمْ",
                color = Color.White, fontSize = 32.sp, lineHeight = 50.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)
            )
            Text("سورة البقرة  •  الآية ١٥٢", color = Color(0xFFD8E9E1), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            HorizontalDivider(color = Color.White.copy(alpha = .19f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("اجعل للقرآن نصيباً من يومك", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Surface(color = Gold, shape = CircleShape) {
                    Icon(Icons.Rounded.ArrowBack, null, tint = Color(0xFF183C32), modifier = Modifier.padding(8.dp).size(16.dp))
                }
            }
        }
    }
}
@Composable
private fun PrayerSummaryCard(surface: Color, ink: Color, muted: Color, primary: Color) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("anis_prayer", 0) }
    val city = remember { prefs.getString("city", "Casablanca") ?: "Casablanca" }
    val country = remember { prefs.getString("country", "Morocco") ?: "Morocco" }
    var times by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(city, country) {
        loading = true
        failed = false
        try {
            times = withContext(Dispatchers.IO) {
                val url = "https://api.aladhan.com/v1/timingsByCity?city=${URLEncoder.encode(city, "UTF-8")}&country=${URLEncoder.encode(country, "UTF-8")}&method=3"
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 15000
                }
                try {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(response)
                    if (root.optInt("code") != 200) throw IllegalStateException("Prayer API error")
                    val data = root.getJSONObject("data").getJSONObject("timings")
                    listOf("الفجر" to "Fajr", "الظهر" to "Dhuhr", "العصر" to "Asr", "المغرب" to "Maghrib", "العشاء" to "Isha")
                        .associate { (name, key) -> name to data.optString(key).substringBefore(" ") }
                } finally { connection.disconnect() }
            }
        } catch (_: Exception) {
            failed = true
        } finally { loading = false }
    }
    val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    val icons = listOf(Icons.Rounded.DarkMode, Icons.Rounded.WbSunny, Icons.Rounded.WbCloudy, Icons.Rounded.NightsStay, Icons.Rounded.Bedtime)
    val now = LocalTime.now()
    val next = names.firstOrNull { name ->
        val value = times[name]?.let { runCatching { LocalTime.parse(it, DateTimeFormatter.ofPattern("HH:mm")) }.getOrNull() }
        value != null && value.isAfter(now)
    } ?: "الفجر"
    Card(
        modifier = Modifier.border(1.dp, primary.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = surface.copy(alpha = 0.78f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("الصلاة القادمة", color = muted, fontSize = 13.sp)
                    Text(
                        when {
                            loading -> "جارٍ تحميل المواقيت…"
                            failed -> "تعذر تحميل المواقيت"
                            times.isEmpty() -> "مواقيت $city"
                            else -> "$next • ${times[next] ?: "--:--"}"
                        },
                        color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold
                    )
                    Text("$city، $country", color = muted, fontSize = 11.sp)
                }
                Surface(color = primary.copy(alpha = 0.11f), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Rounded.AccessTime, null, tint = primary, modifier = Modifier.padding(12.dp).size(22.dp))
                }
            }
            HorizontalDivider(color = muted.copy(alpha = 0.15f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                names.forEachIndexed { index, name ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icons[index], null, tint = if (name == next && !failed) primary else muted, modifier = Modifier.size(19.dp))
                        Text(name, color = ink, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        Text(times[name] ?: "--:--", color = muted, fontSize = 10.sp)
                    }
                }
            }
            if (failed) Text("افتح «المزيد ← مواقيت الصلاة» وحدد مدينتك أو تحقق من الإنترنت.", color = muted, fontSize = 10.sp)
        }
    }
}
@Composable
private fun QuranScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    QuranBrowserScreen(surface, ink, muted, primary)
}

@Composable
private fun AdhkarScreen(surface: Color, ink: Color, muted: Color, primary: Color) {
    AdhkarLibraryScreen(surface, ink, muted, primary)
}

@Composable
private fun MoreScreen(dark: Boolean, onTheme: () -> Unit, surface: Color, ink: Color, muted: Color, primary: Color) {
    var page by remember { mutableStateOf("home") }
    val context = LocalContext.current
    val tasbeehPrefs = remember { context.getSharedPreferences("anis_tasbeeh", 0) }
    var count by remember { mutableIntStateOf(tasbeehPrefs.getInt("count", 0)) }
    fun updateCount(value: Int) {
        count = value.coerceAtLeast(0)
        tasbeehPrefs.edit().putInt("count", count).apply()
    }
    val scale by animateFloatAsState(if (count > 0) 1.04f else 1f, label = "counter_scale")
    if (page != "home") {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { page = "home" }) { Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = primary) }
                Text(when (page) {
                    "prayer" -> "مواقيت الصلاة"
                    "qibla" -> "اتجاه القبلة"
                    "duas" -> "الأدعية القرآنية"
                    else -> "التقويم الهجري"
                }, color = ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            when (page) {
                "prayer" -> PrayerTimesScreen(surface, ink, muted, primary)
                "qibla" -> QiblaScreen(surface, ink, muted, primary)
                "duas" -> DuasScreen(surface, ink, muted, primary)
                "calendar" -> HijriCalendarScreen(surface, ink, muted, primary)
            }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("المزيد", color = ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("أدواتك اليومية في أنيس", color = muted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("السبحة الإلكترونية", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(count.toString(), color = primary, fontSize = 42.sp, fontWeight = FontWeight.Bold, modifier = Modifier.scale(scale))
                    Button(onClick = { updateCount(count + 1) }, colors = ButtonDefaults.buttonColors(containerColor = primary), shape = CircleShape) {
                        Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("تسبيح")
                    }
                    TextButton(onClick = { updateCount(0) }) { Text("إعادة التصفير", color = muted) }
                }
            }
        }
        item { FeatureRow("مواقيت الصلاة", "مواقيت مدينتك والتاريخ الهجري", Icons.Rounded.AccessTime, surface, ink, muted, primary) { page = "prayer" } }
        item { FeatureRow("اتجاه القبلة", "حساب اتجاه الكعبة من إحداثياتك", Icons.Rounded.Explore, surface, ink, muted, primary) { page = "qibla" } }
        item { FeatureRow("الأدعية القرآنية", "أدعية من القرآن مع المراجع والمفضلة", Icons.Rounded.FavoriteBorder, surface, ink, muted, primary) { page = "duas" } }
        item { FeatureRow("التقويم الهجري", "التاريخ الهجري والميلادي", Icons.Rounded.CalendarMonth, surface, ink, muted, primary) { page = "calendar" } }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(surface).clickable { onTheme() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, null, tint = primary)
                Spacer(Modifier.width(12.dp))
                Text(if (dark) "الوضع الفاتح" else "الوضع الداكن", color = ink, modifier = Modifier.weight(1f))
                Switch(checked = dark, onCheckedChange = { onTheme() })
            }
        }
    }
}
@Composable
private fun SectionHeader(title: String, trailing: String, ink: Color, muted: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(trailing, color = muted, fontSize = 11.sp)
    }
}

@Composable
private fun CircleIconButton(icon: ImageVector, description: String, surface: Color, ink: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = surface, shadowElevation = 1.dp) {
        Icon(icon, contentDescription = description, tint = ink, modifier = Modifier.padding(12.dp).size(21.dp))
    }
}

@Composable
private fun QuickAction(title: String, icon: ImageVector, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val pressedScale by animateFloatAsState(1f, label = "quick_action_scale")
    Card(
        modifier = modifier.scale(pressedScale).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = tint.copy(alpha = 0.10f))
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(25.dp))
            Text(title, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FeatureRow(
    title: String, subtitle: String, icon: ImageVector, surface: Color,
    ink: Color, muted: Color, primary: Color, onClick: () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(surface)
            .clickable(onClick = onClick).animateContentSize()
            .background(Brush.linearGradient(listOf(surface.copy(alpha = 0.88f), surface.copy(alpha = 0.68f))))
            .border(1.dp, primary.copy(alpha = 0.10f), RoundedCornerShape(19.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(45.dp).clip(RoundedCornerShape(14.dp)).background(primary.copy(alpha = 0.11f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = muted, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = muted)
    }
}
