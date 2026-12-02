package com.transform.tracker

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.screens.*
import com.transform.tracker.ui.theme.LocalAccents
import com.transform.tracker.ui.theme.TransformTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            val dark = when (data.theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT)
                else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            TransformTheme(dark) { AppRoot(vm) }
        }
    }

    override fun onStop() {
        super.onStop()
        vm.flush()
    }
}

enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.WbTwilight),
    FUEL("Fuel", Icons.Rounded.Restaurant),
    COACH("Coach", Icons.Rounded.AutoAwesome),
    PROGRESS("Progress", Icons.Rounded.Insights),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet),
}

/** App-level navigation callbacks handed to screens. */
data class Nav(
    val go: (Tab) -> Unit,
    val openPlan: () -> Unit,
    val openCoachSection: (Int) -> Unit,
)

@Composable
fun AppRoot(vm: AppViewModel, showIntro: Boolean = true, animateBackground: Boolean = true) {
    val data by vm.data.collectAsStateWithLifecycle()
    var intro by rememberSaveable { mutableStateOf(showIntro) }
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var planOpen by rememberSaveable { mutableStateOf(false) }
    var coachSection by rememberSaveable { mutableIntStateOf(0) }
    val timer by vm.timer.collectAsStateWithLifecycle()
    val nav = remember { Nav(go = { tab = it }, openPlan = { planOpen = true }, openCoachSection = { coachSection = it; tab = Tab.COACH }) }

    BackHandler(enabled = planOpen) { planOpen = false }
    BackHandler(enabled = !planOpen && tab != Tab.TODAY) { tab = Tab.TODAY }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground(animate = animateBackground)
        AnimatedContent(
            targetState = when { intro -> 0; !data.onboarded -> 1; else -> 2 },
            transitionSpec = { (fadeIn(tween(600)) + scaleIn(tween(600), 1.04f)) togetherWith (fadeOut(tween(350)) + scaleOut(tween(350), 0.96f)) },
            label = "stage"
        ) { stage ->
            when (stage) {
                0 -> IntroSplash { intro = false }
                1 -> OnboardingScreen(vm)
                else -> Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 5 * dir } + fadeIn(tween(300)) + scaleIn(tween(380), 0.985f))
                                .togetherWith(slideOutHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 5 * dir } + fadeOut(tween(200)))
                        },
                        label = "tabs"
                    ) { t ->
                        Box(Modifier.fillMaxSize().statusBarsPadding()) {
                            when (t) {
                                Tab.TODAY -> TodayScreen(vm, nav)
                                Tab.FUEL -> FuelScreen(vm)
                                Tab.COACH -> CoachScreen(vm, nav, coachSection) { coachSection = it }
                                Tab.PROGRESS -> ProgressScreen(vm)
                                Tab.WALLET -> MoneyScreen(vm)
                            }
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                        AnimatedVisibility(
                            visible = timer != null,
                            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 400f)) { it } + fadeIn(),
                            exit = slideOutVertically(tween(250)) { it } + fadeOut(),
                        ) {
                            var last by remember { mutableStateOf(timer) }
                            if (timer != null) last = timer
                            last?.let { RestTimerPanel(it, onAdd = vm::addTime, onSkip = vm::skipTimer) }
                        }
                        GlassNavBar(tab) { tab = it }
                    }
                    AnimatedVisibility(
                        visible = planOpen,
                        enter = slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it } + fadeIn(),
                        exit = slideOutVertically(tween(320)) { it } + fadeOut(),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            AuroraBackground(animate = false)
                            Box(Modifier.fillMaxSize().statusBarsPadding()) { PlanScreen(vm, onClose = { planOpen = false }) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val a = LocalAccents.current
    GlassPanel(
        Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth().height(68.dp)
            .shadow(24.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f)),
        shape = CircleShape, dense = true,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val w = maxWidth / Tab.entries.size
            val x by animateDpAsState(w * selected.ordinal, spring(dampingRatio = 0.72f, stiffness = 420f), label = "navx")
            Box(
                Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape)
                    .background(Brush.linearGradient(listOf(a.aurora[0].copy(alpha = 0.28f), a.aurora[1].copy(alpha = 0.18f))))
            )
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { t ->
                    val isSel = t == selected
                    val interaction = remember { MutableInteractionSource() }
                    val c by animateColorAsState(if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, label = "navc")
                    val s by animateFloatAsState(if (isSel) 1.12f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "navs")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressScale(interaction, 0.9f)
                            .clickable(interactionSource = interaction, indication = null) { onSelect(t) }
                            .semantics { role = Role.Tab; this.selected = isSel },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (t == Tab.COACH) {
                            Box(Modifier.graphicsLayer { scaleX = s; scaleY = s }) { CoachOrb(24.dp, active = isSel) }
                        } else {
                            Icon(t.icon, null, tint = c, modifier = Modifier.size(23.dp).graphicsLayer { scaleX = s; scaleY = s })
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(t.label, style = MaterialTheme.typography.labelSmall, color = c, maxLines = 1)
                    }
                }
            }
        }
    }
}
