package com.clerk.ui.signin.password.reset

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.clerk.api.Clerk
import com.clerk.api.auth.Auth
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.model.error.Error
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.resetPassword
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.auth.PreviewAuthStateProvider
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

@RunWith(RobolectricTestRunner::class)
class ResetPasswordPolicyErrorTest {
  @get:Rule val compose = createComposeRule()

  @After fun tearDown() = unmockkAll()

  @Test
  fun resetDisplaysTheMinimumFromTheInstance() {
    val password = "Abcd1234"
    val detail = "Your password must contain at least 12 characters."
    val signIn = mockk<SignIn>()
    val auth = mockk<Auth> { every { currentSignIn } returns signIn }
    mockkObject(Clerk)
    every { Clerk.auth } returns auth
    mockkStatic("com.clerk.api.signin.SignInExtensionsKt")
    val failure =
      Error(
        code = "form_password_length_too_short",
        message = "Password is too short",
        longMessage = detail,
      )
    coEvery { signIn.resetPassword(newPassword = password, signOutOfOtherSessions = false) } returns
      ClerkResult.apiFailure(ClerkErrorResponse(listOf(failure)))

    compose.setContent {
      PreviewAuthStateProvider { SignInSetNewPasswordView(onAuthComplete = {}) }
    }
    val fields = ClerkTestTags.Auth.SessionTask.ResetPassword
    compose.onNodeWithTag(fields.newPassword).performTextInput(password)
    compose.onNodeWithTag(fields.confirmPassword).performTextInput(password)
    compose.onNodeWithTag(fields.submitButton).performClick()

    compose.waitUntil(timeoutMillis = 5_000) {
      compose.onAllNodesWithText(detail).fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithText(detail).assertIsDisplayed()
  }
}
