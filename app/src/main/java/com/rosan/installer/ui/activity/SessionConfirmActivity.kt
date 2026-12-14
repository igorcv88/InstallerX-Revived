// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.ui.activity

import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageInstallerHidden
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import com.rosan.installer.domain.session.model.PlatformConfirmationOutcome
import com.rosan.installer.domain.session.repository.InstallerSessionManager
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber

/**
 * Entry point for platform `CONFIRM_INSTALL`, `CONFIRM_PERMISSIONS` and `CONFIRM_PRE_APPROVAL`.
 *
 * The installer that commits a session usually starts the confirmation intent for a result.
 * [InstallerActivity] is `singleInstance`, so launching it directly forces a new task and the
 * platform cancels the caller's result immediately. Some callers treat that cancellation as a
 * rejection and abandon the session before the user can decide.
 *
 * This activity uses the standard launch mode, so it stays in the caller's task and keeps the
 * result route. It forwards the request to [InstallerActivity], waits for the decision, and then
 * returns it like the platform installer: [RESULT_OK] once the approval was submitted, otherwise
 * [RESULT_CANCELED]. The installation result itself is still delivered by the platform.
 *
 * No timers or retries are used: every way the confirmation UI can end publishes an outcome
 * (approve/deny, InstallerActivity's existing leave handling, or the repository closing), and this
 * activity returns as soon as that outcome exists.
 */
class SessionConfirmActivity :
    ComponentActivity(),
    KoinComponent {
    private companion object {
        const val KEY_FORWARDED = "forwarded"
    }

    private val sessionManager: InstallerSessionManager by inject()

    private var platformSessionId = -1
    private var forwarded = false

    /** True once this activity holds one of the tracker's waiters for [platformSessionId]. */
    private var registered = false
    private var resultDelivered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        platformSessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (!intent.isPlatformConfirmAction() || platformSessionId == -1) {
            Timber.w("SessionConfirmActivity: Invalid request action=${intent.action}, session=$platformSessionId")
            finishWithOutcome(null)
            return
        }

        forwarded = savedInstanceState?.getBoolean(KEY_FORWARDED) == true
        if (forwarded && !sessionManager.isPlatformConfirmationTracked(platformSessionId)) {
            // The process was recreated: nothing is left that could deliver a decision.
            Timber.w("SessionConfirmActivity: Lost confirmation state for session $platformSessionId")
            finishWithOutcome(null)
            return
        }
        registered = forwarded

        if (!forwarded) {
            sessionManager.trackPlatformConfirmation(platformSessionId)
            registered = true
            val started = runCatching { startActivity(createForwardIntent()) }
                .onFailure { Timber.e(it, "SessionConfirmActivity: Failed to forward session $platformSessionId") }
                .isSuccess
            if (!started) {
                sessionManager.publishPlatformConfirmationOutcome(
                    platformSessionId,
                    PlatformConfirmationOutcome.ENDED_WITHOUT_DECISION,
                )
                finishWithOutcome(null)
                return
            }
            forwarded = true
        }

        lifecycleScope.launch {
            val outcome = sessionManager.platformConfirmationOutcome(platformSessionId)
                .filterNotNull()
                .first()
            finishWithOutcome(outcome)
        }
    }

    override fun onResume() {
        super.onResume()
        // The outcome may already be published when this activity comes back to the front;
        // otherwise the collector started in onCreate delivers it.
        if (!resultDelivered && forwarded) {
            sessionManager.currentPlatformConfirmationOutcome(platformSessionId)?.let { finishWithOutcome(it) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_FORWARDED, forwarded)
        super.onSaveInstanceState(outState)
    }

    private fun createForwardIntent(): Intent {
        val callerUid = launchedFromUidCompat()
        // Copy only the fields InstallerActivity reads; never forward caller-supplied extras.
        return Intent(intent.action)
            .setClass(this, InstallerActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(PackageInstaller.EXTRA_SESSION_ID, platformSessionId)
            .putExtra(ConfirmCallerIdentity.EXTRA_FORWARDED_CALLER_UID, callerUid)
    }

    private fun finishWithOutcome(outcome: PlatformConfirmationOutcome?) {
        if (resultDelivered) return
        resultDelivered = true
        Timber.d("SessionConfirmActivity: Returning outcome=$outcome for session $platformSessionId")
        setResult(if (outcome == PlatformConfirmationOutcome.APPROVED) RESULT_OK else RESULT_CANCELED)
        if (registered) sessionManager.releasePlatformConfirmation(platformSessionId)
        if (!isFinishing) finish()
    }

    private fun Intent.isPlatformConfirmAction(): Boolean = action == PackageInstallerHidden.ACTION_CONFIRM_INSTALL ||
        action == PackageInstallerHidden.ACTION_CONFIRM_PERMISSIONS ||
        action == PackageInstallerHidden.ACTION_CONFIRM_PRE_APPROVAL

    private fun launchedFromUidCompat(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Api34Impl.launchedFromUid(this)
    } else {
        Process.INVALID_UID
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private object Api34Impl {
        fun launchedFromUid(activity: ComponentActivity): Int = runCatching { activity.launchedFromUid }.getOrDefault(Process.INVALID_UID)
    }
}
