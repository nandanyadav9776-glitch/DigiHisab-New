package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSecurityPrefs
import com.example.data.model.AppLanguage
import com.example.data.model.CloudSyncStatus
import com.example.data.model.ReceiptLayout
import com.example.data.model.ShopProfileEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningOrange
import com.example.util.ShareAndPrintHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    shopProfile: ShopProfileEntity,
    securityPrefs: AppSecurityPrefs,
    syncStatus: CloudSyncStatus,
    userEmail: String?,
    hasDemoData: Boolean,
    onSaveProfile: (ShopProfileEntity) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onSyncNow: () -> Unit,
    onPullFromCloud: ((Result<Int>) -> Unit) -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String, (Result<Int>) -> Unit) -> Unit,
    onLoadDemo: () -> Unit,
    onRemoveDemo: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var shopName by remember(shopProfile) { mutableStateOf(shopProfile.shopName) }
    var address by remember(shopProfile) { mutableStateOf(shopProfile.address) }
    var phone by remember(shopProfile) { mutableStateOf(shopProfile.phone) }
    var header by remember(shopProfile) { mutableStateOf(shopProfile.receiptHeader) }
    var footer by remember(shopProfile) { mutableStateOf(shopProfile.receiptFooter) }
    var logoUri by remember(shopProfile) { mutableStateOf(shopProfile.logoUri) }
    var defaultLayout by remember(shopProfile) { mutableStateOf(ReceiptLayout.fromRaw(shopProfile.defaultReceiptLayout)) }
    var currency by remember(shopProfile) { mutableStateOf(shopProfile.currencySymbol) }

    var showPinDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for Shop Logo
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ShareAndPrintHelper.saveLogoToInternalStorage(context, uri)
            if (savedPath != null) {
                logoUri = savedPath
                onSaveProfile(shopProfile.copy(logoUri = savedPath))
            } else {
                Toast.makeText(context, "Could not save selected logo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Local JSON Backup Save
    val backupSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onBuildBackupJson()
                val ok = ShareAndPrintHelper.writeTextToUri(context, uri, json)
                Toast.makeText(
                    context,
                    if (ok) {
                        if (strings.lang == AppLanguage.HI) "बैकअप फ़ाइल सफलतापूर्वक सेव हुई" else "Backup JSON saved successfully"
                    } else {
                        if (strings.lang == AppLanguage.HI) "बैकअप सेव करने में विफल" else "Failed to write backup file"
                    },
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Local JSON Backup Restore
    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = ShareAndPrintHelper.readTextFromUri(context, uri)
            if (raw == null) {
                Toast.makeText(context, "Unable to read selected file", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }
            onRestoreBackupJson(raw) { res ->
                res.onSuccess { count ->
                    Toast.makeText(
                        context,
                        if (strings.lang == AppLanguage.HI) "$count रिकॉर्ड सफलतापूर्वक रीस्टोर किए गए" else "Restored $count records safely",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
        }

        // Shop Profile & Logo
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.shopProfile, style = MaterialTheme.typography.titleMedium, color = SoftLavender)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShopLogoAvatar(logoPath = logoUri, size = 58.dp)
                    OutlinedButton(
                        onClick = {
                            logoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("upload_logo_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.uploadLogo, color = PureWhite)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text(strings.shopName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.address) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = { Text(strings.receiptHeaderLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text(strings.receiptFooterLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currency,
                    onValueChange = { if (it.length <= 3) currency = it },
                    label = { Text("Currency") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(strings.receiptLayout, style = MaterialTheme.typography.labelLarge, color = SoftGrey)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = defaultLayout == ReceiptLayout.STANDARD,
                        onClick = { defaultLayout = ReceiptLayout.STANDARD },
                        label = { Text(strings.standardLayout) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = PureWhite)
                    )
                    FilterChip(
                        selected = defaultLayout == ReceiptLayout.DETAILED,
                        onClick = { defaultLayout = ReceiptLayout.DETAILED },
                        label = { Text(strings.detailedLayout) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = PureWhite)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (shopName.trim().isEmpty()) {
                            Toast.makeText(context, "Shop name cannot be empty", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onSaveProfile(
                            shopProfile.copy(
                                shopName = shopName.trim(),
                                address = address.trim(),
                                phone = phone.trim(),
                                logoUri = logoUri,
                                receiptHeader = header.trim(),
                                receiptFooter = footer.trim(),
                                defaultReceiptLayout = defaultLayout.name,
                                currencySymbol = currency.ifBlank { "₹" }
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    modifier = Modifier.fillMaxWidth().testTag("save_shop_profile_button")
                ) {
                    Text(strings.save)
                }
            }
        }

        // Language Selection
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = SoftLavender)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = AppLanguage.fromCode(shopProfile.language) == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.displayName) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = PureWhite)
                        )
                    }
                }
            }
        }

        // PIN Security Lock
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = SoftLavender)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.enablePinLock, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    }
                    Switch(
                        checked = securityPrefs.isPinEnabled,
                        onCheckedChange = { checked ->
                            if (checked) showPinDialog = true else onDisablePin()
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { showPinDialog = true }) {
                    Text(strings.changePin, color = PureWhite)
                }
            }
        }

        // Cloud Sync (Firebase Firestore + Google Account)
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.cloudSyncTitle, style = MaterialTheme.typography.titleMedium, color = SoftLavender)
                Spacer(Modifier.height(4.dp))
                Text("Google: ${userEmail ?: "Signed In"}", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                val lastSyncText = if (securityPrefs.lastCloudSyncMs > 0L) {
                    "Last synced: ${AccountingCalculator.formatDateTime(securityPrefs.lastCloudSyncMs)}"
                } else {
                    "Not synced yet"
                }
                Text(lastSyncText, style = MaterialTheme.typography.labelSmall, color = SoftGrey)

                when (syncStatus) {
                    is CloudSyncStatus.Synced -> Text(
                        "Synced (${syncStatus.uploadedCount} pushed, ${syncStatus.downloadedCount} cloud records)",
                        color = SuccessGreen,
                        style = MaterialTheme.typography.labelSmall
                    )
                    is CloudSyncStatus.Error -> Text(
                        syncStatus.message,
                        color = DangerRed,
                        style = MaterialTheme.typography.labelSmall
                    )
                    else -> Unit
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onSyncNow,
                        enabled = syncStatus !is CloudSyncStatus.Syncing,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        modifier = Modifier.weight(1f).testTag("settings_cloud_sync_button")
                    ) {
                        if (syncStatus is CloudSyncStatus.Syncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.syncNow, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onPullFromCloud { res ->
                                res.onSuccess { count ->
                                    Toast.makeText(context, "Pulled $count records from cloud", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Cloud pull failed: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.restoreFromCloud, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Offline Local JSON Backup & Restore
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.localBackupTitle, style = MaterialTheme.typography.titleMedium, color = SoftLavender)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { backupSaveLauncher.launch("DigiHisab_Backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.weight(1f).testTag("download_json_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.downloadBackupJson, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("restore_json_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.restoreBackupJson, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Demo Data Controls
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = WarningOrange)
                    Spacer(Modifier.width(8.dp))
                    Text("DEMO Data", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onLoadDemo, modifier = Modifier.weight(1f)) {
                        Text(strings.loadDemoData, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                    if (hasDemoData) {
                        Button(
                            onClick = onRemoveDemo,
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.removeDemoData, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // App Info & Sign Out
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = SoftLavender)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.apkInfoTitle, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "DigiHisab Native Android Edition v1.0\nOffline-first Room SQLite + Integer-Paise Accounting + Firebase Firestore Cloud Sync + Native PDF & Print Engine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGrey
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.signOut)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ElevatedCharcoal,
            title = { Text(strings.changePin, color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = it; err = null },
                        label = { Text("4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = it; err = null },
                        label = { Text("Confirm PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin1.length != 4 || pin1 != pin2) {
                            err = if (strings.lang == AppLanguage.HI) "दोनों PIN 4 अंक के और समान होने चाहिए" else "Both PINs must be 4 digits and match"
                            return@Button
                        }
                        onSetPin(pin1)
                        showPinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) { Text(strings.save) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPinDialog = false }) { Text(strings.cancel, color = SoftGrey) }
            }
        )
    }
}
