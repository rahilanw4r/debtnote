package com.bootscreen.debtnote.feature.settings

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.debtnote.BuildConfig
import com.bootscreen.debtnote.core.designsystem.AppFooter
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSecondaryButton
import com.bootscreen.debtnote.core.designsystem.PillSegmentedControl
import com.bootscreen.debtnote.feature.ledger.LedgerViewModel

@Composable
fun ReminderSettingsScreen(viewModel: LedgerViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val security by viewModel.securitySettingsFlow.collectAsState()
    val activeThemeMode = if (security.themeMode == "AMOLED") "DARK" else security.themeMode
    var confirmAppLock by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var showDeveloperInfo by remember { mutableStateOf(false) }
    var showBuildDetails by remember { mutableStateOf(false) }

    LaunchedEffect(security.secureRecents) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (security.secureRecents) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val backupStatus by viewModel.backupStatus.collectAsState()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) viewModel.exportEncryptedBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingImport = uri
    }

    if (confirmAppLock) {
        AlertDialog(
            onDismissRequest = { confirmAppLock = false },
            title = { Text("Enable app lock?") },
            text = {
                Text("DebtNote will request your device credential or biometric verification whenever you reopen the app. Make sure your screen lock is configured and accessible.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmAppLock = false
                    viewModel.saveSecuritySettings(true, security.hideDashboardAmounts, security.secureRecents)
                }) { Text("Enable app lock") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAppLock = false }) { Text("Not now") }
            }
        )
    }

    if (pendingImport != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace existing data?") },
            text = {
                Text("Restoring this backup replaces all current borrowed and lent entries, payments and reminder rules. Export a backup of your current data first if you may need it.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport?.let { viewModel.importEncryptedBackup(it) }
                    pendingImport = null
                }) { Text("Replace and restore") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } }
        )
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            title = { Text("Privacy policy") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Last updated: 16 December 2026",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("DebtNote is designed to keep your financial records on your device.")
                    Text("Data stored: Names, loan amounts, dates, notes, payment history and optional receipt images that you add. This information is stored in the app's local database.")
                    Text("No online tracking: DebtNote does not require an account and does not send your financial records to a DebtNote server. The app does not request internet access.")
                    Text("Notifications: Loan reminders are scheduled locally by Android. Notification content may include information you choose to show in your schedule settings.")
                    Text("Biometrics: If you enable app lock, Android handles biometric or device-credential verification. DebtNote receives only the authentication result; it does not access or store biometric data.")
                    Text("Backups: Encrypted backups are created only when you explicitly export them. You choose where to save the file.")
                    Text("Your control: You can edit or delete records in the app. Uninstalling the app or clearing its storage removes local records unless you have separately exported a backup.")
                    Text("Contact: For support or privacy questions, reach out via Developer information or the Community & Feedback links under About DebtNote.")
                }
            },
            confirmButton = { TextButton(onClick = { showPrivacyPolicy = false }) { Text("Close") } }
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Open-source licences") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "DebtNote is built with open-source libraries:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LicenseEntry("SQLCipher for Android", "BSD-style License · Zetetic LLC")
                    LicenseEntry("AndroidX & Jetpack Compose", "Apache License 2.0 · Google LLC")
                    LicenseEntry("Material Components & Icons", "Apache License 2.0 · Google LLC")
                    LicenseEntry("Room & DataStore", "Apache License 2.0 · Google LLC")
                    LicenseEntry("Dagger Hilt", "Apache License 2.0 · Google LLC")
                    LicenseEntry("Kotlin, Coroutines & kotlinx-datetime", "Apache License 2.0 · JetBrains")
                }
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text("Close") } }
        )
    }

    if (showDeveloperInfo) {
        AlertDialog(
            onDismissRequest = { showDeveloperInfo = false },
            title = { Text("Developer information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DebtNote", style = MaterialTheme.typography.titleMedium)
                    Text("Developer: Rahil Anwar")
                    Text("Publisher / studio: BootScreen Labs")
                    Text("Support and source: github.com/rahilanw4r/debtnote")
                    Text("DebtNote is an independent, offline-first personal finance utility.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeveloperInfo = false
                    openExternalUrl(context, "https://github.com/rahilanw4r")
                }) { Text("Open GitHub") }
            },
            dismissButton = { TextButton(onClick = { showDeveloperInfo = false }) { Text("Close") } }
        )
    }

    if (showBuildDetails) {
        val versionSummary = "DebtNote ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.APPLICATION_ID} · ${BuildConfig.BUILD_TYPE}"
        AlertDialog(
            onDismissRequest = { showBuildDetails = false },
            title = { Text("Build details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Version: ${BuildConfig.VERSION_NAME}")
                    Text("Build number: ${BuildConfig.VERSION_CODE}")
                    Text("Package: ${BuildConfig.APPLICATION_ID}")
                    Text("Build type: ${BuildConfig.BUILD_TYPE}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("DebtNote version", versionSummary))
                    showBuildDetails = false
                }) { Text("Copy") }
            },
            dismissButton = { TextButton(onClick = { showBuildDetails = false }) { Text("Close") } }
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        DebtNoteCard(cornerRadius = 24.dp) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Changes apply immediately. Dark mode uses true AMOLED black.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val modes = listOf("SYSTEM", "LIGHT", "DARK")
                val labels = listOf("System", "Light", "Dark")
                val selectedIndex = modes.indexOf(activeThemeMode).coerceAtLeast(2)
                PillSegmentedControl(
                    options = labels,
                    selectedIndex = selectedIndex,
                    onSelect = { viewModel.saveThemeMode(modes[it]) }
                )
            }
        }

        Text("Privacy & security", style = MaterialTheme.typography.titleLarge)

        val biometricAvailable = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS

        DebtNoteCard(cornerRadius = 24.dp) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Protect your data", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = biometricAvailable || security.appLockEnabled) {
                            if (!security.appLockEnabled) {
                                confirmAppLock = true
                            } else {
                                viewModel.saveSecuritySettings(false, security.hideDashboardAmounts, security.secureRecents)
                            }
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("App lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            if (biometricAvailable) {
                                "Require biometrics or screen lock when reopening DebtNote."
                            } else {
                                "Set up a device screen lock first to enable app lock."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = security.appLockEnabled,
                        enabled = biometricAvailable || security.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) confirmAppLock = true
                            else viewModel.saveSecuritySettings(false, security.hideDashboardAmounts, security.secureRecents)
                        }
                    )
                }

                if (security.appLockEnabled) {
                    val accents = LocalDebtNoteAccents.current
                    val options = listOf(
                        0 to "Now",
                        30 to "30s",
                        60 to "1 min",
                        300 to "5 min",
                        900 to "15 min"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Lock after leaving app",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            options.forEach { (seconds, label) ->
                                val selected = security.appLockTimeoutSeconds == seconds
                                Surface(
                                    onClick = { viewModel.saveAppLockTimeout(seconds) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else accents.pill,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.saveSecuritySettings(
                                security.appLockEnabled,
                                !security.hideDashboardAmounts,
                                security.secureRecents
                            )
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Hide amounts on dashboard", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "Mask totals on the home screen while enabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = security.hideDashboardAmounts,
                        onCheckedChange = { enabled ->
                            viewModel.saveSecuritySettings(security.appLockEnabled, enabled, security.secureRecents)
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.saveSecuritySettings(
                                security.appLockEnabled,
                                security.hideDashboardAmounts,
                                !security.secureRecents
                            )
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Hide in recents and screenshots", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "Prevent app previews and screenshots from capturing sensitive data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = security.secureRecents,
                        onCheckedChange = { enabled ->
                            viewModel.saveSecuritySettings(security.appLockEnabled, security.hideDashboardAmounts, enabled)
                        }
                    )
                }
            }
        }

        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Encrypted local backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Export your ledgers, payment history, receipt images and reminder rules to an encrypted local file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PillPrimaryButton(
                    text = "Export encrypted backup",
                    onClick = { exportLauncher.launch("DebtNote-backup.debtnote") },
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp
                )
                PillSecondaryButton(
                    text = "Restore encrypted backup",
                    onClick = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp
                )
                if (backupStatus != null) {
                    Text(backupStatus!!, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = viewModel::clearBackupStatus) { Text("Dismiss") }
                }
            }
        }

        Text("About DebtNote", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

        SectionGroupLabel("PRIVACY & LEGAL")
        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                SettingsLinkRow(
                    title = "Privacy policy",
                    subtitle = "How your data is stored and protected",
                    onClick = { showPrivacyPolicy = true }
                )
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLinkRow(
                    title = "Open-source licences",
                    subtitle = "Third-party libraries used in DebtNote",
                    onClick = { showLicenses = true }
                )
            }
        }

        SectionGroupLabel("DEVELOPER")
        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                SettingsLinkRow(
                    title = "Developer information",
                    subtitle = "Rahil Anwar · BootScreen Labs",
                    onClick = { showDeveloperInfo = true }
                )
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLinkRow(
                    title = "Message developer",
                    subtitle = "Direct conversation with the developer",
                    onClick = { openExternalUrl(context, "https://t.me/RahilAnw4r") }
                )
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLinkRow(
                    title = "Support development",
                    subtitle = "Help create and maintain the apps",
                    onClick = { openExternalUrl(context, "https://buymeacoffee.com/rahilanwar") }
                )
            }
        }

        SectionGroupLabel("COMMUNITY")
        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                SettingsLinkRow(
                    title = "Announcements",
                    subtitle = "Updates and feature changelogs",
                    onClick = { openExternalUrl(context, "https://t.me/BootScreenLabs") }
                )
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLinkRow(
                    title = "Community & Feedback",
                    subtitle = "Suggestions, complaints and feedback",
                    onClick = { openExternalUrl(context, "https://t.me/BootScreenLabsChat") }
                )
            }
        }

        DebtNoteCard(onClick = { showBuildDetails = true }) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        AppFooter()
    }
}

@Composable
private fun SectionGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun LicenseEntry(name: String, details: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
