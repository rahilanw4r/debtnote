package com.bootscreen.debtnote

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.bootscreen.debtnote.core.designsystem.DebtNoteTheme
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
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("DebtNote is locked", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Your financial information stays private on this device.",
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onUnlock) { Text("Unlock") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtNoteRoot() {
    var destination by rememberSaveable { mutableStateOf(MainDestination.DASHBOARD) }
    BackHandler(enabled = destination != MainDestination.DASHBOARD) { destination = MainDestination.DASHBOARD }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = when (destination) {
                                MainDestination.SETTINGS -> "Settings"
                                MainDestination.BORROWED -> "Money Borrowed"
                                MainDestination.LENT -> "Money Lent"
                                MainDestination.CALENDAR -> "Calendar"
                                MainDestination.DASHBOARD -> "DebtNote"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    actions = {
                        IconButton(onClick = {
                            destination = if (destination == MainDestination.SETTINGS) {
                                MainDestination.DASHBOARD
                            } else {
                                MainDestination.SETTINGS
                            }
                        }) {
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
                                }
                            )
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (destination != MainDestination.SETTINGS) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = destination == MainDestination.DASHBOARD,
                            onClick = { destination = MainDestination.DASHBOARD },
                            icon = {
                                Icon(
                                    if (destination == MainDestination.DASHBOARD) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Home") },
                            colors = navItemColors
                        )
                        NavigationBarItem(
                            selected = destination == MainDestination.BORROWED,
                            onClick = { destination = MainDestination.BORROWED },
                            icon = {
                                Icon(
                                    if (destination == MainDestination.BORROWED) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Borrowed") },
                            colors = navItemColors
                        )
                        NavigationBarItem(
                            selected = destination == MainDestination.LENT,
                            onClick = { destination = MainDestination.LENT },
                            icon = {
                                Icon(
                                    if (destination == MainDestination.LENT) Icons.Filled.Savings else Icons.Outlined.Savings,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Lent") },
                            colors = navItemColors
                        )
                        NavigationBarItem(
                            selected = destination == MainDestination.CALENDAR,
                            onClick = { destination = MainDestination.CALENDAR },
                            icon = {
                                Icon(
                                    if (destination == MainDestination.CALENDAR) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Calendar") },
                            colors = navItemColors
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (destination) {
                MainDestination.DASHBOARD -> DashboardScreen(
                    onOpenBorrowed = { destination = MainDestination.BORROWED },
                    onOpenLent = { destination = MainDestination.LENT }
                )
                MainDestination.BORROWED -> LedgerScreen(initialType = LoanType.BORROWED, showTypeTabs = false)
                MainDestination.LENT -> LedgerScreen(initialType = LoanType.LENT, showTypeTabs = false)
                MainDestination.CALENDAR -> CalendarScreen()
                MainDestination.SETTINGS -> ReminderSettingsScreen()
            }
        }
    }
}
