// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.ui.feature.settings.history

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rosan.installer.R
import com.rosan.installer.domain.history.model.InstallMethod
import com.rosan.installer.domain.history.model.OperationHistoryModel
import com.rosan.installer.domain.history.model.OperationStatus
import com.rosan.installer.domain.history.model.OperationType
import com.rosan.installer.domain.history.model.VersionChange
import com.rosan.installer.domain.settings.model.config.Authorizer
import java.text.DateFormat
import java.util.Date

@StringRes
fun OperationType.labelRes(): Int = when (this) {
    OperationType.INSTALL -> R.string.history_operation_install
    OperationType.UNINSTALL -> R.string.history_operation_uninstall
    OperationType.SESSION_CONFIRM -> R.string.history_operation_session_confirm
}

/**
 * How a history status is presented. A successful [OperationType.SESSION_CONFIRM] entry only
 * records that a decision on a platform session was submitted, not that the package was installed
 * (the platform also ignores decisions for sessions that are already gone), so it is shown as
 * approved instead of as a success. The stored status stays [OperationStatus.SUCCESS], which keeps
 * the database and backups readable by older versions.
 */
enum class HistoryStatusDisplay {
    SUCCESS,
    APPROVED,
    FAILED,
}

fun OperationHistoryModel.statusDisplay(): HistoryStatusDisplay = when (status) {
    OperationStatus.FAILED -> HistoryStatusDisplay.FAILED

    OperationStatus.SUCCESS -> if (operationType == OperationType.SESSION_CONFIRM) {
        HistoryStatusDisplay.APPROVED
    } else {
        HistoryStatusDisplay.SUCCESS
    }
}

@StringRes
fun HistoryStatusDisplay.labelRes(): Int = when (this) {
    HistoryStatusDisplay.SUCCESS -> R.string.history_status_success
    HistoryStatusDisplay.APPROVED -> R.string.history_status_approved
    HistoryStatusDisplay.FAILED -> R.string.history_status_failed
}

@StringRes
fun VersionChange.labelRes(): Int = when (this) {
    VersionChange.FRESH_INSTALL -> R.string.history_version_fresh_install
    VersionChange.UPDATE -> R.string.history_version_update
    VersionChange.DOWNGRADE -> R.string.history_version_downgrade
    VersionChange.SAME_VERSION -> R.string.history_version_same
    VersionChange.UNKNOWN -> R.string.history_unknown
}

@StringRes
fun InstallMethod.labelRes(): Int = when (this) {
    InstallMethod.PACKAGE_MANAGER -> R.string.history_method_package_manager
    InstallMethod.SESSION -> R.string.history_method_session
}

fun Long.formatHistoryTime(): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(this))

@Composable
fun historyAuthorizerText(authorizer: Authorizer, isSystemApp: Boolean): String = if (authorizer == Authorizer.None && isSystemApp) {
    stringResource(R.string.working_status_system_installer)
} else {
    stringResource(authorizer.displayNameRes)
}
