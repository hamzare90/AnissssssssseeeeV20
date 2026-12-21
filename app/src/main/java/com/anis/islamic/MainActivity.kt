package com.anis.islamic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Emerald = Color(0xFF0D7665)
private val Gold = Color(0xFFD6B675)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AnisApp() }
    }
}

@Composable
private fun AnisApp() {
    var dark by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    val background = if (dark) Color(0xFF101916) else Color(0xFFF5F7F4)
    val surface = if (dark) Color(0xFF1B2722) else Color.White
    val foreground = if (dark) Color(0xFFEAF1EC) else Color(0xFF1B2923)
    val muted = if (dark) Color(0xFFAABBB0) else Color(0xFF718078)

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            primary = Color(0xFF72C8B1), background = background, surface = surface
        ) else lightColorScheme(
            primary = Emerald, background = background, surface = surface
        )
    ) {
        Scaffold(
            containerColor = background,
            bottomBar = {
                NavigationBar(containerColor = surface) {
                    val items = listOf(
                        Triple("الرئيسية", Icons.Rounded.Home, 0),
                        Triple("القرآن", Icons.Rounded.MenuBook, 1),
                        Triple("الأذكار", Icons.Rounded.AutoAwesome, 2),
                        Triple("المزيد", Icons.Rounded.GridView, 3)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("السلام عليكم", color = muted, fontSize = 14.sp)
                            Text("مرحباً بك في أنيس", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = CircleShape, color = surface, onClick = { dark = !dark }) {
                            Icon(
                                if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "تغيير المظهر",
                                tint = foreground,
                                modifier = Modifier.padding(12.dp).size(22.dp)
                            )
                        }
                    }
                }
                item {
                    Box(
                        Modifier.fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF0D7665), Color(0xFF174B42))),
                                RoundedCornerShape(26.dp)
                            ).padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("وَاذْكُر رَّبَّكَ كَثِيرًا", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("اجعل يومك عامراً بذكر الله", color = Color(0xFFD7E9E1), fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("ابدأ رحلتك", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Rounded.ArrowBack, contentDescription = null, tint = Gold)
                            }
                        }
                    }
                }
                item {
                    SectionTitle("مواقيت الصلاة", "عرض الكل", foreground)
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = surface)) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الصلاة القادمة", color = muted, fontSize = 12.sp)
                                Text("المغرب", color = foreground, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("--:--", color = Emerald, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                                Text("اضبط موقعك لمعرفة الوقت", color = muted, fontSize = 10.sp)
                            }
                        }
                    }
                }
                item {
                    SectionTitle("رفيق عبادتك", "استكشف", foreground)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureRow("القرآن الكريم", "تلاوة وتدبر واستماع", Icons.Rounded.MenuBook, surface, foreground, muted) { selected = 1 }
                        FeatureRow("الأذكار اليومية", "أذكار الصباح والمساء", Icons.Rounded.AutoAwesome, surface, foreground, muted) { selected = 2 }
                        FeatureRow("السبحة الإلكترونية", "أكثر من ذكر الله", Icons.Rounded.Fingerprint, surface, foreground, muted) { selected = 3 }
                        FeatureRow("اتجاه القبلة", "اعرف اتجاه القبلة", Icons.Rounded.Explore, surface, foreground, muted) { selected = 3 }
                    }
                }
                item {
                    Text(
                        "أنيس • رفيقك إلى الطمأنينة",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        color = muted, textAlign = TextAlign.Center, fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(action, color = Emerald, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun FeatureRow(
    title: String, subtitle: String, icon: ImageVector,
    surface: Color, foreground: Color, muted: Color, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(surface, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).background(Emerald.copy(alpha = 0.12f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Emerald, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = muted, fontSize = 12.sp)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = muted)
    }
}
