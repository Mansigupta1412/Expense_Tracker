package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TransactionType
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.FintechHeaderMetrics
import com.example.ui.components.QuickSentPaymentDialog
import androidx.compose.foundation.clickable
import android.content.Context
import android.view.HapticFeedbackConstants
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.ui.components.VoiceExpenseDialog
import com.example.ui.screens.BudgetAnalyticsTab
import com.example.ui.screens.ReceiptOcrTab
import com.example.ui.screens.SmsParserTab
import com.example.ui.screens.SplitBillsTab
import com.example.ui.screens.SubscriptionsTab
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

enum class NavigationTab(val title: String, val icon: ImageVector, val tag: String) {
    SMS_PARSER("SMS & Ledger", Icons.Default.Sms, "nav_sms_parser"),
    RECEIPT_OCR("Scan Bill", Icons.Default.CameraAlt, "nav_receipt_ocr"),
    SPLIT_BILLS("Split & Alert", Icons.Default.GroupWork, "nav_split_bills"),
    SUBSCRIPTIONS("Subscriptions", Icons.Default.Autorenew, "nav_subscriptions"),
    BUDGET_ANALYTICS("Analytics", Icons.Default.PieChart, "nav_budget_analytics")
}

enum class AppScreen {
    AUTH, MAIN, PROFILE
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.AUTH) }
                
                when (currentScreen) {
                    AppScreen.AUTH -> {
                        com.example.ui.screens.AuthScreen(
                            onAuthSuccess = { currentScreen = AppScreen.MAIN }
                        )
                    }
                    AppScreen.MAIN -> {
                        MainAppScreen(
                            viewModel = viewModel,
                            onOpenProfile = { currentScreen = AppScreen.PROFILE }
                        )
                    }
                    AppScreen.PROFILE -> {
                        com.example.ui.screens.ProfileScreen(
                            onBack = { currentScreen = AppScreen.MAIN },
                            onLogout = { currentScreen = AppScreen.AUTH }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: MainViewModel,
    onOpenProfile: () -> Unit
) {
    var currentTab by remember { mutableStateOf(NavigationTab.SMS_PARSER) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDirectCameraDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showQuickSentDialog by remember { mutableStateOf(false) }
    var quickPaymentType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    val savedName = prefs.getString("user_name", "User") ?: "User"
    val savedAvatarUri = prefs.getString("user_avatar", "") ?: ""

    fun playClick() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(50, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // User Avatar
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DarkSurfaceGlass)
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                                .clickable { playClick(); onOpenProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (savedAvatarUri.isNotBlank()) {
                                AsyncImage(
                                    model = savedAvatarUri,
                                    contentDescription = "Profile",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Hello, $savedName",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "TrackFlow Pro",
                                color = NeonCyan,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { playClick(); showExportDialog = true },
                        modifier = Modifier.testTag("top_bar_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Summarize,
                            contentDescription = "Export Report",
                            tint = TextSecondary
                        )
                    }

                    IconButton(
                        onClick = { playClick(); showAddDialog = true },
                        modifier = Modifier.testTag("top_bar_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = "Add Transaction",
                            tint = EmeraldGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBg
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .border(1.dp, DarkBorder)
            ) {
                NavigationTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    val isScanTab = tab == NavigationTab.RECEIPT_OCR
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { playClick(); currentTab = tab },
                        icon = {
                            if (isScanTab) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) NeonCyan else DarkSurfaceVariant)
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        tint = if (isSelected) DarkBg else EmeraldGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = if (isScanTab) "📷 ${tab.title}" else tab.title,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected || isScanTab) FontWeight.Bold else FontWeight.Normal,
                                color = if (isScanTab && !isSelected) EmeraldGreenLight else Color.Unspecified
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DarkBg,
                            selectedTextColor = NeonCyan,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = NeonCyan
                        ),
                        modifier = Modifier.testTag(tab.tag)
                    )
                }
            }
        },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1 Single Voice Recording Button
                FloatingActionButton(
                    onClick = { showVoiceDialog = true },
                    containerColor = DarkSurfaceVariant,
                    contentColor = EmeraldGreenLight,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .testTag("main_fab_voice")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Record",
                        modifier = Modifier.size(24.dp),
                        tint = EmeraldGreenLight
                    )
                }

                // 1 Single Scan Bill / Receipt Button
                ExtendedFloatingActionButton(
                    onClick = { currentTab = NavigationTab.RECEIPT_OCR },
                    containerColor = NeonCyan,
                    contentColor = DarkBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("main_fab_scan")
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Scan Bill",
                        tint = DarkBg
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Scan Bill",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = DarkBg
                    )
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentTab,
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(
                    animationSpec = tween(500),
                    initialOffsetX = { fullWidth -> direction * fullWidth }
                ) + androidx.compose.animation.fadeIn(animationSpec = tween(500))) togetherWith (slideOutHorizontally(
                    animationSpec = tween(500),
                    targetOffsetX = { fullWidth -> -direction * fullWidth }
                ) + androidx.compose.animation.fadeOut(animationSpec = tween(500)))
            },
            label = "tab_transition",
            modifier = Modifier.padding(innerPadding)
        ) { targetTab ->
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Active Tab Screen
                Box(modifier = Modifier.weight(1f)) {
                    when (targetTab) {
                        NavigationTab.SMS_PARSER -> SmsParserTab(
                            viewModel = viewModel,
                            onNavigateToScan = { currentTab = NavigationTab.RECEIPT_OCR },
                            onOpenVoiceRecord = { showVoiceDialog = true },
                            onOpenQuickSent = {
                                quickPaymentType = TransactionType.EXPENSE
                                showQuickSentDialog = true
                            },
                            onOpenQuickReceived = {
                                quickPaymentType = TransactionType.INCOME
                                showQuickSentDialog = true
                            }
                        )
                        NavigationTab.RECEIPT_OCR -> ReceiptOcrTab(viewModel = viewModel)
                        NavigationTab.SPLIT_BILLS -> SplitBillsTab(viewModel = viewModel)
                        NavigationTab.SUBSCRIPTIONS -> SubscriptionsTab(viewModel = viewModel)
                        NavigationTab.BUDGET_ANALYTICS -> BudgetAnalyticsTab(
                            viewModel = viewModel,
                            onShowExportDialog = { showExportDialog = true },
                            onNavigateToAnalytics = {
                                currentTab = NavigationTab.BUDGET_ANALYTICS
                                viewModel.toggleAnomalyOnly()
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (showVoiceDialog) {
        VoiceExpenseDialog(
            viewModel = viewModel,
            onDismiss = { showVoiceDialog = false }
        )
    }
    if (showQuickSentDialog) {
        QuickSentPaymentDialog(
            viewModel = viewModel,
            initialType = quickPaymentType,
            onDismiss = { showQuickSentDialog = false }
        )
    }
    if (showAddDialog) {
        AddTransactionDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, merchant, amount, type, category, date, bank ->
                viewModel.addManualTransaction(
                    title = title,
                    merchant = merchant,
                    amount = amount,
                    type = type,
                    category = category,
                    date = date,
                    bank = bank
                )
                showAddDialog = false
            }
        )
    }

    if (showExportDialog) {
        ExportReportDialog(
            viewModel = viewModel,
            onDismiss = { showExportDialog = false }
        )
    }
}
