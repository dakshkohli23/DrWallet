package com.drwallet.app

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { App() }
    }
}

object BuildConfigVersion {
    fun name(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }
}

@Composable
fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }
}

class Nav(
    val openTx: (String, Tx?) -> Unit,
    val openBank: (Account?) -> Unit,
    val openHistory: () -> Unit,
    val openGoals: () -> Unit,
    val openGoal: (Goal?) -> Unit,
    val openSplits: () -> Unit,
    val openFriend: (Long) -> Unit,
    val openSplitAdd: () -> Unit,
    val openCurrency: () -> Unit,
    val openProfile: () -> Unit,
    val openTransfer: () -> Unit,
    val scanReceipt: (String) -> Unit,
    val openPlan: (Int) -> Unit,
    val gotoTab: (Int) -> Unit,
    val back: () -> Unit,
    val commit: (AppData) -> Unit
)

class MenuItem(val label: String, val icon: Int, val onClick: () -> Unit)

@Composable
fun App() {
    val ctx = LocalContext.current
    var data by remember { mutableStateOf(loadData(ctx)) }
    var tab by remember { mutableStateOf(0) }
    var overlay by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var txType by remember { mutableStateOf("expense") }
    var editTx by remember { mutableStateOf<Tx?>(null) }
    var editAcc by remember { mutableStateOf<Account?>(null) }
    var editGoal by remember { mutableStateOf<Goal?>(null) }
    var friendId by remember { mutableStateOf(0L) }
    var planSeg by remember { mutableStateOf(0) }
    var draftAttach by remember { mutableStateOf("") }

    fun goBack() {
        overlay = when (overlay) {
            "currency" -> "profile"
            else -> ""
        }
    }

    val nav = Nav(
        openTx = { type, t ->
            txType = type
            editTx = t
            draftAttach = ""
            menuOpen = false
            overlay = if (type == "transfer" || t?.type == "transfer") "transfer" else "tx"
        },
        openTransfer = {
            editTx = null
            menuOpen = false
            overlay = "transfer"
        },
        openBank = { a ->
            editAcc = a
            menuOpen = false
            overlay = "bank"
        },
        openHistory = { overlay = "history" },
        openGoals = {
            planSeg = 1
            tab = 3
            menuOpen = false
            overlay = ""
        },
        openGoal = { g ->
            editGoal = g
            menuOpen = false
            overlay = "goal"
        },
        openSplits = {
            planSeg = 2
            tab = 3
            menuOpen = false
            overlay = ""
        },
        openFriend = { id ->
            friendId = id
            overlay = "friend"
        },
        openSplitAdd = {
            menuOpen = false
            overlay = "splitadd"
        },
        openCurrency = { overlay = "currency" },
        openProfile = { overlay = "profile" },
        scanReceipt = { name ->
            draftAttach = name
            txType = "expense"
            editTx = null
            menuOpen = false
            overlay = "tx"
        },
        openPlan = { s ->
            planSeg = s
            tab = 3
            overlay = ""
        },
        gotoTab = { t ->
            tab = t
            overlay = ""
        },
        back = { goBack() },
        commit = { d ->
            data = d
            saveData(ctx, d)
        }
    )

    val pal = if (data.prefs.dark) DarkPal else LightPal
    val cur = currencyOf(data.prefs.currency)

    BackHandler(enabled = menuOpen || overlay != "" || tab != 0) {
        if (menuOpen) {
            menuOpen = false
        } else if (overlay != "") {
            goBack()
        } else {
            tab = 0
        }
    }

    val menuItems = listOf(
        MenuItem("Add Income", R.drawable.lucide_arrow_down_left) { nav.openTx("income", null) },
        MenuItem("Add Expense", R.drawable.lucide_arrow_up_right) { nav.openTx("expense", null) },
        MenuItem("Account Transfer", R.drawable.lucide_arrow_left_right) { nav.openTransfer() }
    )

    CompositionLocalProvider(LocalPal provides pal, LocalCur provides cur) {
        val scheme = if (data.prefs.dark) {
            darkColorScheme(primary = Purple, background = pal.bg1, surface = pal.dialog)
        } else {
            lightColorScheme(primary = Purple, background = pal.bg1, surface = pal.dialog)
        }
        MaterialTheme(colorScheme = scheme) {
            SystemBars(data.prefs.dark)
            GlassBackground {
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    val key = if (overlay != "") overlay else "tab$tab"
                    AnimatedContent(
                        targetState = key,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            (fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 28 }) togetherWith fadeOut(tween(160))
                        }
                    ) { k ->
                        when (k) {
                            "tab0" -> HomeScreen(data, nav)
                            "tab1" -> HistoryScreen(data, nav, true)
                            "tab2" -> InsightsScreen(data, nav)
                            "tab3" -> PlanningScreen(data, nav, planSeg) { planSeg = it }
                            "profile" -> SettingsScreen(data, nav)
                            "tx" -> TxScreen(data, txType, editTx, nav, draftAttach)
                            "transfer" -> TransferScreen(data, editTx, nav)
                            "bank" -> BankScreen(data, editAcc, nav)
                            "history" -> HistoryScreen(data, nav)
                            "goals" -> GoalsScreen(data, nav)
                            "goal" -> GoalScreen(data, editGoal, nav)
                            "splits" -> SplitsScreen(data, nav)
                            "friend" -> FriendScreen(data, friendId, nav)
                            "splitadd" -> SplitAddScreen(data, nav)
                            "currency" -> CurrencyScreen(data, nav)
                            else -> HomeScreen(data, nav)
                        }
                    }

                    AnimatedVisibility(
                        visible = menuOpen && overlay == "",
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(160))
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .noRipple { menuOpen = false }
                        )
                    }

                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 118.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        menuItems.forEachIndexed { i, m ->
                            val dl = (menuItems.size - 1 - i) * 45
                            AnimatedVisibility(
                                visible = menuOpen && overlay == "",
                                enter = fadeIn(tween(200, delayMillis = dl)) +
                                    slideInVertically(tween(260, delayMillis = dl)) { it / 2 } +
                                    scaleIn(tween(260, delayMillis = dl), initialScale = 0.8f),
                                exit = fadeOut(tween(120)) +
                                    slideOutVertically(tween(160)) { it / 2 } +
                                    scaleOut(tween(160), targetScale = 0.8f)
                            ) {
                                Row(
                                    Modifier
                                        .tap {
                                            menuOpen = false
                                            m.onClick()
                                        }
                                        .glass(30.dp, tint = pal.navTint)
                                        .padding(start = 8.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LIcon(m.icon, Color.White, 20.dp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(m.label, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = overlay == "",
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
                        exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(200))
                    ) {
                        NavBar(
                            tab = tab,
                            menuOpen = menuOpen,
                            onTab = { t ->
                                menuOpen = false
                                tab = t
                            },
                            onFab = { menuOpen = !menuOpen }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NavBar(
    tab: Int,
    menuOpen: Boolean,
    onTab: (Int) -> Unit,
    onFab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalPal.current
    val rot by animateFloatAsState(
        targetValue = if (menuOpen) 135f else 0f,
        animationSpec = tween(350, easing = FastOutSlowInEasing)
    )
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 28.dp)
                .glass(32.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(0, R.drawable.lucide_house, "Home", tab, onTab, Modifier.weight(1f))
            NavItem(1, R.drawable.lucide_history, "Activity", tab, onTab, Modifier.weight(1f))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(28.dp))
                Text(
                    if (menuOpen) "Close" else "Create",
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            NavItem(2, R.drawable.lucide_chart_pie, "Insights", tab, onTab, Modifier.weight(1f))
            NavItem(3, R.drawable.lucide_target, "Planning", tab, onTab, Modifier.weight(1f))
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(64.dp)
                .tap(onFab)
                .clip(CircleShape)
                .background(pal.glassTop)
                .padding(5.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep))),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.graphicsLayer { rotationZ = rot }) {
                LIcon(R.drawable.lucide_plus, Color.White, 28.dp)
            }
        }
    }
}

@Composable
fun NavItem(index: Int, icon: Int, label: String, tab: Int, onTab: (Int) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val selected = index == tab
    val sc by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f)
    )
    val c = if (selected) pal.text else pal.muted
    Column(modifier.tap { onTab(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.graphicsLayer { scaleX = sc; scaleY = sc }) {
            LIcon(icon, c, 24.dp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = c,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
