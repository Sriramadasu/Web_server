package com.transform.tracker.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.AppViewModel
import com.transform.tracker.Nav
import com.transform.tracker.Tab
import com.transform.tracker.coach.*
import com.transform.tracker.data.*
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CoachScreen(vm: AppViewModel, nav: Nav, section: Int, onSection: (Int) -> Unit) {
    val busy by vm.aiBusy.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CoachOrb(46.dp, active = busy)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Coach", style = MaterialTheme.typography.headlineMedium)
                Text("Adapts to your logs, check-ins and photos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Segmented(listOf("Insights", "Ask AI", "Photos"), section, onSection)
        Spacer(Modifier.height(12.dp))
        AnimatedContent(section, Modifier.weight(1f), label = "coach",
            transitionSpec = {
                val d = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(320)) { it / 4 * d } + fadeIn(tween(250))) togetherWith (slideOutHorizontally(tween(320)) { -it / 4 * d } + fadeOut(tween(150)))
            }) { s ->
            when (s) {
                0 -> InsightsSection(vm, nav)
                1 -> ChatSection(vm, nav)
                else -> PhotosSection(vm, onAsk = { onSection(1) })
            }
        }
    }
}

// ---------------------------------------------------------------- Insights

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightsSection(vm: AppViewModel, nav: Nav) {
    val data by vm.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val insights = remember(data) { CoachEngine.insights(data) }
    var tipKind by remember { mutableStateOf<InsightKind?>(null) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 130.dp)) {
        if (insights.isEmpty()) item { EmptyNote("You're on track everywhere. Keep logging and new insights will show up here.") }
        items(insights, key = { it.id }) { i ->
            InsightCard(i, Modifier.fillMaxWidth().animateItem(), onAction = {
                when (val act = it.action) {
                    is InsightAction.Apply -> {
                        val ok = vm.applyInsight(it)
                        Toast.makeText(ctx, if (ok) "Plan updated: ${act.suggestion.title}" else "Couldn't apply that", Toast.LENGTH_SHORT).show()
                    }
                    InsightAction.OpenRecipes -> nav.go(Tab.FUEL)
                    InsightAction.OpenCheckIn -> nav.go(Tab.PROGRESS)
                    InsightAction.OpenPhotos -> nav.openCoachSection(2)
                    null -> {}
                }
            }, onDismiss = { vm.dismissInsight(i) })
        }
        item {
            SectionTitle("Tips library")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(tipKind == null, { tipKind = null }, { Text("All") }) }
                items(InsightKind.entries.filter { k -> CoachEngine.tips.any { it.kind == k } }) { k ->
                    FilterChip(tipKind == k, { tipKind = k }, { Text(k.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        leadingIcon = { Icon(k.icon(), null, Modifier.size(16.dp)) })
                }
            }
        }
        items(CoachEngine.tips.filter { tipKind == null || it.kind == tipKind }, key = { "tip-" + it.title }) { t ->
            Box(Modifier.animateItem()) { TipLine(t) }
        }
    }
}

@Composable
private fun TipLine(t: Tip) {
    val c = t.kind.color()
    GlassPanel(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(14.dp)) {
            Icon(t.kind.icon(), null, tint = c, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(t.title, style = MaterialTheme.typography.titleSmall)
                Text(t.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- AI chat

private val quickPrompts = listOf(
    "Review my last week",
    "Should I change my calories?",
    "What should I eat tonight?",
    "Check my skin routine",
    "My lifts feel stuck",
    "Am I on track with savings?",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatSection(vm: AppViewModel, nav: Nav) {
    val data by vm.data.collectAsStateWithLifecycle()
    val key by vm.apiKey.collectAsStateWithLifecycle()
    val busy by vm.aiBusy.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    if (key.isBlank()) { AiSetup(vm); return }

    var input by remember { mutableStateOf("") }
    var attach by remember { mutableStateOf<List<String>>(emptyList()) }
    var picking by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val chat = data.chat
    LaunchedEffect(chat.size, busy) { if (chat.isNotEmpty()) list.animateScrollToItem(chat.size + 1) }

    Column(Modifier.fillMaxSize().imePadding().padding(bottom = 92.dp)) {
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                if (chat.isEmpty()) {
                    GlassPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Ask me anything about your plan", style = MaterialTheme.typography.titleMedium)
                            Text("I see your targets, last 14 days of logs, check-ins and money. Attach a face or body photo and I'll suggest changes you can apply in one tap.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            items(chat, key = { it.id }) { m ->
                Box(Modifier.animateItem()) {
                    if (m.role == "user") UserBubble(vm, m) else AssistantBubble(m) { s ->
                        val ok = vm.applySuggestion(s)
                        Toast.makeText(ctx, if (ok) "Plan updated" else "That value is outside the safe range", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            item { AnimatedVisibility(busy, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) { TypingBubble() } }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { q ->
                AssistChip(onClick = { vm.sendChat(q, attach); attach = emptyList() }, label = { Text(q) }, enabled = !busy)
            }
        }
        if (attach.isNotEmpty()) {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                attach.forEach { id -> PhotoThumb(vm, id, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))) }
                TextButton(onClick = { attach = emptyList() }) { Text("Remove") }
            }
        }
        Spacer(Modifier.height(8.dp))
        GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { picking = true }, enabled = data.photos.isNotEmpty()) { Icon(Icons.Rounded.AddPhotoAlternate, "Attach a progress photo") }
                TextField(
                    input, { input = it }, Modifier.weight(1f),
                    placeholder = { Text("Message your coach") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                    maxLines = 4,
                )
                val a = LocalAccents.current
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(a.aurora[0], a.aurora[1])), alpha = if (input.isBlank() || busy) 0.4f else 1f)
                        .bounceClick { if (input.isNotBlank() && !busy) { vm.sendChat(input, attach); input = ""; attach = emptyList() } }
                        .semantics { contentDescription = "Send" },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ArrowUpward, null, tint = Color(0xFF04211B)) }
            }
        }
    }
    if (picking) PhotoPickerDialog(vm, data.photos, onDismiss = { picking = false }) { attach = listOf(it); picking = false }
}

@Composable
private fun AiSetup(vm: AppViewModel) {
    var key by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassPanel(Modifier.fillMaxWidth(), tint = LocalAccents.current.aurora[2]) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CoachOrb(84.dp, active = true)
                    Spacer(Modifier.height(14.dp))
                    Text("Turn on your AI coach", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text("Powered by Claude. Ask questions, get a weekly review, and send face or body photos for feedback. Every suggestion can be applied to your plan in one tap.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        item {
            AppCard(title = "Connect with your API key", icon = Icons.Rounded.Key, accent = LocalAccents.current.aurora[1]) {
                Text("Create a key at console.anthropic.com → API keys, then paste it here. It's stored only on this phone.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("API key") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = MaterialTheme.shapes.medium)
                Spacer(Modifier.height(12.dp))
                GradientButton("Turn on coach", { vm.setApiKey(key) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.AutoAwesome, enabled = key.trim().length > 20)
            }
        }
        item {
            AppCard(title = "What gets shared", icon = Icons.Rounded.Shield, accent = LocalAccents.current.money) {
                Text("Only when you send a message: a summary of your plan, the last 14 days of logs, check-ins, money totals, and any photo you attach go to Anthropic's API using your key. Nothing is sent in the background. Photos stay in the app's private storage.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UserBubble(vm: AppViewModel, m: ChatMessage) {
    val a = LocalAccents.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Column(
            Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp))
                .background(Brush.linearGradient(listOf(a.aurora[0].copy(alpha = 0.85f), a.aurora[1].copy(alpha = 0.85f))))
                .padding(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            m.photoIds.forEach { PhotoThumb(vm, it, Modifier.size(150.dp).clip(RoundedCornerShape(14.dp))); Spacer(Modifier.height(6.dp)) }
            Text(m.text, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF04211B))
        }
    }
}

@Composable
private fun AssistantBubble(m: ChatMessage, onApply: (PlanSuggestion) -> Unit) {
    val a = LocalAccents.current
    Row(Modifier.fillMaxWidth()) {
        CoachOrb(28.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.widthIn(max = 310.dp)) {
            GlassPanel(shape = RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp), tint = if (m.error) a.danger else null) {
                Text(m.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
            m.suggestions.forEach { s ->
                Spacer(Modifier.height(8.dp))
                GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), tint = a.aurora[0]) {
                    Column(Modifier.padding(12.dp)) {
                        Text(s.area.uppercase(), style = MaterialTheme.typography.labelSmall, color = a.workout)
                        Text(s.title, style = MaterialTheme.typography.titleSmall)
                        Text(s.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        PlanFields.describe(s.field, s.value)?.let { change ->
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(change, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                AnimatedContent(s.applied, label = "ap") { done ->
                                    if (done) Pill("Applied", a.workout, Icons.Rounded.Check)
                                    else Box(Modifier.clip(CircleShape).background(a.workout.copy(alpha = 0.2f)).bounceClick { onApply(s) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)) { Text("Apply", style = MaterialTheme.typography.labelLarge, color = a.workout) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    val inf = rememberInfiniteTransition(label = "typing")
    Row(verticalAlignment = Alignment.CenterVertically) {
        CoachOrb(28.dp, active = true)
        Spacer(Modifier.width(8.dp))
        GlassPanel(shape = RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    val y by inf.animateFloat(0f, -6f, infiniteRepeatable(tween(420, delayMillis = i * 140), RepeatMode.Reverse), label = "d$i")
                    Box(Modifier.offset(y = y.dp).size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Photos

@Composable
fun PhotoThumb(vm: AppViewModel, id: String, modifier: Modifier = Modifier, maxSize: Int = 480) {
    val bmp by produceState<ImageBitmap?>(null, id) { value = withContext(Dispatchers.IO) { vm.photos.load(id, maxSize)?.asImageBitmap() } }
    Box(modifier.background(com.transform.tracker.ui.theme.LocalGlass.current.tile)) {
        Crossfade(bmp, label = "img") { b -> if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@Composable
private fun PhotosSection(vm: AppViewModel, onAsk: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val key by vm.apiKey.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var kind by remember { mutableIntStateOf(0) }
    val kindKey = if (kind == 0) "face" else "body"
    var viewing by remember { mutableStateOf<PhotoEntry?>(null) }
    val cameraFile = remember { File(ctx.cacheDir, "camera").apply { mkdirs() }.let { File(it, "shot.jpg") } }
    val cameraUri = remember { runCatching { FileProvider.getUriForFile(ctx, ctx.packageName + ".files", cameraFile) }.getOrNull() }
    val done: (Boolean) -> Unit = { ok -> Toast.makeText(ctx, if (ok) "Photo saved privately" else "Couldn't read that photo", Toast.LENGTH_SHORT).show() }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok && cameraUri != null) vm.addPhoto(cameraUri, kindKey, done) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) vm.addPhoto(uri, kindKey, done) }
    val photos = data.photos.filter { it.kind == kindKey }.sortedByDescending { it.date }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            AppCard(title = "Progress photo vault", icon = Icons.Rounded.PhotoCamera, accent = LocalAccents.current.skin) {
                Text("Stored only inside Ascend — not in your gallery. Same spot, same light, every 2 weeks.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Segmented(listOf("Face", "Body"), kind, { kind = it })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton("Camera", { if (cameraUri != null) camera.launch(cameraUri) }, Modifier.weight(1f), icon = Icons.Rounded.PhotoCamera)
                    GlassButton("Gallery", { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f).height(54.dp), icon = Icons.Rounded.PhotoLibrary)
                }
            }
        }
        if (photos.size >= 2) item {
            AppCard(title = "Before / after", icon = Icons.Rounded.Compare, accent = LocalAccents.current.aurora[2]) {
                CompareSlider(vm, photos.last(), photos.first())
            }
        }
        if (photos.isEmpty()) item { EmptyNote("No ${kindKey} photos yet.") }
        items(photos.chunked(3), key = { r -> r.joinToString { it.id } }) { row ->
            Row(Modifier.animateItem(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { p ->
                    Box(Modifier.weight(1f).aspectRatio(0.75f).clip(RoundedCornerShape(18.dp)).bounceClick { viewing = p }) {
                        PhotoThumb(vm, p.id, Modifier.fillMaxSize())
                        Text(LocalDate.parse(p.date).format(DateTimeFormatter.ofPattern("d MMM")),
                            style = MaterialTheme.typography.labelSmall, color = Color.White,
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)))).padding(8.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    viewing?.let { p ->
        Dialog(onDismissRequest = { viewing = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f))) {
                PhotoThumb(vm, p.id, Modifier.fillMaxSize().padding(bottom = 120.dp), maxSize = 1600)
                Column(Modifier.align(Alignment.BottomCenter).padding(16.dp).navigationBarsPadding()) {
                    Text("${p.kind.replaceFirstChar { it.uppercase() }} · " + LocalDate.parse(p.date).format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                        style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton(if (key.isBlank()) "Set up AI to analyse" else "Analyse with AI", {
                            if (key.isNotBlank()) vm.analyzePhoto(p.id)
                            viewing = null; onAsk()
                        }, Modifier.weight(1f), icon = Icons.Rounded.AutoAwesome)
                        GlassIconButton(Icons.Rounded.DeleteOutline, "Delete photo", { vm.deletePhoto(p.id); viewing = null }, size = 54.dp, tint = Color.White)
                    }
                }
                IconButton(onClick = { viewing = null }, Modifier.align(Alignment.TopEnd).statusBarsPadding()) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
            }
        }
    }
}

/** Drag the divider to wipe between the first and latest photo. */
@Composable
private fun CompareSlider(vm: AppViewModel, before: PhotoEntry, after: PhotoEntry) {
    var split by remember { mutableFloatStateOf(0.5f) }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(20.dp))) {
        val wPx = constraints.maxWidth.toFloat()
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectHorizontalDragGestures { _, d -> split = (split + d / wPx).coerceIn(0.02f, 0.98f) }
        }) {
            PhotoThumb(vm, after.id, Modifier.fillMaxSize(), 1200)
            PhotoThumb(vm, before.id, Modifier.fillMaxSize().drawWithContent {
                clipRect(right = size.width * split) { this@drawWithContent.drawContent() }
            }, 1200)
            Box(Modifier.fillMaxHeight().width(3.dp).offset { IntOffset((wPx * split).toInt() - 1.5.dp.roundToPx(), 0) }.background(Color.White))
            Box(Modifier.align(Alignment.CenterStart).offset { IntOffset((wPx * split).toInt() - 18.dp.roundToPx(), 0) }
                .size(36.dp).clip(CircleShape).background(Color.White).semantics { contentDescription = "Drag to compare" },
                contentAlignment = Alignment.Center) { Icon(Icons.Rounded.SwapHoriz, null, tint = Color.Black) }
            DateTag(before.date, Modifier.align(Alignment.TopStart))
            DateTag(after.date, Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun DateTag(date: String, modifier: Modifier) {
    Text(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM")), color = Color.White, style = MaterialTheme.typography.labelLarge,
        modifier = modifier.padding(10.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 4.dp))
}

@Composable
private fun PhotoPickerDialog(vm: AppViewModel, photos: List<PhotoEntry>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Attach a photo") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(photos.sortedByDescending { it.date }.chunked(3)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { p ->
                            Box(Modifier.weight(1f).aspectRatio(0.75f).clip(RoundedCornerShape(12.dp)).clickable { onPick(p.id) }) {
                                PhotoThumb(vm, p.id, Modifier.fillMaxSize())
                                Text(p.kind, color = Color.White, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.align(Alignment.BottomStart).background(Color.Black.copy(alpha = 0.5f)).padding(4.dp))
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
