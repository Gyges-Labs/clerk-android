package com.clerk.ui.auth

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.clerk.api.Clerk
import com.clerk.api.auth.Auth
import com.clerk.api.network.model.environment.UserSettings
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signup.SignUp
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.sso.OAuthResult
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.navigation.clerkNavigationForwardTransition
import com.clerk.ui.navigation.clerkNavigationPopTransition
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AuthViewOAuthSignUpNavigationTest {

  @get:Rule val composeTestRule = createComposeRule()

  @After
  fun tearDown() {
    unmockkAll()
  }

  @Test
  fun goingBackAfterAnOAuthSignUpKeepsProfileDetailsClosed() {
    val google = OAuthProvider.GOOGLE
    val requiredFields = listOf("legal_accepted")
    val signUp =
      SignUp(
        id = "sign_up_google",
        status = SignUp.Status.MISSING_REQUIREMENTS,
        requiredFields = requiredFields,
        optionalFields = emptyList(),
        missingFields = requiredFields,
        unverifiedFields = emptyList(),
        verifications = emptyMap(),
        passwordEnabled = false,
      )
    val auth = mockk<Auth>()
    val noTransition = EnterTransition.None togetherWith ExitTransition.None
    mockkStatic("com.clerk.ui.navigation.ClerkNavigationTransitionKt")
    every { clerkNavigationForwardTransition() } returns noTransition
    every { clerkNavigationPopTransition() } returns noTransition
    mockkObject(Clerk)
    every { Clerk.auth } returns auth
    every { Clerk.isInitialized } returns MutableStateFlow(true)
    every { Clerk.enabledFirstFactorAttributes } returns listOf("email_address")
    every { Clerk.termsUrl } returns "https://example.com/terms"
    every { Clerk.socialProviders } returns
      mapOf(
        google.strategy to
          UserSettings.SocialConfig(
            enabled = true,
            required = false,
            authenticatable = true,
            strategy = google.strategy,
            notSelectable = false,
            name = "Google",
          )
      )
    every { auth.currentSignUp } returns signUp
    coEvery {
      auth.signInWithOAuth(provider = google, transferable = true, redirectUrl = any())
    } returns ClerkResult.success(OAuthResult(signUp = signUp))

    composeTestRule.setContent {
      AuthView(persistIdentifiers = false, preferGoogleOneTap = false, isDismissible = false)
    }

    composeTestRule.onNodeWithText("Continue with Google").performClick()
    composeTestRule.waitUntilExactlyOneExists(hasText("Profile details"), timeoutMillis = 5_000)
    composeTestRule.onNodeWithTag(ClerkTestTags.Auth.SignUp.legalAccepted).assertIsDisplayed()

    composeTestRule.onNodeWithContentDescription("Back").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Profile details").assertDoesNotExist()
    composeTestRule.onNodeWithText("Continue with Google").assertIsDisplayed()
  }
}
