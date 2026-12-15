// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.domain.session.model

/**
 * Outcome of a platform `CONFIRM_*` request, as reported back to the app that asked for it.
 *
 * This only describes the user's decision on the platform session. It is not an installation
 * result: the requesting app still receives the authoritative install status from the platform.
 */
enum class PlatformConfirmationOutcome {
    /** The approval was submitted to the platform without error. */
    APPROVED,

    /** The rejection was submitted to the platform. */
    DENIED,

    /** The confirmation UI ended without a decision being submitted. */
    ENDED_WITHOUT_DECISION,
}
