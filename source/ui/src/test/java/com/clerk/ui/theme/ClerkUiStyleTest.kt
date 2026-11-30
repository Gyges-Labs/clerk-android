package com.clerk.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClerkUiStyleTest {

  @Test
  fun defaultsLeaveEveryKnobToTheSdk() {
    val style = ClerkUiStyle()

    assertNull(style.buttonRadius)
    assertNull(style.authTitleStyle)
    assertNull(style.linkDecoration)
    assertNull(style.contentPadding)
    assertTrue(style.showContinueIcon)
  }

  @Test
  fun defaultInstancesAreEqualSoProvidingOneDoesNotInvalidate() {
    assertEquals(ClerkUiStyle(), ClerkUiStyle())
  }

  @Test
  fun copyKeepsTheKnobsItWasNotAskedToChange() {
    val style =
      ClerkUiStyle(
        buttonRadius = 24.dp,
        showContinueIcon = false,
        authTitleStyle = TextStyle(fontSize = 30.sp),
        linkDecoration = TextDecoration.Underline,
        contentPadding = 12.dp,
      )

    val narrowed = style.copy(contentPadding = 4.dp)

    assertEquals(24.dp, narrowed.buttonRadius)
    assertEquals(false, narrowed.showContinueIcon)
    assertEquals(TextStyle(fontSize = 30.sp), narrowed.authTitleStyle)
    assertEquals(TextDecoration.Underline, narrowed.linkDecoration)
    assertEquals(4.dp, narrowed.contentPadding)
  }
}
