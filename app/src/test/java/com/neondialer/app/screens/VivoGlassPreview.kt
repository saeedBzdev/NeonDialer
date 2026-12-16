package com.neondialer.app.screens

import android.os.Build
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.neondialer.app.compat.BlurPolicy
import com.neondialer.app.data.Contact
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Tab
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.MainScreen
import com.neondialer.app.ui.main.NoopActions
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.NeonTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import java.io.File

/** 1.3.1: Recents (dark Liquid Glass) as a vivo phone draws it, without the live blur. Fictional data. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-port-xhdpi")
class VivoGlassPreview {
    @get:Rule val compose = createComposeRule()
    private val out = File(System.getProperty("user.dir"), "../previews-v1.3.1").canonicalFile.also { it.mkdirs() }
    private val now = 1_764_870_000_000L
    private val h = 3_600_000L

    private fun c(id: Long, name: String, n: String) =
        Contact(id = id, lookupKey = "lk$id", name = name, starred = false, photoUri = null, phones = listOf(PhoneItem(n, Phone.TYPE_MOBILE, null)))

    @Test fun recentsDarkGlassVivo() {
        ReflectionHelpers.setStaticField(Build::class.java, "MANUFACTURER", "vivo")
        ReflectionHelpers.setStaticField(Build::class.java, "BRAND", "vivo")
        assertFalse(BlurPolicy.enabled)
        val st = DialerState().apply {
            tab = Tab.RECENTS
            contacts = listOf(c(1, "Alex Morgan", "+1 555 0101"), c(2, "Bella Chen", "+1 555 0102"))
            calls = (0 until 14).map { i ->
                CallEntry(i + 1L, "+1 555 01${10 + i}", listOf("Alex Morgan", "Bella Chen", null)[i % 3],
                    listOf(CallType.OUTGOING, CallType.MISSED, CallType.INCOMING)[i % 3], now - (i * 5 + 1) * h, 60L * i)
            }
            isDefault = true; hasCallLogPermission = true; hasContactsPermission = true; nowMs = now
        }
        val s = SettingsState(onboarded = true, lang = Lang.EN, langExplicit = true, jalaliPref = false, theme = ThemeMode.DARK, style = UiStyle.GLASS)
        compose.setContent { CompositionLocalProvider(LocalAnimate provides false) { NeonTheme(s) { MainScreen(st, s, NoopActions) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(out, "recents_dark_glass_vivo.png").path)
    }
}
