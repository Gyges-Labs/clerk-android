package com.clerk.ui.signin.password.reset

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import com.clerk.api.ui.ClerkTheme
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.auth.PreviewAuthStateProvider
import com.clerk.ui.theme.DefaultColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResetPasswordFieldColorTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun populatedPasswordRetainsTheInputForegroundAfterFocusMoves() {
    val theme =
      ClerkTheme(
        colors =
          DefaultColors.light.copy(
            background = Color.White,
            foreground = Color.Black,
            input = Color.Black,
            inputForeground = Color.White,
          )
      )
    compose.setContent {
      PreviewAuthStateProvider { SignInSetNewPasswordView(clerkTheme = theme, onAuthComplete = {}) }
    }
    val fields = ClerkTestTags.Auth.SessionTask.ResetPassword
    val password = compose.onNodeWithTag(fields.newPassword)
    val confirmation = compose.onNodeWithTag(fields.confirmPassword)
    password.performTextInput("Abcd1234")
    password.assertIsFocused()
    confirmation.performClick()
    confirmation.assertIsFocused()
    password.assertIsNotFocused()

    val layouts = mutableListOf<TextLayoutResult>()
    password.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
    assertEquals(Color.White, layouts.single().layoutInput.style.color)
  }
}
