// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.ui.activity

/**
 * Caller identity for platform `CONFIRM_*` requests forwarded by [SessionConfirmActivity].
 *
 * The forwarded UID is only honoured when the platform reports that this app itself launched
 * [InstallerActivity]. Any other caller keeps its own platform-reported UID, so an external app
 * cannot claim another app's identity by adding the extra.
 */
internal object ConfirmCallerIdentity {
    const val EXTRA_FORWARDED_CALLER_UID = "com.rosan.installer.extra.FORWARDED_CONFIRM_CALLER_UID"

    fun resolve(platformCallerUid: Int, selfUid: Int, forwardedCallerUid: Int?, invalidUid: Int): Int = if (
        platformCallerUid != invalidUid &&
        platformCallerUid == selfUid &&
        forwardedCallerUid != null
    ) {
        forwardedCallerUid
    } else {
        platformCallerUid
    }
}
