package com.teragram.core.auth

/**
 * Where sign-in stands, as the UI sees it. Pure model: the TDLib layer maps
 * `AuthorizationState*` updates onto these (ARCHITECTURE.md §3).
 */
sealed interface AuthState {
    /** TDLib is starting or the session is being opened. */
    data object Starting : AuthState

    /** The build has no Telegram API ID/hash (local.properties is missing them). */
    data object MissingCredentials : AuthState

    /** Ask for a phone number, or offer QR sign-in instead. */
    data object WaitPhone : AuthState

    /** A QR code is showing; scan [link] from Telegram > Settings > Devices > Link Desktop Device. */
    data class WaitQr(val link: String) : AuthState

    /** A login code was sent to [phoneNumber]. [codeLength] is 0 when Telegram didn't say. */
    data class WaitCode(
        val phoneNumber: String,
        val codeLength: Int,
        val sentToTelegramApp: Boolean,
        val resendAfterSeconds: Int,
    ) : AuthState

    /** Two-step verification is on; [hint] may be empty. */
    data class WaitPassword(val hint: String) : AuthState

    /** Signed in. */
    data class Ready(val displayName: String) : AuthState

    /** Telegram wants a step Teragram doesn't support (email login, registration, …). */
    data class Unsupported(val step: String) : AuthState

    data object LoggingOut : AuthState

    data object Closed : AuthState
}

/** A failed sign-in action, shown next to the field that caused it. Never contains secrets. */
data class AuthError(val message: String)
