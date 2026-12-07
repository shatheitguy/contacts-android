package com.contacts.shatheitguy

import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import com.contacts.shatheitguy.data.Numbers
import com.contacts.shatheitguy.data.PhoneStore
import com.contacts.shatheitguy.ui.AppPrefs
import com.contacts.shatheitguy.ui.AppState
import com.contacts.shatheitguy.ui.PhoneRoot
import com.contacts.shatheitguy.ui.PhoneTheme
import com.contacts.shatheitguy.ui.Route
import com.contacts.shatheitguy.ui.SetupGate

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)
    private lateinit var app: AppState
    private lateinit var store: PhoneStore

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        com.contacts.shatheitguy.ui.applyRotation(this)
        window.isNavigationBarContrastEnforced = false
        useHighRefreshRate()
        app = AppState(this)
        store = PhoneStore.get(this)
        store.sortByLast = AppPrefs.get(this).flag(SortByLast, false)
        handle(intent)
        setContent {
            PhoneTheme {
                SetupGate(resumeTick.intValue, onReady = { store.start() }) { PhoneRoot(app, store) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        store.start()
    }

    override fun onStop() {
        super.onStop()
        store.stop()
    }

    override fun onResume() {
        super.onResume()
        com.contacts.shatheitguy.ui.applyRotation(this)
        useHighRefreshRate()
        resumeTick.intValue++
    }

    /** Opens a contact other apps asked to show, or a new card for a number they want saved. */
    private fun handle(i: Intent?) {
        i ?: return
        val data = i.data
        when (i.action) {
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> {
                val id = data?.let { contactId(it) } ?: return
                app.popTo(0)
                app.push(if (i.action == Intent.ACTION_EDIT) Route.EditContact(id) else Route.Contact(id))
            }
            Intent.ACTION_INSERT, Intent.ACTION_INSERT_OR_EDIT -> {
                val number = i.getStringExtra(ContactsContract.Intents.Insert.PHONE)
                    ?: data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
                app.popTo(0)
                app.push(Route.EditContact(null, number?.let { Numbers.normalize(it) }))
            }
        }
    }

    /** The contact id in a contacts link (by id or by lookup key). */
    private fun contactId(uri: android.net.Uri): Long? = runCatching {
        ContactsContract.Contacts.lookupContact(contentResolver, uri)?.lastPathSegment?.toLongOrNull()
            ?: uri.lastPathSegment?.toLongOrNull()
    }.getOrNull()

    companion object {
        const val ExtraTab = "tab"
        const val SortByLast = "sortByLast"
    }
}
