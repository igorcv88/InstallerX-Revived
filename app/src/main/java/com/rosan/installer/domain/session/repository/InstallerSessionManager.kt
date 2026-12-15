// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
package com.rosan.installer.domain.session.repository

import android.content.Intent
import com.rosan.installer.domain.session.model.PlatformConfirmationOutcome
import kotlinx.coroutines.flow.Flow

interface InstallerSessionManager {
    fun getOrCreate(id: String?): InstallerSessionRepository
    fun enqueueForegroundInstall(intent: Intent)
    fun takeNextForegroundInstall(): Intent?
    fun clearForegroundInstallQueue()
    fun enqueueForegroundConfirmation(intent: Intent, callerUid: Int)
    fun takeNextForegroundConfirmation(): Pair<Intent, Int>?
    fun enqueueForegroundUninstall(intent: Intent)
    fun takeNextForegroundUninstall(): Intent?

    /** Starts tracking the decision for a platform confirmation forwarded by an entry activity. */
    fun trackPlatformConfirmation(sessionId: Int)
    fun isPlatformConfirmationTracked(sessionId: Int): Boolean
    fun publishPlatformConfirmationOutcome(sessionId: Int, outcome: PlatformConfirmationOutcome)
    fun platformConfirmationOutcome(sessionId: Int): Flow<PlatformConfirmationOutcome?>
    fun currentPlatformConfirmationOutcome(sessionId: Int): PlatformConfirmationOutcome?
    fun releasePlatformConfirmation(sessionId: Int)
}
