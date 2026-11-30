package com.clerk.ui.core.error

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.clerk.ui.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The display helper treats a blank resource as "this language has no SDK copy" and falls through
 * to the API's own message. These assertions pin the resource values that behaviour depends on,
 * because a stray non-blank default would silently replace the server's wording with an empty
 * snackbar.
 */
@RunWith(RobolectricTestRunner::class)
class ClerkErrorResourcesTest {

  private val context: Context
    get() = ApplicationProvider.getApplicationContext()

  @Test
  fun englishDefersToTheApiWhereTheSdkHasNoCopyOfItsOwn() {
    // The API already answers these in English, so the SDK adds nothing by restating them.
    assertEquals("", context.getString(R.string.clerk_error_form_password_incorrect))
    assertEquals("", context.getString(R.string.clerk_error_form_identifier_not_found))
    assertEquals("", context.getString(R.string.clerk_error_too_many_requests))
  }

  @Test
  fun englishCarriesCopyTheApiCannotProvide() {
    // The device is offline, so there is no API response to fall through to.
    assertEquals(
      "No internet connection. Check your network connection and try again.",
      context.getString(R.string.clerk_error_network_error),
    )
  }

  @Test
  fun everySupportedLanguageHasLocalizedErrorMessages() {
    val ids =
      Class.forName("com.clerk.ui.R\$string")
        .declaredFields
        .filter { it.name.startsWith("clerk_error_") }
        .associate { it.name to it.getInt(null) }
    val languages =
      listOf(
        "ar",
        "de",
        "el",
        "es",
        "fr",
        "hi",
        "it",
        "ja",
        "ko",
        "pl",
        "pt",
        "ro",
        "ru",
        "tr",
        "uk",
        "zh-CN",
      )
    val english = resourcesFor("en")
    for (language in languages) {
      val localized = resourcesFor(language)
      assertNotEquals(
        "$language gives the same instruction for password sign-in and setup",
        localized.getString(R.string.clerk_error_form_password_pwned),
        localized.getString(R.string.clerk_error_form_password_pwned__sign_in),
      )
      for ((name, id) in ids) {
        val text = localized.getString(id)
        assertTrue("$language/$name is empty", text.isNotBlank())
        assertNotEquals("$language/$name falls back to English", english.getString(id), text)
      }
    }
  }

  private fun resourcesFor(language: String) =
    context
      .createConfigurationContext(
        Configuration(context.resources.configuration).apply {
          setLocale(Locale.forLanguageTag(language))
        }
      )
      .resources
}
