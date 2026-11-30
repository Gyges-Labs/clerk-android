package com.clerk.ui.auth

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import com.clerk.ui.R
import com.clerk.ui.core.error.localizedAuthErrorMessage
import kotlinx.coroutines.launch

@Composable
internal fun AuthStateEffects(
  authState: AuthState,
  state: AuthenticationViewState,
  snackbarHostState: SnackbarHostState,
  onAuthComplete: () -> Unit,
  passwordSignIn: Boolean = false,
  onReset: () -> Unit = {},
) {
  val defaultErrorMessage = stringResource(R.string.something_went_wrong_please_try_again)
  // Resolved here rather than in the effect below: the error state carries the API's code, and
  // turning that into copy is a resource lookup, which only composition can do.
  val errorState = state as? AuthenticationViewState.Error
  val errorMessage =
    if (errorState == null) defaultErrorMessage
    else localizedAuthErrorMessage(errorState, defaultErrorMessage, passwordSignIn)
  val snackbarScope = rememberCoroutineScope()
  LaunchedEffect(state, errorMessage) {
    when (state) {
      is AuthenticationViewState.Error -> {
        snackbarScope.launch { snackbarHostState.showSnackbar(errorMessage) }
        onReset()
      }
      AuthenticationViewState.NotStarted -> authState.clearBackStack()
      is AuthenticationViewState.Success.SignIn -> {
        authState.setToStepForStatus(state.signIn, onAuthComplete = onAuthComplete)
        onReset()
      }
      is AuthenticationViewState.Success.SignUp -> {
        authState.setToStepForStatus(state.signUp, onAuthComplete = onAuthComplete)
        onReset()
      }
      is AuthenticationViewState.Success.SessionTaskComplete -> {
        authState.handleSessionTaskCompletion(state.session, onAuthComplete)
        onReset()
      }
      else -> Unit
    }
  }
}
