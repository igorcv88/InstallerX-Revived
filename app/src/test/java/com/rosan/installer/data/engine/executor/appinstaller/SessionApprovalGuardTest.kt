// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
package com.rosan.installer.data.engine.executor.appinstaller

import com.rosan.installer.domain.engine.exception.InstallException
import com.rosan.installer.domain.engine.model.error.InstallErrorType
import com.rosan.installer.domain.history.usecase.historyErrorType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SessionApprovalGuardTest {

    @Test
    fun approvalOfExistingSession_isSubmitted() {
        assertEquals(SessionApprovalGuard.Decision.SUBMIT, SessionApprovalGuard.decide(42, granted = true, sessionExists = true))
    }

    @Test
    fun denialOfExistingSession_isSubmitted() {
        assertEquals(SessionApprovalGuard.Decision.SUBMIT, SessionApprovalGuard.decide(42, granted = false, sessionExists = true))
    }

    @Test
    fun approvalOfMissingSession_failsAsAborted() {
        val error = assertFailsWith<InstallException> {
            SessionApprovalGuard.decide(149741152, granted = true, sessionExists = false)
        }
        assertEquals(InstallErrorType.ABORTED, error.errorType)
        assertEquals("ABORTED", error.historyErrorType())
    }

    @Test
    fun denialOfMissingSession_isSkipped() {
        assertEquals(SessionApprovalGuard.Decision.SKIP_DENIAL, SessionApprovalGuard.decide(7, granted = false, sessionExists = false))
    }
}
