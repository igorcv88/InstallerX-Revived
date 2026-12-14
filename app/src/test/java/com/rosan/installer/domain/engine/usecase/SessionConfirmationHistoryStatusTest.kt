// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.domain.engine.usecase

import com.rosan.installer.domain.history.model.OperationStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionConfirmationHistoryStatusTest {
    @Test
    fun `submitted approval is not reported as installation success`() {
        assertEquals(OperationStatus.APPROVED, sessionConfirmationHistoryStatus(granted = true, submitted = true))
    }

    @Test
    fun `denied confirmation is recorded as failed`() {
        assertEquals(OperationStatus.FAILED, sessionConfirmationHistoryStatus(granted = false, submitted = true))
    }

    @Test
    fun `approval that could not be submitted is recorded as failed`() {
        assertEquals(OperationStatus.FAILED, sessionConfirmationHistoryStatus(granted = true, submitted = false))
    }
}
