package com.drwallet.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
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
import androidx.compose.material3.ProvideTextStyle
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Branded splash: shows while the app opens, fades out quickly, never waits on anything
        val splash = installSplashScreen()
        splash.setOnExitAnimationListener { p ->
            p.view.animate()
                .alpha(0f)
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(220)
                .withEndAction { p.remove() }
                .start()
        }
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // only on a fresh start, so a restored screen does not open it a second time
        if (savedInstanceState == null) readOpenTarget(intent)
        Reminders.rescheduleAll(this)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readOpenTarget(intent)
    }

    private fun readOpenTarget(i: Intent?) {
        val t = i?.getStringExtra("open") ?: return
        LaunchTarget.target = t
        i.removeExtra("open")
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
fun SystemBars(lightStatusIcons: Boolean, lightNavIcons: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !lightStatusIcons
            c.isAppearanceLightNavigationBars = !lightNavIcons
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
    val openBill: (Bill?) -> Unit,
    val openNewAccount: (String) -> Unit,
    val scanReceipt: (String) -> Unit,
    val openPlan: (Int) -> Unit,
    val openDebts: () -> Unit,
    val openDebt: (Long) -> Unit,
    val openDebtForm: (Long, Long) -> Unit,
    val openDebtPerson: (Long) -> Unit,
    val gotoTab: (Int) -> Unit,
    val back: () -> Unit,
    val commit: (AppData) -> Unit
)

/** How deep a screen is: tabs left to right, then the screens opened from them. Used for the slide direction. */
fun screenDepth(key: String): Int = when (key) {
    "tab0" -> 0
    "tab1" -> 1
    "tab2" -> 2
    "tab3" -> 3
    "currency", "debtperson" -> 11
    "debtform" -> 12
    else -> 10
}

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
    var editBill by remember { mutableStateOf<Bill?>(null) }
    var debtId by remember { mutableStateOf(0L) }
    var debtEditId by remember { mutableStateOf(0L) }
    var debtPre by remember { mutableStateOf(0L) }
    var debtPersonId by remember { mutableStateOf(0L) }
    val saveHolder = rememberSaveableStateHolder()
    val reduceMotion = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var newKind by remember { mutableStateOf("debit") }
    val upd = remember { UpdateState() }
    var showUpdate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val launchTarget = LaunchTarget.target
    LaunchedEffect(launchTarget) {
        if (launchTarget == "income" || launchTarget == "expense") {
            // launcher shortcut: the same existing Add income / Add expense screen
            txType = launchTarget
            editTx = null
            draftAttach = ""
            menuOpen = false
            overlay = "tx"
        } else if (launchTarget == "transfer") {
            // launcher shortcut: the same existing transfer screen
            editTx = null
            menuOpen = false
            overlay = "transfer"
        } else if (launchTarget == "insights") {
            tab = 2
            overlay = ""
            menuOpen = false
        } else if (launchTarget == "home") {
            tab = 0
            overlay = ""
            menuOpen = false
        }
        if (launchTarget.isNotEmpty()) LaunchTarget.target = ""
    }

    LaunchedEffect(Unit) {
        delay(3000)
        val sp = ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("update_check", 0L) > 6L * 3600L * 1000L) {
            checkUpdate(ctx, upd, true)
            sp.edit().putLong("update_check", now).apply()
            if (upd.status == "available") showUpdate = true
        }
    }

    fun goBack() {
        overlay = when (overlay) {
            "currency" -> "profile"
            "debtform" -> if (debtEditId != 0L) "debt" else ""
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
        openBill = { bl ->
            editBill = bl
            menuOpen = false
            overlay = "bill"
        },
        openBank = { a ->
            editAcc = a
            newKind = a?.kind ?: "debit"
            menuOpen = false
            overlay = "bank"
        },
        openNewAccount = { k ->
            editAcc = null
            newKind = k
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
        openDebts = {
            planSeg = 3
            tab = 3
            menuOpen = false
            overlay = ""
        },
        openDebt = { id ->
            debtId = id
            menuOpen = false
            overlay = "debt"
        },
        openDebtForm = { id, pre ->
            debtEditId = id
            debtPre = pre
            if (id != 0L) debtId = id
            menuOpen = false
            overlay = "debtform"
        },
        openDebtPerson = { id ->
            debtPersonId = id
            overlay = "debtperson"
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

    BackHandler(enabled = menuOpen || overlay != "" || tab != 0 || planSeg != 0) {
        if (menuOpen) {
            menuOpen = false
        } else if (overlay != "") {
            goBack()
        } else if (tab == 3 && planSeg != 0) {
            planSeg = 0
        } else {
            tab = 0
        }
    }

    val fanItems = listOf(
        FanItem("Income", R.drawable.lucide_arrow_down_left, Green, 150f) { nav.openTx("income", null) },
        FanItem("Expense", R.drawable.lucide_arrow_up_right, Red, 90f) { nav.openTx("expense", null) },
        FanItem("Transfer", R.drawable.lucide_arrow_left_right, Purple, 30f) { nav.openTransfer() }
    )
    val key = if (overlay != "") overlay else "tab$tab"

    CompositionLocalProvider(LocalPal provides pal, LocalCur provides cur, LocalUpdate provides upd) {
        val scheme = if (data.prefs.dark) {
            darkColorScheme(primary = Purple, background = pal.bg1, surface = pal.dialog)
        } else {
            lightColorScheme(primary = Purple, background = pal.bg1, surface = pal.dialog)
        }
        MaterialTheme(colorScheme = scheme) {
          ProvideTextStyle(TextStyle(fontFamily = Nunito)) {
            SystemBars(data.prefs.dark || key == "tab0", data.prefs.dark)
            if (showUpdate && upd.info != null) {
                AppDialog("Update available", { showUpdate = false }, "Install", {
                    showUpdate = false
                    overlay = "profile"
                    scope.launch { downloadAndInstall(ctx, upd) }
                }) {
                    Text("Version " + (upd.info?.title ?: "") + " is ready. Dr. Wallet will download it and Android will ask you to confirm the install. Your data stays.", color = pal.muted)
                }
            }
            GlassBackground {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(if (key == "tab0") Modifier else Modifier.statusBarsPadding())
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    AnimatedContent(
                        targetState = key,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val forward = screenDepth(targetState) >= screenDepth(initialState)
                                val ease = FastOutSlowInEasing
                                if (forward) {
                                    (slideInHorizontally(tween(320, easing = ease)) { (it * 0.22f).toInt() } + fadeIn(tween(260))) togetherWith
                                        (slideOutHorizontally(tween(320, easing = ease)) { -(it * 0.22f).toInt() } + fadeOut(tween(200)))
                                } else {
                                    (slideInHorizontally(tween(320, easing = ease)) { -(it * 0.22f).toInt() } + fadeIn(tween(260))) togetherWith
                                        (slideOutHorizontally(tween(320, easing = ease)) { (it * 0.22f).toInt() } + fadeOut(tween(200)))
                                }
                            }
                        }
                    ) { k ->
                        saveHolder.SaveableStateProvider(k) {
                            when (k) {
                                "tab0" -> HomeScreen(data, nav)
                                "tab1" -> CardsScreen(data, nav)
                                "tab2" -> InsightsScreen(data, nav)
                                "tab3" -> PlanningScreen(data, nav, planSeg) { planSeg = it }
                                "profile" -> SettingsScreen(data, nav)
                                "tx" -> TxScreen(data, txType, editTx, nav, draftAttach)
                                "transfer" -> TransferScreen(data, editTx, nav)
                                "bill" -> BillScreen(data, editBill, nav)
                                "bank" -> BankScreen(data, editAcc, nav, newKind)
                                "history" -> HistoryScreen(data, nav)
                                "goals" -> GoalsScreen(data, nav)
                                "goal" -> GoalScreen(data, editGoal, nav)
                                "splits" -> SplitsScreen(data, nav)
                                "friend" -> FriendScreen(data, friendId, nav)
                                "splitadd" -> SplitAddScreen(data, nav)
                                "currency" -> CurrencyScreen(data, nav)
                                "debt" -> DebtDetailScreen(data, debtId, nav)
                                "debtform" -> DebtFormScreen(data, debtEditId, debtPre, nav)
                                "debtperson" -> DebtPersonScreen(data, debtPersonId, nav)
                                else -> HomeScreen(data, nav)
                            }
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
                                .background(Color.Black.copy(alpha = 0.5f))
                                .noRipple { menuOpen = false }
                        )
                    }

                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(340.dp)
                            .padding(bottom = 58.dp)
                    ) {
                        fanItems.forEachIndexed { i, f ->
                            FanButton(f, menuOpen && overlay == "", i, Modifier.align(Alignment.BottomCenter))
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
                                if (t != tab) tab = t
                            },
                            onFab = { menuOpen = !menuOpen }
                        )
                    }
                }
                ToastHost(Modifier.align(Alignment.TopCenter))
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
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .glass(28.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(0, R.drawable.lucide_house, "Home", tab, onTab, Modifier.weight(1f))
            NavItem(1, R.drawable.lucide_credit_card, "Cards", tab, onTab, Modifier.weight(1f))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                Text(
                    if (menuOpen) "Close" else "Create",
                    color = pal.muted,
                    fontSize = 10.sp,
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
                .size(56.dp)
                .tap(onFab)
                .clip(CircleShape)
                .background(pal.glassTop)
                .padding(4.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep))),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.graphicsLayer { rotationZ = rot }) {
                LIcon(R.drawable.lucide_plus, Color.White, 26.dp)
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
            LIcon(icon, c, 22.dp)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = c,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

class FanItem(val label: String, val icon: Int, val color: Color, val angle: Float, val onClick: () -> Unit)

/** One round button of the semicircle menu. It flies out from the + button along an arc. */
@Composable
fun FanButton(item: FanItem, open: Boolean, index: Int, modifier: Modifier = Modifier) {
    val t by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = tween(
            durationMillis = 340,
            delayMillis = if (open) index * 50 else 0,
            easing = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)
        )
    )
    if (t > 0.01f || open) {
        val rad = Math.toRadians(item.angle.toDouble())
        val dx = (134.0 * Math.cos(rad)).toFloat()
        val dy = (134.0 * Math.sin(rad)).toFloat()
        Column(
            modifier
                .offset { IntOffset((dx * t).dp.roundToPx(), (46f - dy * t).dp.roundToPx()) }
                .graphicsLayer {
                    alpha = t.coerceIn(0f, 1f)
                    scaleX = 0.4f + 0.6f * t
                    scaleY = 0.4f + 0.6f * t
                }
                .tap { item.onClick() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(item.color),
                contentAlignment = Alignment.Center
            ) {
                LIcon(item.icon, Color.White, 26.dp)
            }
            Spacer(Modifier.height(4.dp))
            Text(item.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
