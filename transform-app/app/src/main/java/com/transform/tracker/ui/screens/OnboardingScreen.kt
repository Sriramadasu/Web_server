package com.transform.tracker.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.transform.tracker.AppViewModel
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents

/** Three quick steps: who you are, what you're working toward, how you eat. */
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(vm.data.value.plan.profile.name) }
    var goal by rememberSaveable { mutableStateOf(vm.data.value.plan.profile.goal) }
    var diet by rememberSaveable { mutableStateOf(vm.data.value.plan.profile.diet) }
    val a = LocalAccents.current

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AscendMark(size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Text("Ascend", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            repeat(3) { i ->
                val w by animateDpAsState(if (i == step) 22.dp else 8.dp, spring(dampingRatio = 0.6f), label = "dot")
                Box(Modifier.padding(start = 6.dp).height(8.dp).width(w).clip(CircleShape)
                    .background(if (i <= step) Brush.horizontalGradient(listOf(a.aurora[0], a.aurora[1])) else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline))))
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedContent(
            step, Modifier.weight(1f),
            transitionSpec = {
                val d = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(420)) { it / 3 * d } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(420)) { -it / 3 * d } + fadeOut(tween(200)))
            },
            label = "onb"
        ) { s ->
            Column {
                when (s) {
                    0 -> {
                        Text("Your transformation,\nengineered.", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(12.dp))
                        Text("Training, food, skin, sleep and money in one daily rhythm, with a coach that adapts to your data.",
                            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(28.dp))
                        GlassPanel(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                TextFieldBox(name, { name = it }, "What should your coach call you?", Modifier.fillMaxWidth())
                            }
                        }
                    }
                    1 -> {
                        Text("What's the mission?", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("This steers calories, weekly weight targets and your coach's advice. You can change it any time.",
                            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(24.dp))
                        Choice(Icons.Rounded.AutoGraph, "Recomposition", "Lose fat and build muscle at the same time. Weight stays roughly flat.", goal == "recomp") { goal = "recomp" }
                        Choice(Icons.Rounded.TrendingUp, "Lean bulk", "Build muscle with a small surplus: +0.1–0.35 kg a week.", goal == "lean_bulk") { goal = "lean_bulk" }
                        Choice(Icons.Rounded.LocalFireDepartment, "Cut", "Lose fat while keeping strength: −0.2–0.6 kg a week.", goal == "cut") { goal = "cut" }
                    }
                    else -> {
                        Text("How do you eat?", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("Recipe suggestions will match this.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(24.dp))
                        Choice(Icons.Rounded.Eco, "Vegetarian", "Paneer, dal, soya, curd, tofu.", diet == "veg") { diet = "veg" }
                        Choice(Icons.Rounded.EggAlt, "Eggetarian", "Vegetarian plus eggs.", diet == "egg") { diet = "egg" }
                        Choice(Icons.Rounded.SetMeal, "Non-vegetarian", "Everything, including chicken and fish.", diet == "nonveg") { diet = "nonveg" }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) GlassButton("Back", { step-- }, Modifier.weight(1f))
            if (step > 0) Spacer(Modifier.width(12.dp))
            GradientButton(if (step < 2) "Continue" else "Start ascending", {
                if (step < 2) step++ else vm.completeOnboarding(name, goal, diet)
            }, Modifier.weight(2f), icon = if (step < 2) Icons.Rounded.ArrowForward else Icons.Rounded.RocketLaunch)
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    val a = LocalAccents.current
    GlassPanel(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).bounceClick(onClick),
        tint = if (selected) a.aurora[0] else null,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(a.aurora[0].copy(alpha = 0.35f), a.aurora[2].copy(alpha = 0.25f)))),
                contentAlignment = Alignment.Center) { Icon(icon, null) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CheckCircle(selected, a.workout)
        }
    }
}
