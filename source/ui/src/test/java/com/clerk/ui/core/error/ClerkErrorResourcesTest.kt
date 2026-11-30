package com.clerk.ui.core.error

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.clerk.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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
  fun japaneseCarriesCopyForEveryDeclaredCode() {
    RuntimeEnvironment.setQualifiers("+ja")
    val declared =
      Class.forName("com.clerk.ui.R\$string")
        .declaredFields
        .filter { it.name.startsWith("clerk_error_") }
        .map { it.name to it.getInt(null) }

    assertTrue("expected the generated table, found ${declared.size}", declared.size >= 74)
    declared.forEach { (name, id) ->
      assertTrue("$name has no Japanese copy", context.getString(id).isNotBlank())
    }
  }
}
