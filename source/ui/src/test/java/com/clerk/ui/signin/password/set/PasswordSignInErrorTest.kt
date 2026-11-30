package com.clerk.ui.signin.password.set

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.clerk.api.Clerk
import com.clerk.api.auth.Auth
import com.clerk.api.auth.types.Strategy
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.model.error.Error
import com.clerk.api.network.model.factor.Factor
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.verifyWithPassword
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.R
import com.clerk.ui.auth.PreviewAuthStateProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PasswordSignInErrorTest {
  @get:Rule val compose = createComposeRule()

  @After fun tearDown() = unmockkAll()

  @Test
  fun breachedPasswordOffersResetOnTheSignInScreen() {
    assertSnackbar(
      "form_password_pwned",
      message(R.string.clerk_error_form_password_pwned__sign_in),
    )
  }

  @Test
  @Config(qualifiers = "ja-rJP")
  fun japaneseWrongPasswordUsesLocalizedCopy() {
    assertSnackbar("form_password_incorrect", message(R.string.clerk_error_form_password_incorrect))
  }

  @Test
  fun englishBlankResourceDisplaysTheServerMessage() {
    assertSnackbar("form_password_incorrect", SERVER_MESSAGE)
  }

  @Test
  fun unknownCodeDisplaysTheServerMessage() {
    assertSnackbar("new_server_code", SERVER_MESSAGE)
  }

  private fun message(id: Int): String =
    ApplicationProvider.getApplicationContext<Context>().getString(id)

  private fun assertSnackbar(code: String, expected: String) {
    val signIn = mockk<SignIn>(relaxed = true)
    val auth = mockk<Auth> { every { currentSignIn } returns signIn }
    mockkObject(Clerk)
    every { Clerk.auth } returns auth
    mockkStatic("com.clerk.api.signin.SignInExtensionsKt")
    val failure =
      Error(
        code = code,
        message = SERVER_MESSAGE,
        longMessage = SERVER_MESSAGE,
        meta = buildJsonObject { put("param_name", "password") },
      )
    coEvery { signIn.verifyWithPassword(any()) } returns
      ClerkResult.apiFailure(ClerkErrorResponse(listOf(failure)))
    compose.setContent {
      PreviewAuthStateProvider {
        SignInFactorOnePasswordView(
          factor = Factor(strategy = Strategy.Password.value, safeIdentifier = "test@example.com"),
          onAuthComplete = {},
        )
      }
    }
    compose.onNode(hasSetTextAction()).performTextInput("example password")
    compose.onNodeWithTag(ClerkTestTags.Auth.SignIn.continueButton).performClick()
    compose.waitUntil(timeoutMillis = 5_000) {
      compose.onAllNodesWithText(expected).fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithText(expected).assertIsDisplayed()
  }

  private companion object {
    const val SERVER_MESSAGE = "Server detail for this attempt."
  }
}
