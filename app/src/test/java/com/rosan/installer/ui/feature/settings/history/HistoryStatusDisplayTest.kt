// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.ui.feature.settings.history

import com.rosan.installer.domain.history.model.InstallMethod
import com.rosan.installer.domain.history.model.OperationHistoryModel
import com.rosan.installer.domain.history.model.OperationStatus
import com.rosan.installer.domain.history.model.OperationType
import com.rosan.installer.domain.settings.model.config.Authorizer
import com.rosan.installer.domain.settings.model.config.InstallMode
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryStatusDisplayTest {
    @Test
    fun `submitted session approval is shown as approved, not as install success`() {
        assertEquals(
            HistoryStatusDisplay.APPROVED,
            history(OperationType.SESSION_CONFIRM, OperationStatus.SUCCESS).statusDisplay(),
        )
    }

    @Test
    fun `denied or failed session confirmation stays failed`() {
        assertEquals(
            HistoryStatusDisplay.FAILED,
            history(OperationType.SESSION_CONFIRM, OperationStatus.FAILED).statusDisplay(),
        )
    }

    @Test
    fun `install and uninstall results keep their status`() {
        assertEquals(HistoryStatusDisplay.SUCCESS, history(OperationType.INSTALL, OperationStatus.SUCCESS).statusDisplay())
        assertEquals(HistoryStatusDisplay.FAILED, history(OperationType.INSTALL, OperationStatus.FAILED).statusDisplay())
        assertEquals(HistoryStatusDisplay.SUCCESS, history(OperationType.UNINSTALL, OperationStatus.SUCCESS).statusDisplay())
    }

    private fun history(operationType: OperationType, status: OperationStatus) = OperationHistoryModel(
        operationType = operationType,
        status = status,
        packageName = "com.example.app",
        installMethod = InstallMethod.SESSION,
        authorizer = Authorizer.Root,
        installMode = InstallMode.Dialog,
    )
}
