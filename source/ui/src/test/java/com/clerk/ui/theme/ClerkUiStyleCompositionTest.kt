package com.clerk.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clerk.ui.core.button.standard.ClerkTextButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The app provides [LocalClerkUiStyle] once, outside a Clerk view, but every SDK component
 * re-enters [ClerkMaterialTheme] on its own. These tests pin the assumption that makes the knobs
 * work: re-entering the SDK theme re-provides the theme's own locals and leaves this one alone, so
 * the app's value still reaches the leaf that reads it.
 */
@RunWith(RobolectricTestRunner::class)
class ClerkUiStyleCompositionTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun appStyleSurvivesTheSdkThemeReentry() {
    val provided =
      ClerkUiStyle(
        buttonRadius = 24.dp,
        showContinueIcon = false,
        authTitleStyle = TextStyle(fontSize = 30.sp),
        linkDecoration = TextDecoration.Underline,
        contentPadding = 12.dp,
      )
    var seen: ClerkUiStyle? = null

    composeTestRule.setContent {
      CompositionLocalProvider(LocalClerkUiStyle provides provided) {
        ClerkMaterialTheme { ClerkMaterialTheme { seen = LocalClerkUiStyle.current } }
      }
    }

    assertEquals(provided, seen)
  }

  @Test
  fun withoutAnAppStyleTheStyleIsTheSdkDefault() {
    var seen: ClerkUiStyle? = null

    composeTestRule.setContent { ClerkMaterialTheme { seen = LocalClerkUiStyle.current } }

    assertEquals(ClerkUiStyle(), seen)
  }

  @Test
  fun buttonRadiusReachesTheShapeButtonsDrawWith() {
    var shape: Shape? = null

    composeTestRule.setContent {
      CompositionLocalProvider(LocalClerkUiStyle provides ClerkUiStyle(buttonRadius = 24.dp)) {
        ClerkMaterialTheme { shape = clerkButtonShape }
      }
    }

    assertEquals(RoundedCornerShape(24.dp), shape)
  }

  @Test
  fun withoutAButtonRadiusButtonsKeepTheThemeShape() {
    var shape: Shape? = null
    var themeShape: Shape? = null

    composeTestRule.setContent {
      ClerkMaterialTheme {
        shape = clerkButtonShape
        themeShape = ClerkMaterialTheme.shape
      }
    }

    assertEquals(themeShape, shape)
  }

  @Test
  fun linkDecorationReachesAnExplicitCallerStyle() {
    val callerStyle = TextStyle(fontSize = 17.sp)
    var decorated: TextStyle? = null

    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalClerkUiStyle provides ClerkUiStyle(linkDecoration = TextDecoration.Underline)
      ) {
        ClerkMaterialTheme { decorated = linkTextStyle(callerStyle) }
      }
    }

    assertEquals(callerStyle.copy(textDecoration = TextDecoration.Underline), decorated)
  }

  @Test
  fun withoutALinkDecorationTheStyleIsUntouched() {
    val callerStyle = TextStyle(fontSize = 17.sp)
    var resolved: TextStyle? = null

    composeTestRule.setContent { ClerkMaterialTheme { resolved = linkTextStyle(callerStyle) } }

    assertEquals(callerStyle, resolved)
  }

  @Test
  fun clerkTextButtonComposesUnderAnAppProvidedStyle() {
    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalClerkUiStyle provides
          ClerkUiStyle(buttonRadius = 24.dp, linkDecoration = TextDecoration.Underline)
      ) {
        ClerkTextButton(text = "Use another method", onClick = {})
      }
    }

    composeTestRule.onNodeWithText("Use another method").assertHasClickAction()
  }
}
