package com.clerk.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp

/**
 * Presentation knobs an embedding app can set for the prebuilt UI, beyond what
 * [com.clerk.api.ui.ClerkTheme] already covers.
 *
 * Every field is nullable or carries the SDK's current behaviour as its default, so an app that
 * provides nothing renders exactly as before. Supply the whole object once, around the SDK view:
 * ```
 * CompositionLocalProvider(LocalClerkUiStyle provides ClerkUiStyle(buttonRadius = 24.dp)) {
 *   AuthView(...)
 * }
 * ```
 *
 * @property buttonRadius Corner radius for buttons only; `null` uses
 *   [com.clerk.api.ui.ClerkDesign.borderRadius]. Buttons and input fields share one radius
 *   otherwise, so this is what lets a host draw a pill-shaped call to action while its text fields
 *   keep the theme's radius.
 * @property showContinueIcon Whether the "Continue" buttons of the auth flow show their trailing
 *   triangle icon. `false` leaves the label centred on its own.
 * @property authTitleStyle Text style for auth screen titles; `null` uses the SDK's current
 *   22sp/28sp medium-weight title.
 * @property linkDecoration Decoration applied to link-style text buttons; `null` leaves them
 *   undecorated. This reaches a text button's own `textStyle` argument too, so a caller that passes
 *   a style still gets the host's decoration.
 * @property contentPadding Horizontal content padding of the auth scaffold; `null` uses the SDK's
 *   current 18dp.
 */
@Immutable
public data class ClerkUiStyle(
  val buttonRadius: Dp? = null,
  val showContinueIcon: Boolean = true,
  val authTitleStyle: TextStyle? = null,
  val linkDecoration: TextDecoration? = null,
  val contentPadding: Dp? = null,
)

/**
 * The [ClerkUiStyle] in effect for the composition.
 *
 * The SDK never provides this local itself -- it re-enters its own theme per component, which
 * re-provides only the theme's locals -- so a value provided outside a Clerk view reaches every
 * component inside it. Defaults to `ClerkUiStyle()`, which is the SDK's stock appearance.
 */
@SuppressLint("ComposeCompositionLocalUsage")
public val LocalClerkUiStyle: ProvidableCompositionLocal<ClerkUiStyle> = staticCompositionLocalOf {
  ClerkUiStyle()
}

/**
 * The shape buttons are drawn with: [ClerkUiStyle.buttonRadius] when the host set one, otherwise
 * [ClerkMaterialTheme.shape], which every other surface shares.
 */
internal val clerkButtonShape: Shape
  @Composable
  get() =
    LocalClerkUiStyle.current.buttonRadius?.let { RoundedCornerShape(it) }
      ?: ClerkMaterialTheme.shape

/**
 * The text style a link-style text button draws with: [base] carrying [ClerkUiStyle.linkDecoration]
 * when the host set one, and [base] untouched when it did not.
 */
@Composable
internal fun linkTextStyle(base: TextStyle): TextStyle =
  LocalClerkUiStyle.current.linkDecoration?.let { base.copy(textDecoration = it) } ?: base
