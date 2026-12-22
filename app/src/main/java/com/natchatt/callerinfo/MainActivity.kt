package com.natchatt.callerinfo

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = LocalContext.current
            val dark = isSystemInDarkTheme()
            val scheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
                dark -> darkColorScheme()
                else -> lightColorScheme()
            }
            MaterialTheme(colorScheme = scheme) {
                SettingsScreen()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        CallStore.recentIncomingNumber(this) // süresi geçmiş numarayı siler
    }
}

private fun granted(ctx: Context, perm: String) =
    ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Ekrana dönüldüğünde izin durumlarını yenilemek için
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }

    val roleManager = remember { ctx.getSystemService(RoleManager::class.java) }
    val powerManager = remember { ctx.getSystemService(PowerManager::class.java) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val current = AppSettings.get(ctx)
            val note = withContext(Dispatchers.IO) { ContactNotes.forContactUri(ctx, uri, current) }
            if (note == null) {
                Toast.makeText(ctx, R.string.test_no_note, Toast.LENGTH_SHORT).show()
            } else {
                OverlayBanner.show(ctx, note, current.bannerTop, autoHideMs = 10_000L)
            }
        }
    }

    val settings by AppSettings.flow(ctx).collectAsStateWithLifecycle(initialValue = CallerSettings())

    // refresh değiştiğinde yeniden hesaplanır
    val contactsOk = remember(refresh) { granted(ctx, Manifest.permission.READ_CONTACTS) }
    val phoneOk = remember(refresh) { granted(ctx, Manifest.permission.READ_PHONE_STATE) }
    val overlayOk = remember(refresh) { Settings.canDrawOverlays(ctx) }
    val roleAvailable = remember { roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) }
    val roleOk = remember(refresh) { roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) }
    val batteryOk = remember(refresh) { powerManager.isIgnoringBatteryOptimizations(ctx.packageName) }

    // Uçtan uca çizimde yatayda içerik kamera çentiğinin altında kalmasın
    val cutout = WindowInsets.displayCutout
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                windowInsets = TopAppBarDefaults.windowInsets
                    .union(cutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(cutout),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitle(stringResource(R.string.section_permissions))
            PermissionRow(R.string.perm_contacts, R.string.perm_contacts_desc, contactsOk) {
                permLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
            PermissionRow(R.string.perm_phone, R.string.perm_phone_desc, phoneOk) {
                permLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            }
            PermissionRow(R.string.perm_overlay, R.string.perm_overlay_desc, overlayOk) {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                )
            }
            PermissionRow(
                R.string.perm_role, R.string.perm_role_desc, roleOk,
                enabled = roleAvailable,
                statusOverride = if (!roleAvailable) stringResource(R.string.perm_role_unavailable) else null,
            ) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
            PermissionRow(R.string.perm_battery, R.string.perm_battery_desc, batteryOk, optional = true) {
                // Play uyumu için doğrudan muafiyet isteği yerine sistem listesi açılır.
                try {
                    ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                    )
                }
            }

            SectionTitle(stringResource(R.string.section_settings))
            SwitchRow(R.string.setting_ringing, R.string.setting_ringing_desc, settings.showWhileRinging) {
                scope.launch { AppSettings.setShowWhileRinging(ctx, it) }
            }
            SwitchRow(R.string.setting_answered, R.string.setting_answered_desc, settings.showWhenAnswered) {
                scope.launch { AppSettings.setShowWhenAnswered(ctx, it) }
            }
            SwitchRow(R.string.setting_lock_screen, R.string.setting_lock_screen_desc, settings.showOnLockScreen) {
                scope.launch { AppSettings.setShowOnLockScreen(ctx, it) }
            }

            SectionTitle(stringResource(R.string.section_fields))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.fields_desc), style = MaterialTheme.typography.bodySmall)
                    SwitchRow(R.string.setting_only_with_note, R.string.setting_only_with_note_desc, settings.onlyWithNote) {
                        scope.launch { AppSettings.setOnlyWithNote(ctx, it) }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    BannerField.entries.forEach { field ->
                        SwitchRow(field.labelRes, null, field in settings.fields) {
                            scope.launch { AppSettings.setField(ctx, field, it) }
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.test_desc), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.banner_move_hint), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = {
                        if (!contactsOk || !overlayOk) {
                            Toast.makeText(ctx, R.string.test_need_perms, Toast.LENGTH_SHORT).show()
                        } else {
                            pickLauncher.launch(null)
                        }
                    }) { Text(stringResource(R.string.test_button)) }
                }
            }

            SectionTitle(stringResource(R.string.section_privacy))
            Text(stringResource(R.string.privacy_text), style = MaterialTheme.typography.bodyMedium)
            val privacyUrl = stringResource(R.string.privacy_policy_url)
            TextButton(onClick = {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(ctx, privacyUrl, Toast.LENGTH_LONG).show()
                }
            }) { Text(stringResource(R.string.privacy_policy)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun PermissionRow(
    titleRes: Int,
    descRes: Int,
    isGranted: Boolean,
    enabled: Boolean = true,
    statusOverride: String? = null,
    optional: Boolean = false,
    onRequest: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(descRes), style = MaterialTheme.typography.bodySmall)
                Text(
                    statusOverride ?: stringResource(
                        when {
                            isGranted -> R.string.granted
                            optional -> R.string.optional
                            else -> R.string.not_granted
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isGranted -> MaterialTheme.colorScheme.primary
                        optional -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.error
                    },
                )
            }
            Spacer(Modifier.width(12.dp))
            if (!isGranted && enabled) {
                OutlinedButton(onClick = onRequest) { Text(stringResource(R.string.grant)) }
            }
        }
    }
}

@Composable
private fun SwitchRow(titleRes: Int, descRes: Int?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
            if (descRes != null) Text(stringResource(descRes), style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
