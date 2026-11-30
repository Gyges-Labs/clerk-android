package com.clerk.ui.theme

import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.drawToBitmap
import com.clerk.api.ui.ClerkDesign
import com.clerk.api.ui.ClerkTheme
import com.clerk.ui.ClerkTestTags
import com.clerk.ui.auth.AuthView
import com.clerk.ui.auth.ClerkAuthStartConfig
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthViewStyleRenderTest {
  @get:Rule val compose = createComposeRule()

  private lateinit var view: View

  @Before
  fun setUp() {
    mockkObject(ClerkAuthStartConfig)
    every { ClerkAuthStartConfig.enabledFirstFactorAttributes } returns
      listOf("email_address", "phone_number")
    every { ClerkAuthStartConfig.applicationName } returns "Example"
  }

  @After fun tearDown() = unmockkAll()

  @Test
  fun defaultShowsTheContinueIconAndUsesTheClerkThemeShape() {
    render(null)
    assertEquals(22.sp, textStyle("Continue to Example").fontSize)
    assertTrue(textStyle("Use phone number").textDecoration in listOf(null, TextDecoration.None))
    val button = compose.onNodeWithTag(ClerkTestTags.Auth.Start.continueButton)
    assertEquals(18f, button.getBoundsInRoot().left.value, 1f)
    assertTrue(labelCenter() < button.centerX() - 2f)
    assertEquals(Color.Black, cornerPixel(button))
  }

  @Test
  fun hostOverridesChangeTheRenderedAuthView() {
    render(
      ClerkUiStyle(
        authTitleStyle = TextStyle(fontSize = 30.sp),
        contentPadding = 6.dp,
        buttonRadius = 24.dp,
        showContinueIcon = false,
        linkDecoration = TextDecoration.Underline,
      )
    )
    assertEquals(30.sp, textStyle("Continue to Example").fontSize)
    assertEquals(TextDecoration.Underline, textStyle("Use phone number").textDecoration)
    val button = compose.onNodeWithTag(ClerkTestTags.Auth.Start.continueButton)
    assertEquals(6f, button.getBoundsInRoot().left.value, 1f)
    assertEquals(button.centerX(), labelCenter(), 1f)
    assertEquals(Color.White, cornerPixel(button))
  }

  private fun render(style: ClerkUiStyle?) {
    val theme =
      ClerkTheme(
        colors = DefaultColors.light.copy(primary = Color.Black, background = Color.White),
        design = ClerkDesign(borderRadius = 0.dp),
      )
    compose.setContent {
      view = LocalView.current
      if (style == null) {
        AuthView(
          clerkTheme = theme,
          initialIdentifier = "test@example.com",
          persistIdentifiers = false,
        )
      } else {
        CompositionLocalProvider(LocalClerkUiStyle provides style) {
          AuthView(
            clerkTheme = theme,
            initialIdentifier = "test@example.com",
            persistIdentifiers = false,
          )
        }
      }
    }
  }

  private fun SemanticsNodeInteraction.centerX(): Float =
    getBoundsInRoot().let { (it.left.value + it.right.value) / 2 }

  private fun labelCenter(): Float =
    compose.onNodeWithText("Continue", useUnmergedTree = true).centerX()

  private fun textStyle(text: String): TextStyle {
    val layouts = mutableListOf<TextLayoutResult>()
    compose.onNodeWithText(text, useUnmergedTree = true).performSemanticsAction(
      SemanticsActions.GetTextLayoutResult
    ) {
      it(layouts)
    }
    return layouts.single().layoutInput.style
  }

  private fun cornerPixel(button: SemanticsNodeInteraction): Color {
    val bounds = button.fetchSemanticsNode().boundsInWindow
    return compose.runOnIdle {
      val root = view.rootView
      val origin = IntArray(2)
      root.getLocationInWindow(origin)
      val image = root.drawToBitmap()
      Color(image.getPixel(bounds.left.toInt() - origin[0] + 2, bounds.top.toInt() - origin[1] + 2))
    }
  }
}
