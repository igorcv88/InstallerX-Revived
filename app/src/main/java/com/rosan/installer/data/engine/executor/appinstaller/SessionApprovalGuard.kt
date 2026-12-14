// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
package com.rosan.installer.data.engine.executor.appinstaller

import com.rosan.installer.domain.engine.exception.InstallException
import com.rosan.installer.domain.engine.model.error.InstallErrorType

/**
 * Decides whether a decision may be submitted for a platform PackageInstaller session.
 *
 * `IPackageInstaller.setPermissionsResult` silently ignores session ids that are unknown or
 * already destroyed, so calling it for a session the requester has abandoned "succeeds" without
 * installing anything. The session is therefore looked up first, through the same privileged
 * binder, and an approval for a session that no longer exists is reported as aborted
 * (the platform's INSTALL_FAILED_ABORTED) instead of as a success.
 */
internal object SessionApprovalGuard {

    enum class Decision {
        /** The session exists: submit the decision. */
        SUBMIT,

        /** The session is gone and the user denied it: nothing is left to deny. */
        SKIP_DENIAL,
    }

    /**
     * @param sessionExists whether `getSessionInfo(sessionId)` returned a session.
     * @throws InstallException with [InstallErrorType.ABORTED] when an approval targets a missing session.
     */
    fun decide(sessionId: Int, granted: Boolean, sessionExists: Boolean): Decision = when {
        sessionExists -> Decision.SUBMIT

        !granted -> Decision.SKIP_DENIAL

        else -> throw InstallException(
            InstallErrorType.ABORTED,
            "Session $sessionId no longer exists (abandoned or finished by its owner); approval not submitted",
        )
    }
}
