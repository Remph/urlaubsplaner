// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.LocaleList
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.remph.urlaubsplaner.core.balance.VacationDays
import de.remph.urlaubsplaner.core.balance.YearEntitlement
import de.remph.urlaubsplaner.core.holidays.Bundesland
import de.remph.urlaubsplaner.core.settings.UserSettings
import de.remph.urlaubsplaner.settings.LanguageChoice
import de.remph.urlaubsplaner.widget.UrlaubsplanerWidgetReceiver
import de.remph.urlaubsplaner.widget.WidgetConfigActivity
import de.remph.urlaubsplaner.widget.WidgetLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.MonthDay

/**
 * A phone set to a language the app has no texts for. Everything on the screen, texts, dates, digits
 * and direction, has to be in the one language the app falls back to, not in a mix.
 */
@RunWith(AndroidJUnit4::class)
class ThirdLanguageTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<UrlaubsplanerApp>()
    private val year get() = LocalDate.now(app.clock).year

    private fun fill() =
        runBlocking {
            app.repository.saveSettings(UserSettings(land = Bundesland.NORDRHEIN_WESTFALEN))
            app.repository.saveEntitlement(
                YearEntitlement(year, VacationDays.of(30), VacationDays.ZERO, MonthDay.of(3, 31)),
            )
        }

    private fun waitForText(text: String) =
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun openTab(name: String) {
        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        compose.onNode(hasText(name) and tab).performClick()
    }

    private fun left(text: String) =
        compose
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .boundsInRoot.left

    /**
     * The month view counts a dragged finger's column from the left, and there is no language here
     * that runs the other way.
     */
    @Test
    fun `the app never mirrors its layout`() {
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL)
    }

    @Test
    @Config(qualifiers = "tr")
    fun `a Turkish phone gets German weekday names beside the German texts`() {
        fill()
        openTab("Einstellungen")

        waitForText("Mo bis Fr")
        compose.onNodeWithText("Arbeitstage").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl")
    fun `an Arabic phone gets the calendar from left to right, Monday first`() {
        fill()
        openTab("Kalender")
        waitForText("Mo")

        // Dragging over the days counts the columns from the left.
        assertTrue(left("Mo") < left("Di"))
        assertTrue(left("Di") < left("So"))
        assertEquals(
            View.LAYOUT_DIRECTION_LTR,
            compose.activity.window.decorView.layoutDirection,
        )
    }

    /** AppCompat puts a configuration of its own over the activity's for the dark mode. */
    @Test
    @Config(qualifiers = "ar-rEG-ldrtl", sdk = [32, 35])
    fun `the dark mode chosen in the app keeps the fallback language`() {
        val before = AppCompatDelegate.getDefaultNightMode()
        try {
            compose.runOnUiThread {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }
            compose.activityRule.scenario.recreate()

            val configuration = compose.activity.resources.configuration
            assertEquals(
                Configuration.UI_MODE_NIGHT_YES,
                configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK,
            )
            assertEquals("de", configuration.locales[0].language)
            assertEquals(View.LAYOUT_DIRECTION_LTR, configuration.layoutDirection)
        } finally {
            compose.runOnUiThread { AppCompatDelegate.setDefaultNightMode(before) }
        }
    }

    /**
     * Below Android 13 AppCompat puts the phone's own languages over the activity's once a choice
     * has been taken back.
     */
    @Test
    @Config(qualifiers = "tr", sdk = [32])
    fun `going back to the system language keeps the fallback language`() {
        fun choose(choice: LanguageChoice): Configuration {
            compose.runOnUiThread { LanguageChoice.apply(app, choice) }
            compose.waitForIdle()
            lateinit var configuration: Configuration
            compose.activityRule.scenario.onActivity { configuration = it.resources.configuration }
            return configuration
        }
        fill()
        try {
            assertEquals("en", choose(LanguageChoice.ENGLISH).locales[0].language)

            assertEquals("de", choose(LanguageChoice.SYSTEM).locales[0].language)
            compose.activityRule.scenario.recreate()
            compose.activityRule.scenario.onActivity {
                assertEquals(
                    "de",
                    it.resources.configuration.locales[0]
                        .language,
                )
            }
            openTab("Kalender")
            waitForText("Mo")
        } finally {
            compose.runOnUiThread { LanguageChoice.apply(app, LanguageChoice.SYSTEM) }
        }
    }

    @Test
    @Config(qualifiers = "fa-rIR-ldrtl")
    fun `a Persian phone gets the digits 0 to 9 in the vacation fields`() {
        fill()
        openTab("Einstellungen")
        waitForText("Urlaub $year")
        compose.onNodeWithText("Urlaub $year").performClick()

        waitForText("30")
        waitForText("31.03.")
    }

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl")
    fun `the setup screen of the widget is in the fallback language too`() {
        shadowOf(AppWidgetManager.getInstance(app)).addBoundWidget(
            23,
            AppWidgetProviderInfo().apply {
                provider = ComponentName(app, UrlaubsplanerWidgetReceiver::class.java)
            },
        )
        val intent =
            Intent(app, WidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 23)

        val activity =
            Robolectric.buildActivity(WidgetConfigActivity::class.java, intent).create().get()

        val configuration = activity.resources.configuration
        assertEquals("de", configuration.locales[0].language)
        assertEquals(View.LAYOUT_DIRECTION_LTR, configuration.layoutDirection)
    }

    /** What the phone's list of languages gives: the screens' language and the widget's. */
    private fun languages(tags: String): Pair<String, String> {
        val phone =
            app.createConfigurationContext(
                Configuration(app.resources.configuration).apply {
                    setLocales(LocaleList.forLanguageTags(tags))
                },
            )
        val screens = phone.withAppLanguage()
        val widget = WidgetLanguage.of(phone, LanguageChoice.SYSTEM)
        // The texts and the dates of one screen come from the same language.
        assertEquals(
            tags,
            screens.resources.configuration.locales[0]
                .language,
            if (screens.getString(R.string.nav_overview) == "Overview") "en" else "de",
        )
        assertEquals(
            tags,
            screens.getString(R.string.save),
            widget.context.getString(R.string.save),
        )
        return screens.resources.configuration.locales[0]
            .toLanguageTag() to widget.locale.language
    }

    @Test
    @Config(sdk = [32, 35])
    fun `the first German or English language of the phone's list decides, else German`() {
        assertEquals("de-DE" to "de", languages("de-DE"))
        assertEquals("en-GB" to "en", languages("en-GB"))
        assertEquals("de" to "de", languages("tr-TR"))
        assertEquals("en-US" to "en", languages("tr-TR,en-US"))
        assertEquals("de-DE" to "de", languages("tr-TR,de-DE"))
        assertEquals("en-GB" to "en", languages("fr-FR,en-GB,de-DE"))
        assertEquals("de" to "de", languages("ar-EG,fa-IR"))
    }

    /** Android's own choice of the texts, without the app's help. */
    @Test
    @Config(sdk = [32, 35])
    fun `Turkish before English gives the English texts`() {
        val phone =
            app.createConfigurationContext(
                Configuration(app.resources.configuration).apply {
                    setLocales(LocaleList.forLanguageTags("tr-TR,en-US"))
                },
            )

        // It used to be German: the libraries' Turkish texts made Android stop at Turkish.
        assertEquals("Overview", phone.getString(R.string.nav_overview))
    }
}
