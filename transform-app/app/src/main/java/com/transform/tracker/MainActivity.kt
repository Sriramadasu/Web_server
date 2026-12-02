package com.transform.tracker

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.ui.screens.*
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

private enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Today),
    MEALS("Meals", Icons.Rounded.Restaurant),
    PROGRESS("Progress", Icons.Rounded.Insights),
    MONEY("Money", Icons.Rounded.Savings),
    PLAN("Plan", Icons.Rounded.Tune),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    val timer by vm.timer.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    val selected = t == tab
                    val scale by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.45f), label = "nav")
                    NavigationBarItem(
                        selected = selected,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, t.label, Modifier.size((24 * scale).dp)) },
                        label = { Text(t.label) },
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(bottom = pad.calculateBottomPadding())) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 6 * dir } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 6 * dir } + fadeOut(tween(180)))
                },
                label = "tabs"
            ) { t ->
                val top = pad.calculateTopPadding()
                Box(Modifier.fillMaxSize().padding(top = top)) {
                    when (t) {
                        Tab.TODAY -> TodayScreen(vm, onOpenMeals = { tab = Tab.MEALS })
                        Tab.MEALS -> MealsScreen(vm)
                        Tab.PROGRESS -> ProgressScreen(vm)
                        Tab.MONEY -> MoneyScreen(vm)
                        Tab.PLAN -> PlanScreen(vm)
                    }
                }
            }
            AnimatedVisibility(
                visible = timer != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 400f)) { it } + fadeIn(),
                exit = slideOutVertically(tween(250)) { it } + fadeOut(),
            ) {
                var last by remember { mutableStateOf(timer) }
                if (timer != null) last = timer
                last?.let { RestTimerPanel(it, onAdd = vm::addTime, onSkip = vm::skipTimer) }
            }
        }
    }
}
