package com.clerk.ui.core.error

import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.network.serialization.errorMessage
import com.clerk.ui.R
import com.clerk.ui.auth.AuthenticationViewState
import java.io.IOException
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/*
 * Maps Clerk API error codes onto localized SDK copy.
 *
 * The API answers in a single language, so its message can only ever be shown verbatim. The error
 * *code* is stable and language independent, so it is carried untranslated from the failure all
 * the way to the display boundary and resolved against the caller's resources there -- the shape
 * clerk-js uses in translateError.
 *
 * A code with no SDK copy -- or one whose copy is blank in the current language -- falls through
 * to the server's message, so adding a language never removes information.
 */

/** Meta key the API uses to name the form field a validation error belongs to. */
private const val PARAM_NAME = "param_name"

/**
 * Synthetic code for "the request never reached the API because the device was offline".
 *
 * The API cannot report this, so [errorMessage] classifies it locally and this module gives the
 * classification a code so it can be localized like any other.
 */
private const val NETWORK_ERROR_CODE = "network_error"

/**
 * The exact copy [errorMessage] returns for an offline failure.
 *
 * `NetworkConnectivityMonitor` is `internal` to `:source:api`, so this module cannot re-evaluate
 * the connectivity check that [errorMessage] performs. Recognising its result instead keeps one
 * source of truth: [errorMessage] produces this string when, and only when, the failure is an
 * [IOException] raised while the monitor reports the device offline. Should upstream reword it, the
 * code is simply not recognised and the SDK's own message is shown — the behaviour that predates
 * this mapping.
 */
private const val OFFLINE_MESSAGE =
  "No internet connection detected. Please check your network connection and try again."

/**
 * Converts an API failure into an error state that keeps the structured cause.
 *
 * [AuthenticationViewState.Error.message] stays the server's own text so it can still be shown when
 * no SDK copy exists for the code.
 */
internal fun ClerkResult.Failure<ClerkErrorResponse>.toAuthError(
  message: String = errorMessage
): AuthenticationViewState.Error {
  val firstError = error?.errors?.firstOrNull()
  return AuthenticationViewState.Error(
    message = message,
    code = firstError?.code ?: networkErrorCodeOrNull(throwable, message),
    paramName = (firstError?.meta?.get(PARAM_NAME) as? JsonPrimitive)?.contentOrNull,
  )
}

/** The code an API failure carries, or [NETWORK_ERROR_CODE] when it never reached the API. */
internal val ClerkResult.Failure<ClerkErrorResponse>.clerkErrorCode: String?
  get() = error?.errors?.firstOrNull()?.code ?: networkErrorCodeOrNull(throwable, errorMessage)

/** The form field an API validation failure belongs to, when it names one. */
internal val ClerkResult.Failure<ClerkErrorResponse>.clerkErrorParamName: String?
  get() = (error?.errors?.firstOrNull()?.meta?.get(PARAM_NAME) as? JsonPrimitive)?.contentOrNull

@VisibleForTesting
internal fun networkErrorCodeOrNull(throwable: Throwable?, message: String?): String? =
  NETWORK_ERROR_CODE.takeIf {
    throwable is IOException && message == OFFLINE_MESSAGE
  }

/**
 * Resolves the SDK copy for an error code, preferring copy written for a specific form field.
 *
 * `form_param_format_invalid` on the email field reads better than the generic wording, so
 * `"<code>__<paramName>"` is tried before `"<code>"`. Password setup and sign-in can both return
 * `param_name=password`. Only the sign-in screen selects the recovery copy for that operation.
 *
 * @return the string resource to show, or `null` when the SDK has no copy for this code.
 */
@StringRes
internal fun errorStringRes(
  code: String?,
  paramName: String?,
  passwordSignIn: Boolean = false,
): Int? {
  if (code.isNullOrEmpty()) return null
  val signInResource = if (passwordSignIn) PASSWORD_SIGN_IN_RES[code] else null
  val fieldResource =
    if (paramName.isNullOrEmpty()) null else ERROR_STRING_RES["${code}__$paramName"]
  return signInResource ?: fieldResource ?: ERROR_STRING_RES[code]
}

/**
 * The message to show for an error state, in the caller's language.
 *
 * Resolution order is SDK copy for the code, then the server's message, then [fallback]. A blank
 * resource value means "no SDK copy in this language" and falls through, which is how a language
 * the SDK has not translated keeps the server's own wording.
 */
@Composable
internal fun localizedAuthErrorMessage(
  error: AuthenticationViewState.Error,
  fallback: String,
  passwordSignIn: Boolean = false,
): String =
  localizedErrorMessage(error.message, error.code, error.paramName, fallback, passwordSignIn)

/** [localizedAuthErrorMessage] for error states that are not [AuthenticationViewState.Error]. */
@Composable
internal fun localizedErrorMessage(
  message: String?,
  code: String?,
  paramName: String?,
  fallback: String = stringResource(R.string.something_went_wrong_please_try_again),
  passwordSignIn: Boolean = false,
): String =
  errorStringRes(code, paramName, passwordSignIn)
    ?.let { stringResource(it) }
    ?.takeIf { it.isNotBlank() } ?: message ?: fallback

private val PASSWORD_SIGN_IN_RES =
  mapOf(
    "form_password_compromised" to R.string.clerk_error_form_password_compromised__sign_in,
    "form_password_pwned" to R.string.clerk_error_form_password_pwned__sign_in,
    "form_password_untrusted" to R.string.clerk_error_form_password_untrusted__sign_in,
  )

// BEGIN generated error-code table -- see scratchpad/gen-clerk-errors.py
private val ERROR_STRING_RES: Map<String, Int> =
  mapOf(
    "action_blocked" to R.string.clerk_error_action_blocked,
    "api_key_name_already_exists" to R.string.clerk_error_api_key_name_already_exists,
    "api_key_usage_exceeded" to R.string.clerk_error_api_key_usage_exceeded,
    "avatar_file_size_exceeded" to R.string.clerk_error_avatar_file_size_exceeded,
    "avatar_file_type_invalid" to R.string.clerk_error_avatar_file_type_invalid,
    "captcha_invalid" to R.string.clerk_error_captcha_invalid,
    "captcha_unavailable" to R.string.clerk_error_captcha_unavailable,
    "form_code_incorrect" to R.string.clerk_error_form_code_incorrect,
    "form_email_address_blocked" to R.string.clerk_error_form_email_address_blocked,
    "form_identifier_exists__email_address" to
      R.string.clerk_error_form_identifier_exists__email_address,
    "form_identifier_exists__phone_number" to
      R.string.clerk_error_form_identifier_exists__phone_number,
    "form_identifier_exists__username" to R.string.clerk_error_form_identifier_exists__username,
    "form_identifier_not_found" to R.string.clerk_error_form_identifier_not_found,
    "form_new_password_matches_current" to R.string.clerk_error_form_new_password_matches_current,
    "form_param_format_invalid" to R.string.clerk_error_form_param_format_invalid,
    "form_param_format_invalid__email_address" to
      R.string.clerk_error_form_param_format_invalid__email_address,
    "form_param_format_invalid__phone_number" to
      R.string.clerk_error_form_param_format_invalid__phone_number,
    "form_param_max_length_exceeded__first_name" to
      R.string.clerk_error_form_param_max_length_exceeded__first_name,
    "form_param_max_length_exceeded__last_name" to
      R.string.clerk_error_form_param_max_length_exceeded__last_name,
    "form_param_max_length_exceeded__name" to
      R.string.clerk_error_form_param_max_length_exceeded__name,
    "form_param_nil" to R.string.clerk_error_form_param_nil,
    "form_param_type_invalid" to R.string.clerk_error_form_param_type_invalid,
    "form_param_type_invalid__email_address" to
      R.string.clerk_error_form_param_type_invalid__email_address,
    "form_param_type_invalid__phone_number" to
      R.string.clerk_error_form_param_type_invalid__phone_number,
    "form_param_value_invalid" to R.string.clerk_error_form_param_value_invalid,
    "form_password_incorrect" to R.string.clerk_error_form_password_incorrect,
    "form_password_length_too_short" to R.string.clerk_error_form_password_length_too_short,
    "form_password_matches_identifier" to R.string.clerk_error_form_password_matches_identifier,
    "form_password_not_strong_enough" to R.string.clerk_error_form_password_not_strong_enough,
    "form_password_or_identifier_incorrect" to
      R.string.clerk_error_form_password_or_identifier_incorrect,
    "form_password_pwned" to R.string.clerk_error_form_password_pwned,
    "form_password_size_in_bytes_exceeded" to
      R.string.clerk_error_form_password_size_in_bytes_exceeded,
    "form_password_validation_failed" to R.string.clerk_error_form_password_validation_failed,
    "form_username_invalid_character" to R.string.clerk_error_form_username_invalid_character,
    "form_username_needs_non_number_char" to
      R.string.clerk_error_form_username_needs_non_number_char,
    "identification_deletion_failed" to R.string.clerk_error_identification_deletion_failed,
    "insufficient_seats_change_plan" to R.string.clerk_error_insufficient_seats_change_plan,
    "insufficient_seats_contact_support" to R.string.clerk_error_insufficient_seats_contact_support,
    "network_error" to R.string.clerk_error_network_error,
    "not_allowed_access" to R.string.clerk_error_not_allowed_access,
    "oauth_access_denied" to R.string.clerk_error_oauth_access_denied,
    "organization_domain_blocked" to R.string.clerk_error_organization_domain_blocked,
    "organization_domain_common" to R.string.clerk_error_organization_domain_common,
    "organization_domain_exists_for_enterprise_connection" to
      R.string.clerk_error_organization_domain_exists_for_enterprise_connection,
    "organization_membership_quota_exceeded" to
      R.string.clerk_error_organization_membership_quota_exceeded,
    "organization_minimum_permissions_needed" to
      R.string.clerk_error_organization_minimum_permissions_needed,
    "organization_not_found_or_unauthorized" to
      R.string.clerk_error_organization_not_found_or_unauthorized,
    "organization_not_found_or_unauthorized_with_create_organization_disabled" to
      R.string.clerk_error_organization_not_found_or_unauthorized_with_create_organization_disabled,
    "passkey_already_exists" to R.string.clerk_error_passkey_already_exists,
    "passkey_not_supported" to R.string.clerk_error_passkey_not_supported,
    "passkey_pa_not_supported" to R.string.clerk_error_passkey_pa_not_supported,
    "passkey_registration_cancelled" to R.string.clerk_error_passkey_registration_cancelled,
    "passkey_retrieval_cancelled" to R.string.clerk_error_passkey_retrieval_cancelled,
    "phone_number_exists" to R.string.clerk_error_phone_number_exists,
    "protect_check_aborted" to R.string.clerk_error_protect_check_aborted,
    "protect_check_already_resolved" to R.string.clerk_error_protect_check_already_resolved,
    "protect_check_execution_failed" to R.string.clerk_error_protect_check_execution_failed,
    "protect_check_invalid_script" to R.string.clerk_error_protect_check_invalid_script,
    "protect_check_invalid_sdk_url" to R.string.clerk_error_protect_check_invalid_sdk_url,
    "protect_check_script_load_failed" to R.string.clerk_error_protect_check_script_load_failed,
    "protect_check_timed_out" to R.string.clerk_error_protect_check_timed_out,
    "protect_check_unsupported_environment" to
      R.string.clerk_error_protect_check_unsupported_environment,
    "session_exists" to R.string.clerk_error_session_exists,
    "ticket_expired_code" to R.string.clerk_error_ticket_expired_code,
    "ticket_invalid_code" to R.string.clerk_error_ticket_invalid_code,
    "too_many_requests" to R.string.clerk_error_too_many_requests,
    "verification_expired" to R.string.clerk_error_verification_expired,
    "verification_failed" to R.string.clerk_error_verification_failed,
    "web3_missing_identifier" to R.string.clerk_error_web3_missing_identifier,
    "web3_signature_request_rejected" to R.string.clerk_error_web3_signature_request_rejected,
    "web3_solana_signature_generation_failed" to
      R.string.clerk_error_web3_solana_signature_generation_failed,
  )
// END generated error-code table
