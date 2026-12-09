package com.utilitynest.pocketai

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.database.Cursor
import android.provider.MediaStore
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private val Bg = Color(0xFF080B12)
private val Panel = Color(0xFF111827)
private val Panel2 = Color(0xFF172235)
private val Cyan = Color(0xFF54E6D2)
private val Violet = Color(0xFF9B8CFF)
private val Muted = Color(0xFF8B98AD)
private const val MODEL_FILE = "qwen2.5-0.5b-instruct-q4_0.gguf"
private const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_0.gguf"
private const val MODEL_SHA256 = "7671c0c304e6ce5a7fc577bcb12aba01e2c155cc2efd29b2213c95b18edaf6ed"
private val DIFFUSION_FILES = listOf(
    "text_encoder.mnn", "text_encoder.mnn.weight", "tokenizer.mtok",
    "unet.mnn", "unet.mnn.weight", "vae_decoder.mnn", "vae_decoder.mnn.weight"
)
private const val DIFFUSION_BASE = "https://huggingface.co/LlamaPal/Stable-Diffusion-1.5-MNN/resolve/main/"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketApp(this) }
    }
}

private fun modelFile(context: Context): File =
    File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), MODEL_FILE)

private fun diffusionDirectory(context: Context): File =
    File(context.getExternalFilesDir(null), "diffusion").apply { mkdirs() }

private fun diffusionReady(context: Context): Boolean =
    DIFFUSION_FILES.all { File(diffusionDirectory(context), it).let { f -> f.exists() && f.length() > 0L } }

private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n <= 0) break
            digest.update(buffer, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

@Composable
private fun PocketApp(activity: MainActivity) {
    var tab by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Cyan,
        secondary = Violet, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Color(0xFF0C121D), contentColor = Muted) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Forum, null) }, label = { Text("Chat") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Image, null) }, label = { Text("Create") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.Memory, null) }, label = { Text("Models") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 },
                    icon = { Icon(Icons.Rounded.Tune, null) }, label = { Text("Settings") })
            }
        }) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (tab) {
                    0 -> ChatScreen(activity)
                    1 -> ImageScreen(activity)
                    2 -> ModelsScreen(activity)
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
private fun ChatScreen(activity: MainActivity) {
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<Pair<Boolean, String>>() }
    val file = remember { modelFile(activity) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Header("UTILITYNEST / ON-DEVICE AI", "Pocket Studio") {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Panel2), Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Cyan)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(if (file.exists()) Cyan else Muted))
            Spacer(Modifier.width(7.dp))
            Text(if (file.exists()) "Local model file found" else "Download a model in Models to begin",
                color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(74.dp).clip(RoundedCornerShape(24.dp)).background(
                        Brush.linearGradient(listOf(Color(0xFF183B43), Color(0xFF29214A)))
                    ), Alignment.Center) {
                        Icon(Icons.Rounded.Hub, null, tint = Cyan, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Your AI. Your device.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(7.dp))
                    Text("Download the starter model, then chat offline.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(messages) { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (item.first) Arrangement.End else Arrangement.Start) {
                        Surface(color = if (item.first) Color(0xFF173B3A) else Panel,
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 310.dp)) {
                            Text(item.second, Modifier.padding(13.dp), color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
                if (busy) item { Text("Generating on this device…", color = Cyan, fontSize = 12.sp) }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                BasicTextField(value = prompt, onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan),
                    decorationBox = { inner ->
                        Box {
                            if (prompt.isEmpty()) Text("Message your local model…", color = Muted, fontSize = 14.sp)
                            inner()
                        }
                    })
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Offline inference • GGUF", color = Muted, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    FilledIconButton(enabled = !busy && prompt.isNotBlank() && file.exists(), onClick = {
                        val question = prompt.trim()
                        prompt = ""
                        messages.add(true to question)
                        busy = true
                        activity.lifecycleScope.launch {
                            val answer = try {
                                withContext(Dispatchers.IO) {
                                    check(sha256(file) == MODEL_SHA256) { "Model checksum mismatch. Delete and download again." }
                                    val model = Llama.loadModel(
                                        modelPath = file.absolutePath,
                                        config = LlamaConfig(contextSize = 2048, threads = 4)
                                    )
                                    try {
                                        Llama.complete(model, prompt = question,
                                            systemPrompt = "You are a helpful assistant. Reply clearly and concisely.",
                                            maxTokens = 256).text
                                    } finally {
                                        Llama.releaseModel(model)
                                    }
                                }
                            } catch (e: Exception) {
                                "Local inference error: ${e.message ?: "Unknown error"}"
                            }
                            messages.add(false to answer)
                            busy = false
                        }
                    }, colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Cyan, disabledContainerColor = Panel2)) {
                        Icon(Icons.Rounded.ArrowUpward, null,
                            tint = if (!busy && prompt.isNotBlank() && file.exists()) Bg else Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Your prompts and responses are processed locally after model download.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ImageScreen(activity: MainActivity) {
    var prompt by remember { mutableStateOf("") }
    var negative by remember { mutableStateOf("blurry, low quality, distorted, watermark") }
    var downloading by remember { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (diffusionReady(activity)) "Image model ready • offline" else "Image model not downloaded") }
    var progress by remember { mutableIntStateOf(0) }
    var outputPath by remember { mutableStateOf<String?>(null) }
    val modelDir = remember { diffusionDirectory(activity) }
    val ready = remember(status, downloading) { diffusionReady(activity) }
    val bitmap = remember(outputPath) { outputPath?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Header("LOCAL DIFFUSION / OPENCL", "Image Studio") {
            Surface(color = if (ready) Color(0xFF173B32) else Panel2, shape = CircleShape) {
                Text(if (ready) "READY" else "OFFLINE", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = if (ready) Cyan else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Text to image • Stable Diffusion 1.5 • runs on your phone", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp)) {
                Text("WHAT SHOULD I CREATE?", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(10.dp))
                BasicTextField(prompt, { prompt = it }, Modifier.fillMaxWidth().heightIn(min = 92.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Panel2).padding(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 20.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan),
                    decorationBox = { inner -> Box { if (prompt.isEmpty()) Text("A cinematic photo of a snow leopard in the Kashmir mountains, golden-hour light…", color = Muted, fontSize = 13.sp); inner() } })
                Spacer(Modifier.height(12.dp))
                Text("NEGATIVE PROMPT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                BasicTextField(negative, { negative = it }, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(Panel2).padding(11.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("512 × 512", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("10 steps • OpenCL GPU • memory-saving mode", color = Muted, fontSize = 10.sp)
                    }
                    if (downloading || generating) CircularProgressIndicator(progress = { if (generating) progress / 100f else 0.3f },
                        modifier = Modifier.size(27.dp), color = Cyan, strokeWidth = 3.dp)
                }
                Spacer(Modifier.height(10.dp))
                Text(status, color = if (status.contains("failed", true) || status.contains("error", true)) Color(0xFFFF9999) else Cyan,
                    fontSize = 11.sp, lineHeight = 16.sp)
                if (downloading || generating) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { if (generating) progress / 100f else 0.12f },
                        modifier = Modifier.fillMaxWidth(), color = Cyan, trackColor = Panel2)
                }
                Spacer(Modifier.height(12.dp))
                if (!ready) {
                    Button(enabled = !downloading && !generating, onClick = {
                        val free = StatFs(activity.getExternalFilesDir(null)!!.path).availableBytes
                        if (free < 1_500_000_000L) {
                            status = "Not enough free storage. Keep at least 1.5 GB free."
                            return@Button
                        }
                        downloading = true
                        status = "Preparing Stable Diffusion files…"
                        activity.lifecycleScope.launch {
                            var failed = false
                            val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            for ((index, name) in DIFFUSION_FILES.withIndex()) {
                                val target = File(modelDir, name)
                                if (target.exists() && target.length() > 0L) continue
                                status = "Downloading model file ${index + 1}/${DIFFUSION_FILES.size}: $name"
                                val request = DownloadManager.Request(Uri.parse(DIFFUSION_BASE + name))
                                    .setTitle("Pocket AI • Stable Diffusion")
                                    .setDescription("Downloading ${index + 1} of ${DIFFUSION_FILES.size} model files")
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                                    .setAllowedOverMetered(true).setAllowedOverRoaming(false)
                                    .setDestinationInExternalFilesDir(activity, null, "diffusion/$name")
                                val id = manager.enqueue(request)
                                var done = false
                                while (!done) {
                                    val cursor: Cursor? = manager.query(DownloadManager.Query().setFilterById(id))
                                    cursor?.use {
                                        if (it.moveToFirst()) {
                                            when (it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                                                DownloadManager.STATUS_SUCCESSFUL -> done = true
                                                DownloadManager.STATUS_FAILED -> {
                                                    status = "Download failed for $name. Check connection and retry."
                                                    failed = true
                                                    done = true
                                                }
                                                else -> {
                                                    val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                                                    val sofar = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                                                    if (total > 0) status = "Downloading $name • ${(sofar * 100 / total)}%"
                                                }
                                            }
                                        }
                                    }
                                    if (!done) kotlinx.coroutines.delay(1000)
                                }
                                if (failed) break
                            }
                            downloading = false
                            status = if (!failed && diffusionReady(activity)) "Model downloaded. Ready for offline image generation."
                                else if (!failed) "Model download incomplete. Tap download to resume missing files."
                                else status
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)) {
                        Icon(Icons.Rounded.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (downloading) "Downloading…" else "Download image model • ~1.2 GB")
                    }
                } else {
                    Button(enabled = !generating && prompt.isNotBlank(), onClick = {
                        generating = true
                        progress = 0
                        status = "Starting local image generation…"
                        val output = File(activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "pocket_ai_${System.currentTimeMillis()}.jpg")
                        activity.lifecycleScope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    DiffusionEngine.generate(modelDir.absolutePath, prompt.trim(), negative.trim(), output.absolutePath, 10, -1) { p ->
                                        activity.runOnUiThread { progress = p.toIntOrNull()?.coerceIn(0, 100) ?: progress }
                                    }
                                }
                            }
                            generating = false
                            if (result.isSuccess && output.exists() && output.length() > 0L) {
                                outputPath = output.absolutePath
                                progress = 100
                                status = "Image generated on-device • offline"
                            } else {
                                status = "Generation error: ${result.exceptionOrNull()?.message ?: "No image was produced"}"
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)) {
                        Icon(Icons.Rounded.AutoAwesome, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (generating) "Creating image…" else "Generate image")
                    }
                }
            }
        }
        if (bitmap != null) {
            Spacer(Modifier.height(16.dp))
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Image(bitmap, null, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = {
                        val path = outputPath ?: return@OutlinedButton
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, "PocketAI_${System.currentTimeMillis()}.jpg")
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Pocket AI Studio")
                        }
                        val uri = activity.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        if (uri != null) {
                            activity.contentResolver.openOutputStream(uri)?.use { out -> File(path).inputStream().use { it.copyTo(out) } }
                            status = "Saved to Pictures / Pocket AI Studio"
                        } else status = "Could not save image to gallery."
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.SaveAlt, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save to gallery")
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("First download needs internet and about 1.2 GB storage. After all files are downloaded, image generation runs locally. Performance and thermal behaviour still need testing on your iQOO 9.",
            color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        Text("Model: Stable Diffusion 1.5 • MNN 3.6.2 • Apache-2.0 package / CreativeML OpenRAIL-M base-model terms.",
            color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun ModelsScreen(activity: MainActivity) {
    var state by remember { mutableStateOf(if (modelFile(activity).exists()) "Model file detected. Verifying before use." else "Not downloaded") }
    var downloading by remember { mutableStateOf(false) }
    val file = remember { modelFile(activity) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header("LOCAL LIBRARY", "Your models")
        Spacer(Modifier.height(20.dp))
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(17.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, null, tint = Cyan, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Qwen2.5 0.5B Instruct", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("GGUF • Q4_0 • about 429 MB", color = Muted, fontSize = 11.sp)
                    }
                    Surface(color = Color(0xFF173B32), shape = CircleShape) {
                        Text("Apache 2.0", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Cyan, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Small starter model for testing local chat on Android. Download once; inference works offline afterwards.",
                    color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(13.dp))
                Text(state, color = Cyan, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Button(enabled = !downloading && !file.exists(), onClick = {
                    downloading = true
                    state = "Starting Hugging Face download…"
                    val request = DownloadManager.Request(Uri.parse(MODEL_URL))
                        .setTitle("Qwen2.5 0.5B model")
                        .setDescription("Downloading a 429 MB on-device language model")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                        .setAllowedOverMetered(true).setAllowedOverRoaming(false)
                        .setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS, MODEL_FILE)
                    val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val id = manager.enqueue(request)
                    activity.lifecycleScope.launch {
                        var done = false
                        while (!done) {
                            val cursor: Cursor? = manager.query(DownloadManager.Query().setFilterById(id))
                            cursor?.use {
                                if (it.moveToFirst()) {
                                    when (it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                                        DownloadManager.STATUS_SUCCESSFUL -> { state = "Download complete. Verifying SHA-256…"; done = true }
                                        DownloadManager.STATUS_FAILED -> { state = "Download failed. Check internet and retry."; done = true }
                                        else -> {
                                            val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                                            val sofar = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                                            state = if (total > 0) "Downloading… ${(sofar * 100 / total)}%" else "Downloading…"
                                        }
                                    }
                                }
                            }
                            if (!done) kotlinx.coroutines.delay(900)
                        }
                        if (file.exists()) {
                            val valid = withContext(Dispatchers.IO) { sha256(file) == MODEL_SHA256 }
                            state = if (valid) "Verified. Ready for offline chat." else {
                                file.delete()
                                "Checksum failed; corrupt file removed. Retry download."
                            }
                        }
                        downloading = false
                    }
                }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)) {
                    Icon(Icons.Rounded.Download, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (downloading) "Downloading…" else if (file.exists()) "Downloaded" else "Download model")
                }
                if (file.exists()) TextButton(onClick = {
                    file.delete()
                    state = "Model removed from this device."
                }) { Text("Delete local model", color = Color(0xFFFF9A9A)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("IMAGE MODEL", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(7.dp))
        Text(if (diffusionReady(activity)) "Stable Diffusion 1.5 MNN • downloaded • ~1.2 GB" else "Stable Diffusion 1.5 MNN • available in Create tab • ~1.2 GB",
            color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(16.dp))
        Text("MODEL SOURCE & LICENCE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(7.dp))
        Text("Chat: Qwen2.5 0.5B Instruct Q4_0 from Qwen/Hugging Face (Apache-2.0). Image: Stable Diffusion 1.5 converted to MNN format; model package declares Apache-2.0 and the underlying SD 1.5 weights retain CreativeML OpenRAIL-M conditions.",
            color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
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
        }
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header("PREFERENCES", "Settings")
        Spacer(Modifier.height(22.dp))
        FeatureRow(Icons.Rounded.Shield, "Privacy", "Local inference after model download")
        FeatureRow(Icons.Rounded.Info, "App version", "0.3.0 • Local chat + image generation")
        FeatureRow(Icons.Rounded.Policy, "Licences & notices", "llama.cpp wrapper: MIT • Qwen: Apache 2.0 • MNN: Apache 2.0")
        Spacer(Modifier.height(16.dp))
        Text("Pocket AI Studio is an independent project. It is not affiliated with or endorsed by PocketPal.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(10.dp))
        Text("Image generation uses a local Stable Diffusion 1.5 model through MNN. Video generation is not included.",
            color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}
