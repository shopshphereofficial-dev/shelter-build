package com.utilitynest.pocketai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF080B12)
private val Panel = Color(0xFF111827)
private val Panel2 = Color(0xFF172235)
private val Cyan = Color(0xFF54E6D2)
private val Violet = Color(0xFF9B8CFF)
private val Muted = Color(0xFF8B98AD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketApp() }
    }
}

@Composable
private fun PocketApp() {
    var tab by remember { mutableStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Cyan,
        secondary = Violet, onBackground = Color.White,
        onSurface = Color.White
    )) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Color(0xFF0C121D), contentColor = Muted) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Forum, null) }, label = { Text("Chat") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Memory, null) }, label = { Text("Models") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.Tune, null) }, label = { Text("Settings") })
            }
        }) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (tab) {
                    0 -> ChatScreen()
                    1 -> ModelsScreen()
                    else -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun Header(kicker: String, title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(kicker.uppercase(), color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        trailing()
    }
}

@Composable
private fun ChatScreen() {
    var prompt by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Header("UTILITYNEST  /  PRIVATE AI", "Pocket Studio") {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Panel2), Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Cyan)
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(25.dp)).background(
                    Brush.linearGradient(listOf(Color(0xFF183B43), Color(0xFF29214A)))
                ), Alignment.Center) {
                    Icon(Icons.Rounded.Hub, null, tint = Cyan, modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text("Your AI. Your device.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("A private, offline-first workspace is being built.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Surface(color = Color(0xFF2B2518), shape = RoundedCornerShape(50)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BuildCircle, null, tint = Color(0xFFFFC56B), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("AI engine not connected yet", color = Color(0xFFFFD99A), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("The chat interface is ready. Local inference will be enabled
once the compatible model runtime is integrated and tested.",
                    color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                BasicTextField(value = prompt, onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan),
                    decorationBox = { inner ->
                        Box {
                            if (prompt.isEmpty()) Text("Message your local model…", color = Muted, fontSize = 14.sp)
                            inner()
                        }
                    })
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Offline mode", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    FilledIconButton(onClick = { }, enabled = false,
                        colors = IconButtonDefaults.filledIconButtonColors(disabledContainerColor = Panel2)) {
                        Icon(Icons.Rounded.ArrowUpward, null, tint = Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Messages stay on-device after model setup. No account required.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ModelsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header("LOCAL LIBRARY", "Your models")
        Spacer(Modifier.height(22.dp))
        Surface(color = Panel, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DownloadForOffline, null, tint = Cyan, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("On-device model manager", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Model downloads and verification are next", color = Muted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("No model is bundled in this APK. This keeps the installer small and avoids shipping weights before their commercial-use terms are audited.",
                    color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("PLANNED SUPPORT", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(10.dp))
        FeatureRow(Icons.Rounded.Chat, "Text models", "GGUF / quantized models")
        FeatureRow(Icons.Rounded.Image, "Image generation", "Separate mobile diffusion runtime")
        FeatureRow(Icons.Rounded.VerifiedUser, "Model verification", "Source, checksum and licence details")
        Spacer(Modifier.weight(1f))
        Text("Only models with reviewed usage terms will be listed.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Violet, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(13.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(detail, color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.Lock, null, tint = Muted, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header("PREFERENCES", "Settings")
        Spacer(Modifier.height(22.dp))
        FeatureRow(Icons.Rounded.Shield, "Privacy", "Offline-first by design")
        FeatureRow(Icons.Rounded.Info, "App version", "0.1.0 • Early development build")
        FeatureRow(Icons.Rounded.Policy, "Licences & notices", "Third-party notices will be included")
        Spacer(Modifier.height(16.dp))
        Text("Pocket AI Studio is an independent project. It is not affiliated with or endorsed by PocketPal.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
