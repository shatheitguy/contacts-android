package com.contacts.shatheitguy.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contacts.shatheitguy.data.PhoneStore
import com.contacts.shatheitguy.data.RecentGroup
import com.contacts.shatheitguy.telecom.Dialer

sealed interface PickPurpose {
    data object Favorite : PickPurpose
    data class AddNumber(val number: String) : PickPurpose
}

sealed interface Route {
    data class Contact(val id: Long) : Route
    data class EditContact(val id: Long?, val number: String? = null) : Route
    data class CallInfo(val group: RecentGroup) : Route
    data class PickContact(val purpose: PickPurpose) : Route
    data object Settings : Route
    data object BlockedList : Route
}

class AppState(private val ctx: Context) {
    /** A screen in edit mode hides the tab bar and shows its own buttons there, like iOS. */
    var hideTabBar by mutableStateOf(false)
    private val prefs = AppPrefs.get(ctx)
    private var chosen by mutableStateOf(
        PhoneTab.entries.firstOrNull { it.name == ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("tabName", null) } ?: PhoneTab.Calls,
    )

    /** iOS 27's unified layout (Calls, Contacts, Keypad, Search), or the classic five tabs. */
    val classic: Boolean get() = prefs.flag(ClassicLayout, false)
    val tabs: List<PhoneTab>
        get() = if (classic) listOf(PhoneTab.Favorites, PhoneTab.Recents, PhoneTab.Contacts, PhoneTab.Keypad, PhoneTab.Voicemail)
        else listOf(PhoneTab.Calls, PhoneTab.Contacts, PhoneTab.Keypad, PhoneTab.Search)

    /** The open tab, mapped onto the current layout. */
    val tab: PhoneTab
        get() {
            val t = tabs
            return when {
                chosen in t -> chosen
                chosen == PhoneTab.Calls || chosen == PhoneTab.Search -> PhoneTab.Recents
                else -> PhoneTab.Calls
            }.let { if (it in t) it else t.first() }
        }
    val recentsTab get() = if (classic) PhoneTab.Recents else PhoneTab.Calls

    private val ctxRef = ctx
    /** What's typed on the keypad; kept while you switch tabs. */
    var dial by mutableStateOf("")

    class Entry(val id: Int, val route: Route)
    private var nextId = 0
    val stack = mutableStateListOf<Entry>()

    fun select(t: PhoneTab) {
        chosen = t
        ctxRef.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("tabName", t.name).apply()
    }

    companion object { const val ClassicLayout = "classicLayout" }

    fun push(r: Route) { stack += Entry(nextId++, r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun popTo(keep: Int) { while (stack.size > keep) stack.removeAt(stack.lastIndex) }
    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

val LocalApp = staticCompositionLocalOf<AppState> { error("No app state") }
val LocalStore = staticCompositionLocalOf<PhoneStore> { error("No store") }

@Composable
fun PhoneRoot(app: AppState, store: PhoneStore) {
    val updates = rememberUpdateCenter()
    CompositionLocalProvider(LocalApp provides app, LocalStore provides store, LocalUpdates provides updates) {
        val c = LocalIos.current
        Box(Modifier.fillMaxSize().background(c.bg)) {
            // Contacts is one list, like iOS: the cards, editor and settings slide in on top of it.
            ContactsScreen()
            app.stack.forEach { e ->
                key(e.id) {
                    Page(onBack = { app.stack.remove(e) }) { back ->
                        when (val r = e.route) {
                            is Route.Contact -> ContactCard(r.id, back)
                            is Route.EditContact -> EditContactScreen(r.id, r.number, back)
                            is Route.CallInfo -> CallInfoScreen(r.group, back)
                            is Route.PickContact -> PickContactScreen(r.purpose, back)
                            Route.Settings -> PhoneSettingsScreen(back)
                            Route.BlockedList -> BlockedScreen(back)
                        }
                    }
                }
            }
            AutoUpdatePrompt("Contacts")
        }
    }
}

// ---------- First run: default Phone app and permissions ----------

val RuntimePermissions: Array<String> = buildList {
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.WRITE_CONTACTS)
    // Calls go through your Phone app; this only lets Contacts start them with one tap.
    add(Manifest.permission.CALL_PHONE)
    // Recent calls with a person, on their card (the same card as in Phone).
    add(Manifest.permission.READ_CALL_LOG)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

fun missingPermissions(ctx: Context) = RuntimePermissions.filter { ctx.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

/** Asks once for access to your contacts. "Not Now" isn't offered: there's nothing to show without them. */
@Composable
fun SetupGate(resumeTick: Int, onReady: () -> Unit, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val prefs = AppPrefs.get(ctx)
    var asked by remember { mutableStateOf(prefs.flag("askedPermissions", false)) }
    var missing by remember { mutableStateOf(missingPermissions(ctx)) }
    LaunchedEffect(resumeTick) { missing = missingPermissions(ctx) }
    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        missing = missingPermissions(ctx)
        prefs.setFlag("askedPermissions", true)
        asked = true
        onReady()
    }
    when {
        missing.isNotEmpty() && !asked -> Welcome(
            title = "Welcome to Contacts",
            text = "Contacts needs access to your contacts to show and edit them, your recent calls to show them on each card, and to start calls in your Phone app with one tap. Nothing leaves your phone.",
            button = "Continue",
        ) { perms.launch(missing.toTypedArray()) }
        else -> content()
    }
}

@Composable
private fun Welcome(title: String, text: String, button: String, secondary: String? = null, onSecondary: () -> Unit = {}, onContinue: () -> Unit) {
    val c = LocalIos.current
    Column(
        Modifier.fillMaxSize().background(c.bg).systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppGlyph()
        Spacer(Modifier.height(24.dp))
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(text, fontSize = 17.sp, color = c.secondary, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 520.dp))
        Spacer(Modifier.height(32.dp))
        Box(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(systemAccent()).tap(onClick = onContinue),
            contentAlignment = Alignment.Center,
        ) { Text(button, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        if (secondary != null) {
            Spacer(Modifier.height(10.dp))
            Text(secondary, color = systemAccent(), fontSize = 17.sp, modifier = Modifier.tap(onClick = onSecondary).padding(12.dp))
        }
    }
}

@Composable
fun AppGlyph() {
    Box(
        Modifier.size(96.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFB8BDC7), Color(0xFF7D828D)))),
        contentAlignment = Alignment.Center,
    ) { Icon(PhoneIcons.Person, null, tint = Color.White, modifier = Modifier.size(58.dp)) }
}

fun openAppSettings(ctx: Context) {
    runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }
}
