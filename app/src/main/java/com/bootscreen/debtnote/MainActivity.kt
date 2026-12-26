package com.bootscreen.debtnote

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.DebtNoteTheme
import com.bootscreen.debtnote.core.designsystem.IconTile
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.LockBuddyIllustration
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSecondaryButton
import com.bootscreen.debtnote.core.designsystem.SparkBuddyIcon
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.repo.SecuritySettings
import com.bootscreen.debtnote.data.repo.SecuritySettingsRepository
import com.bootscreen.debtnote.feature.calendar.CalendarScreen
import com.bootscreen.debtnote.feature.dashboard.DashboardScreen
import com.bootscreen.debtnote.feature.ledger.LedgerScreen
import com.bootscreen.debtnote.feature.onboarding.OnboardingScreen
import com.bootscreen.debtnote.feature.settings.ReminderSettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

private enum class MainDestination { DASHBOARD, BORROWED, LENT, CALENDAR, SETTINGS }

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var securitySettings: SecuritySettingsRepository
    private var unlocked by mutableStateOf(false)
    private var lockEnabled = false
    private var needsUnlock = false
    private var firstStart = true
    private var isAuthenticating = false
    private var settingsLoaded = false
    private var appSettings by mutableStateOf(SecuritySettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            val isDark = when (appSettings.themeMode) {
                "LIGHT" -> false
                "DARK", "AMOLED" -> true
                else -> isSystemInDarkTheme()
            }
            DebtNoteTheme(
                darkTheme = isDark,
                amoled = isDark
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (!unlocked) LockedScreen(onUnlock = ::authenticate)
                    else if (!appSettings.onboardingComplete) OnboardingScreen(onComplete = {
                        lifecycleScope.launch { securitySettings.completeOnboarding() }
                    }) else DebtNoteRoot()
                }
            }
        }
        lifecycleScope.launch {
            securitySettings.settings.collect { settings ->
                appSettings = settings
                lockEnabled = settings.appLockEnabled
                applySecureFlag(settings.secureRecents)
                if (!settingsLoaded) {
                    settingsLoaded = true
                    if (lockEnabled) {
                        needsUnlock = true
                        authenticate()
                    } else {
                        unlocked = true
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!firstStart && needsUnlock && lockEnabled) authenticate()
        firstStart = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && lockEnabled && !isAuthenticating) {
            unlocked = false
            needsUnlock = true
        }
    }

    private fun applySecureFlag(enabled: Boolean) {
        if (enabled) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    }

    private fun authenticate() {
        if (isAuthenticating || !lockEnabled) return
        isAuthenticating = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isAuthenticating = false
                    unlocked = true
                    needsUnlock = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    isAuthenticating = false
                    needsUnlock = false
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock DebtNote")
            .setSubtitle("Verify your identity to view your financial records.")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun LockedScreen(onUnlock: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LockBuddyIllustration(size = 112.dp)
        Spacer(Modifier.height(24.dp))
        Text(
            "DebtNote is locked",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Your records stay safely tucked away on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        PillPrimaryButton(
            text = "Unlock",
            onClick = onUnlock,
            modifier = Modifier.fillMaxWidth(0.7f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtNoteRoot() {
    var destination by rememberSaveable { mutableStateOf(MainDestination.DASHBOARD) }
    var quickAddSheetOpen by remember { mutableStateOf(false) }
    var voiceSheetOpen by remember { mutableStateOf(false) }
    var voiceCapturedText by remember { mutableStateOf<String?>(null) }
    var borrowedAddTrigger by rememberSaveable { mutableIntStateOf(0) }
    var lentAddTrigger by rememberSaveable { mutableIntStateOf(0) }
    var prefillNote by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            voiceCapturedText = matches?.firstOrNull()
        }
        voiceSheetOpen = true
    }

    BackHandler(enabled = destination != MainDestination.DASHBOARD) { destination = MainDestination.DASHBOARD }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Text(
                        text = when (destination) {
                            MainDestination.SETTINGS -> "Settings"
                            MainDestination.BORROWED -> "Borrowed"
                            MainDestination.LENT -> "Lent"
                            MainDestination.CALENDAR -> "Calendar"
                            MainDestination.DASHBOARD -> "DebtNote"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    Surface(
                        onClick = {
                            destination = if (destination == MainDestination.SETTINGS) {
                                MainDestination.DASHBOARD
                            } else {
                                MainDestination.SETTINGS
                            }
                        },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(40.dp),
                        shape = CircleShape,
                        color = LocalDebtNoteAccents.current.pill,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (destination == MainDestination.SETTINGS) {
                                    Icons.AutoMirrored.Outlined.ArrowBack
                                } else {
                                    Icons.Outlined.Settings
                                },
                                contentDescription = if (destination == MainDestination.SETTINGS) {
                                    "Back to home"
                                } else {
                                    "Settings"
                                },
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (destination) {
                MainDestination.DASHBOARD -> DashboardScreen(
                    onOpenBorrowed = { destination = MainDestination.BORROWED },
                    onOpenLent = { destination = MainDestination.LENT },
                    onQuickAddBorrowed = {
                        destination = MainDestination.BORROWED
                        borrowedAddTrigger++
                    },
                    onQuickAddLent = {
                        destination = MainDestination.LENT
                        lentAddTrigger++
                    }
                )
                MainDestination.BORROWED -> LedgerScreen(
                    initialType = LoanType.BORROWED,
                    showTypeTabs = false,
                    openAddTrigger = borrowedAddTrigger,
                    prefillNote = prefillNote,
                    onConsumePrefill = { prefillNote = null }
                )
                MainDestination.LENT -> LedgerScreen(
                    initialType = LoanType.LENT,
                    showTypeTabs = false,
                    openAddTrigger = lentAddTrigger,
                    prefillNote = prefillNote,
                    onConsumePrefill = { prefillNote = null }
                )
                MainDestination.CALENDAR -> CalendarScreen()
                MainDestination.SETTINGS -> ReminderSettingsScreen()
            }

            if (destination != MainDestination.SETTINGS) {
                FloatingPillNavDock(
                    destination = destination,
                    onNavigate = { destination = it },
                    onQuickCreate = { quickAddSheetOpen = true },
                    onVoiceInput = {
                        val launched = runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say who you owe or who owes you")
                            }
                            speechLauncher.launch(intent)
                        }.isSuccess
                        if (!launched) {
                            voiceCapturedText = null
                            voiceSheetOpen = true
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }

    if (quickAddSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { quickAddSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tonalElevation = 0.dp
        ) {
            QuickCreateSheetContent(
                onAddBorrowed = {
                    quickAddSheetOpen = false
                    destination = MainDestination.BORROWED
                    borrowedAddTrigger++
                },
                onAddLent = {
                    quickAddSheetOpen = false
                    destination = MainDestination.LENT
                    lentAddTrigger++
                }
            )
        }
    }

    if (voiceSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { voiceSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tonalElevation = 0.dp
        ) {
            VoiceNoteSheetContent(
                capturedText = voiceCapturedText,
                onCreateBorrowed = {
                    prefillNote = voiceCapturedText
                    voiceCapturedText = null
                    voiceSheetOpen = false
                    destination = MainDestination.BORROWED
                    borrowedAddTrigger++
                },
                onCreateLent = {
                    prefillNote = voiceCapturedText
                    voiceCapturedText = null
                    voiceSheetOpen = false
                    destination = MainDestination.LENT
                    lentAddTrigger++
                },
                onClose = {
                    voiceCapturedText = null
                    voiceSheetOpen = false
                }
            )
        }
    }
}

/**
 * Floating pill-shaped bottom navigation dock with a prominent stark-white centered
 * split action button for quick (+) creation and voice/microphone input.
 */
@Composable
private fun FloatingPillNavDock(
    destination: MainDestination,
    onNavigate: (MainDestination) -> Unit,
    onQuickCreate: () -> Unit,
    onVoiceInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DockNavItem(
                icon = if (destination == MainDestination.DASHBOARD) Icons.Filled.Home else Icons.Outlined.Home,
                contentDescription = "Home",
                selected = destination == MainDestination.DASHBOARD,
                onClick = { onNavigate(MainDestination.DASHBOARD) }
            )
            DockNavItem(
                icon = if (destination == MainDestination.BORROWED) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                contentDescription = "Borrowed",
                selected = destination == MainDestination.BORROWED,
                onClick = { onNavigate(MainDestination.BORROWED) }
            )

            // Prominent stark-white centered split action pill (+ | Mic)
            Surface(
                modifier = Modifier.height(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(width = 50.dp, height = 48.dp)
                            .clickable(onClick = onQuickCreate),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Quick add",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 50.dp, height = 48.dp)
                            .clickable(onClick = onVoiceInput),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice quick note",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            DockNavItem(
                icon = if (destination == MainDestination.LENT) Icons.Filled.Savings else Icons.Outlined.Savings,
                contentDescription = "Lent",
                selected = destination == MainDestination.LENT,
                onClick = { onNavigate(MainDestination.LENT) }
            )
            DockNavItem(
                icon = if (destination == MainDestination.CALENDAR) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                contentDescription = "Calendar",
                selected = destination == MainDestination.CALENDAR,
                onClick = { onNavigate(MainDestination.CALENDAR) }
            )
        }
    }
}

@Composable
private fun DockNavItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
                if (selected) LocalDebtNoteAccents.current.pill else Color.Transparent
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun QuickCreateSheetContent(
    onAddBorrowed: () -> Unit,
    onAddLent: () -> Unit
) {
    val accents = LocalDebtNoteAccents.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SparkBuddyIcon(tint = accents.lavender, size = 36.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Quick add", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Log a new note in seconds",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        DebtNoteCard(
            onClick = onAddBorrowed,
            cornerRadius = 24.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconTile(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    tint = accents.orange,
                    containerColor = accents.orangeContainer
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Money borrowed", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Something you need to pay back",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DebtNoteCard(
            onClick = onAddLent,
            cornerRadius = 24.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconTile(
                    icon = Icons.Outlined.Savings,
                    tint = accents.lavender,
                    containerColor = accents.lavenderContainer
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Money lent", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Something a friend owes you",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun VoiceNoteSheetContent(
    capturedText: String?,
    onCreateBorrowed: () -> Unit,
    onCreateLent: () -> Unit,
    onClose: () -> Unit
) {
    val accents = LocalDebtNoteAccents.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SparkBuddyIcon(tint = accents.lavender, size = 56.dp)
        Text(
            if (capturedText.isNullOrBlank()) "Voice quick-note" else "Got it!",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            if (capturedText.isNullOrBlank()) {
                "Your device voice input isn't available right now — you can still pick a ledger below to jot your note down offline."
            } else {
                "\"$capturedText\""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillPrimaryButton(
                text = "Save as borrowed",
                onClick = onCreateBorrowed,
                modifier = Modifier.weight(1f)
            )
            PillSecondaryButton(
                text = "Save as lent",
                onClick = onCreateLent,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(4.dp))
        PillSecondaryButton(
            text = "Close",
            onClick = onClose,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
    }
}
