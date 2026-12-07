package com.contacts.shatheitguy.ui

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contacts.shatheitguy.AppLock
import com.contacts.shatheitguy.MainActivity
import com.contacts.shatheitguy.data.Account
import com.contacts.shatheitguy.data.Blocked
import com.contacts.shatheitguy.data.Nextcloud
import com.contacts.shatheitguy.telecom.Dialer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PhoneSettingsScreen(back: () -> Unit) {
    val app = LocalApp.current
    val store = LocalStore.current
    val ctx = LocalContext.current
    val c = LocalIos.current
    val prefs = AppPrefs.get(ctx)
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1500); tick++ } }

    SettingsPage("Settings", back) {
        item {
            SettingsGroup(header = "Blocking", footer = if (Blocked.supported(ctx)) null else "Blocked numbers are managed by your phone app. Install Phone and make it your default to block numbers here.") {
                SettingsRow("Blocked Contacts", last = true, onClick = if (Blocked.supported(ctx)) ({ app.push(Route.BlockedList) }) else null)
            }
        }
        item {
            SettingsGroup(header = "Contacts") {
                val byLast = prefs.flag(MainActivity.SortByLast, false)
                SettingsToggle("Sort by Last Name", byLast, last = true) {
                    prefs.setFlag(MainActivity.SortByLast, it)
                    store.sortByLast = it
                    store.reloadContacts()
                }
            }
        }
        item { NextcloudSettings(tick) }
        item { SettingsGroup(header = "Appearance", footer = "Rotate Screen lets Contacts turn sideways with your phone. Off, it stays upright.") { AppearanceRow(prefs); RotateToggle(prefs) } }
        item { AppLockSettings("Contacts") }
        commonSettings("Contacts", prefs)
        item {
            SettingsGroup(header = "About") {
                SettingsRow("Website") { Updater.openUrl(ctx, Updater.website(ctx.packageName)) }
                SettingsRow("Source Code", last = true) { Updater.openUrl(ctx, Updater.source(ctx.packageName)) }
            }
        }
    }
}

private fun openDefaultApps(ctx: Context) {
    runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
}

private fun openNotificationSettings(ctx: Context) {
    runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
        .onFailure { openAppSettings(ctx) }
}

/** App Lock never covers the call screen: calls can always be answered and ended. */
@Composable
fun AppLockSettings(appName: String) {
    val ctx = LocalContext.current
    val act = remember {
        var x: Context? = ctx
        while (x is ContextWrapper && x !is Activity) x = x.baseContext
        x as? Activity
    }
    var on by remember { mutableStateOf(AppLock.enabled(ctx)) }
    var after by remember { mutableStateOf(AppLock.after(ctx)) }
    val available = remember { AppLock.available(ctx) }
    SettingsGroup(
        header = "App Lock",
        footer = if (!available) "Set up a fingerprint, face unlock, PIN, pattern or password in your phone's settings to use App Lock."
        else "$appName asks for your fingerprint, face, PIN, pattern or password when you open it. ",
    ) {
        SettingsToggle("Lock $appName", on, last = !on) { want ->
            if (!available) {
                android.widget.Toast.makeText(ctx, "Set up a screen lock in your phone's settings first.", android.widget.Toast.LENGTH_SHORT).show()
                return@SettingsToggle
            }
            val a = act ?: return@SettingsToggle
            AppLock.setEnabled(a, want) { ok -> if (ok) on = want }
        }
        if (on) {
            AppLock.After.entries.forEachIndexed { i, opt ->
                SettingsRow(
                    opt.label, chevron = false, last = i == AppLock.After.entries.lastIndex,
                    trailing = { if (after == opt) Text("✓", fontSize = 17.sp, color = systemAccent()) },
                ) { after = opt; AppLock.setAfter(ctx, opt) }
            }
        }
    }
}

@Composable
fun BlockedScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Pair<Long, String>>>(emptyList()) }
    var adding by remember { mutableStateOf(false) }
    suspend fun reload() { list = withContext(Dispatchers.IO) { Blocked.list(ctx) } }
    LaunchedEffect(Unit) { reload() }
    SettingsPage("Blocked Contacts", back) {
        item {
            SettingsGroup(footer = "You won't get phone calls or messages from people on this list.") {
                if (list.isEmpty()) SettingsRow("No Blocked Numbers", chevron = false)
                list.forEach { (_, n) ->
                    val name = LocalStore.current.contactFor(n)?.name
                    SettingsRow(
                        name ?: com.contacts.shatheitguy.telecom.Dialer.format(ctx, n), value = if (name != null) com.contacts.shatheitguy.telecom.Dialer.format(ctx, n) else null,
                        chevron = false, trailing = {
                            Spacer(Modifier.width(10.dp))
                            Text("Unblock", fontSize = 15.sp, color = LocalIos.current.red, modifier = Modifier.tap {
                                scope.launch { withContext(Dispatchers.IO) { Blocked.unblock(ctx, n) }; reload() }
                            })
                        },
                    )
                }
                SettingsRow("Add New…", titleColor = systemAccent(), chevron = false, last = true) { adding = true }
            }
        }
    }
    if (adding) {
        InputDialog("Block Number", "", "Block", phone = true, onDismiss = { adding = false }) { n ->
            adding = false
            scope.launch {
                val ok = withContext(Dispatchers.IO) { Blocked.block(ctx, n) }
                if (!ok) app.toast("This number can't be blocked.")
                reload()
            }
        }
    }
}

/** Nextcloud contacts through DAVx5: shows which address books are syncing and opens DAVx5. */
@Composable
private fun NextcloudSettings(tick: Int) {
    val ctx = LocalContext.current
    var books by remember { mutableStateOf<List<Account>?>(null) }
    var installed by remember { mutableStateOf(false) }
    // Re-check every few seconds while Settings is open, so coming back from DAVx5 updates it.
    LaunchedEffect(tick / 4) {
        books = withContext(Dispatchers.IO) { runCatching { Nextcloud.addressBooks(ctx) }.getOrDefault(emptyList()) }
        installed = Nextcloud.installed(ctx)
    }
    val list = books ?: return
    SettingsGroup(
        header = "Nextcloud Contacts",
        footer = if (list.isNotEmpty()) "Nextcloud contacts are part of the phone's contacts, so they show here, in Messages and in every other app. Choose a Nextcloud address book when you save a new contact to keep it on your server."
        else "DAVx5 syncs your Nextcloud contacts into the phone. Sign in with your Nextcloud address and an app password (Nextcloud > Settings > Security), then turn on contacts. They appear here and in every app, even offline.",
    ) {
        list.forEach { b -> SettingsRow(b.label, value = "Syncing", chevron = false) }
        SettingsRow(
            when { !installed -> "Get DAVx5"; list.isEmpty() -> "Set Up in DAVx5"; else -> "Open DAVx5" },
            titleColor = systemAccent(), last = true,
        ) { Nextcloud.open(ctx) }
    }
}
