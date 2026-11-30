package com.clerk.ui.signin

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.clerk.api.Clerk
import com.clerk.api.auth.Auth
import com.clerk.api.auth.types.Strategy
import com.clerk.api.network.model.environment.UserSettings
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.model.error.Error
import com.clerk.api.network.model.factor.Factor
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.clerk.api.sso.OAuthProvider
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.R
import com.clerk.ui.auth.PreviewAuthStateProvider
import com.clerk.ui.signin.alternativemethods.SignInFactorAlternativeMethodsView
import com.clerk.ui.signin.password.forgot.SignInFactorOneForgotPasswordView
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ja-rJP")
class AlternativeSignInErrorTest {
  @get:Rule val compose = createComposeRule()

  @After fun tearDown() = unmockkAll()

  @Test
  fun forgotPasswordShowsLocalizedSocialSignInFailure() {
    assertSocialFailure {
      SignInFactorOneForgotPasswordView(onClickFactor = {}, onAuthComplete = {})
    }
  }

  @Test
  fun alternativeMethodsShowsLocalizedSocialSignInFailure() {
    assertSocialFailure {
      SignInFactorAlternativeMethodsView(
        currentFactor = Factor(strategy = Strategy.Password.value),
        onAuthComplete = {},
      )
    }
  }

  private fun assertSocialFailure(screen: @Composable () -> Unit) {
    val google = OAuthProvider.GOOGLE
    val signIn = mockk<SignIn>(relaxed = true)
    val auth = mockk<Auth> { every { currentSignIn } returns signIn }
    val social =
      UserSettings.SocialConfig(
        enabled = true,
        required = false,
        authenticatable = true,
        strategy = google.strategy,
        notSelectable = false,
        name = "Google",
      )
    mockkObject(Clerk)
    every { Clerk.auth } returns auth
    every { Clerk.socialProviders } returns mapOf(google.strategy to social)
    mockkStatic("com.clerk.ui.signin.SignInRedirectKt")
    coEvery { authenticateWithRedirect(signIn, google, any()) } returns
      ClerkResult.apiFailure(
        ClerkErrorResponse(
          listOf(Error(code = "too_many_requests", message = "Too many requests."))
        )
      )
    val expected =
      ApplicationProvider.getApplicationContext<Context>()
        .getString(R.string.clerk_error_too_many_requests)
    compose.setContent { PreviewAuthStateProvider { screen() } }
    compose.onNodeWithTag(ClerkTestTags.Auth.socialProviderButton(google.strategy)).performClick()
    compose.waitUntil(timeoutMillis = 5_000) {
      compose.onAllNodesWithText(expected).fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithText(expected).assertIsDisplayed()
  }
}
