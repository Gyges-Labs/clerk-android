package com.clerk.ui.core.error

import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.ui.R
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

/** The copy `ClerkResult.errorMessage` produces for a failure it classifies as offline. */
private const val OFFLINE_MESSAGE =
  "No internet connection detected. Please check your network connection and try again."

class ClerkErrorStringsTest {

  private fun failure(json: String) =
    ClerkResult.apiFailure<ClerkErrorResponse>(
      Json { ignoreUnknownKeys = true }.decodeFromString<ClerkErrorResponse>(json)
    )

  // ---- errorStringRes -------------------------------------------------------------

  @Test
  fun `prefers the copy written for the failing field`() {
    val withParam = errorStringRes("form_param_format_invalid", "email_address")
    assertEquals(R.string.clerk_error_form_param_format_invalid__email_address, withParam)
    assertNotEquals(
      errorStringRes("form_param_format_invalid", null),
      withParam,
      "the field-specific entry must not resolve to the generic one",
    )
  }

  @Test
  fun `falls back to the generic copy when the field has none of its own`() {
    assertEquals(
      R.string.clerk_error_form_param_format_invalid,
      errorStringRes("form_param_format_invalid", "some_field_with_no_copy"),
    )
  }

  @Test
  fun `password sign-in chooses recovery copy even when the API names the password field`() {
    val signInResources =
      mapOf(
        "form_password_compromised" to R.string.clerk_error_form_password_compromised__sign_in,
        "form_password_pwned" to R.string.clerk_error_form_password_pwned__sign_in,
        "form_password_untrusted" to R.string.clerk_error_form_password_untrusted__sign_in,
      )
    for ((code, id) in signInResources) {
      assertEquals(id, errorStringRes(code, "password", passwordSignIn = true))
    }
    assertEquals(
      R.string.clerk_error_form_password_pwned,
      errorStringRes("form_password_pwned", "password"),
    )
  }

  @Test
  fun `resolves a code that takes no field`() {
    assertEquals(
      R.string.clerk_error_form_password_incorrect,
      errorStringRes("form_password_incorrect", null),
    )
  }

  @Test
  fun `resolves the synthetic offline code`() {
    assertEquals(R.string.clerk_error_network_error, errorStringRes("network_error", null))
  }

  @Test
  fun `has no copy for an unknown code`() {
    assertNull(errorStringRes("a_code_clerk_has_never_sent", null))
    assertNull(errorStringRes("a_code_clerk_has_never_sent", "email_address"))
    assertNull(errorStringRes(null, "email_address"))
    assertNull(errorStringRes("", "email_address"))
  }

  /**
   * Guards the two halves of the generated table against drifting apart: every `clerk_error_*`
   * resource the module declares must be reachable through [errorStringRes] under its own code, and
   * must be the exact resource that code resolves to.
   */
  @Test
  fun `every declared error resource is reachable under its own code`() {
    val declared =
      Class.forName("com.clerk.ui.R\$string")
        .declaredFields
        .filter { it.name.startsWith("clerk_error_") }
        .associate { it.name.removePrefix("clerk_error_") to it.getInt(null) }

    assertTrue(declared.size >= 74, "expected the generated table, found ${declared.size} entries")
    declared.forEach { (code, id) ->
      val apiCode = code.substringBefore("__")
      val variant = code.substringAfter("__", "")
      val actual =
        if (variant == "sign_in") errorStringRes(apiCode, "password", passwordSignIn = true)
        else errorStringRes(apiCode, variant)
      assertEquals(id, actual, "clerk_error_$code is not reachable")
    }
  }

  // ---- toAuthError ----------------------------------------------------------------

  @Test
  fun `keeps the code and the failing field from an API failure`() {
    val error =
      failure(
          """
          {"errors":[{"message":"is invalid","long_message":"Email address is invalid.",
          "code":"form_param_format_invalid","meta":{"param_name":"email_address"}}]}
          """
        )
        .toAuthError()

    assertEquals("form_param_format_invalid", error.code)
    assertEquals("email_address", error.paramName)
    assertEquals("Email address is invalid.", error.message)
  }

  @Test
  fun `keeps the code when the API names no field`() {
    val error =
      failure("""{"errors":[{"message":"Incorrect password","code":"form_password_incorrect"}]}""")
        .toAuthError()

    assertEquals("form_password_incorrect", error.code)
    assertNull(error.paramName)
  }

  @Test
  fun `reads the code off the first error only`() {
    val error =
      failure(
          """
          {"errors":[{"code":"form_password_incorrect","message":"first"},
          {"code":"form_identifier_not_found","message":"second"}]}
          """
        )
        .toAuthError()

    assertEquals("form_password_incorrect", error.code)
  }

  @Test
  fun `carries no code when the API sends none`() {
    val error = failure("""{"errors":[{"message":"Something went wrong"}]}""").toAuthError()

    assertNull(error.code)
    assertNull(error.paramName)
    assertNotNull(error.message)
  }

  @Test
  fun `ignores a param_name that is not a string`() {
    val error =
      failure(
          """{"errors":[{"code":"form_param_nil","message":"x","meta":{"param_name":{"a":1}}}]}"""
        )
        .toAuthError()

    assertEquals("form_param_nil", error.code)
    assertNull(error.paramName)
  }

  // ---- the synthetic offline code --------------------------------------------------

  @Test
  fun `labels an offline IO failure with the synthetic code`() {
    assertEquals("network_error", networkErrorCodeOrNull(IOException("timeout"), OFFLINE_MESSAGE))
  }

  @Test
  fun `leaves an IO failure raised while online unlabelled`() {
    assertNull(networkErrorCodeOrNull(IOException("reset"), "Error occurred with unknown message."))
  }

  @Test
  fun `leaves a non-IO failure unlabelled`() {
    assertNull(networkErrorCodeOrNull(IllegalStateException("boom"), OFFLINE_MESSAGE))
    assertNull(networkErrorCodeOrNull(null, OFFLINE_MESSAGE))
  }

  @Test
  fun `leaves an IO failure unlabelled while the SDK reports the device online`() {
    // NetworkConnectivityMonitor reports connected unless it has been told otherwise, so
    // ClerkResult.errorMessage does not classify this as offline and no code is synthesised.
    val failure = ClerkResult.Failure<ClerkErrorResponse>(error = null, throwable = IOException())

    assertNull(failure.toAuthError().code)
    assertEquals("Error occurred with unknown message.", failure.toAuthError().message)
  }
}
