// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.data.session.manager

import com.rosan.installer.domain.session.model.PlatformConfirmationOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Tracks platform confirmation requests that are waiting for a decision so the entry activity that
 * received the request can return the result to its caller.
 *
 * Only the first outcome published for a tracked session is kept. Later publications (for example
 * an "ended" notification emitted while closing after a decision) never overwrite it.
 *
 * The same confirmation intent can start more than one entry activity before a decision exists.
 * Each [track] registers one waiter and each [release] drops one, so an outcome stays readable
 * until every waiter that was registered for it has released it.
 */
internal class PlatformConfirmationOutcomeTracker(private val maxEntries: Int = MAX_ENTRIES) {
    private sealed interface Entry {
        val waiters: Int

        data class Pending(override val waiters: Int) : Entry

        data class Done(val outcome: PlatformConfirmationOutcome, override val waiters: Int) : Entry
    }

    private val entries = MutableStateFlow<Map<Int, Entry>>(emptyMap())

    fun track(sessionId: Int) {
        entries.update { current ->
            val waiters = (current[sessionId]?.waiters ?: 0) + 1
            prune(current - sessionId) + (sessionId to Entry.Pending(waiters))
        }
    }

    fun isTracked(sessionId: Int): Boolean = entries.value.containsKey(sessionId)

    /** Returns true when [outcome] was recorded for a pending session. */
    fun publish(sessionId: Int, outcome: PlatformConfirmationOutcome): Boolean {
        var published = false
        entries.update { current ->
            if (current[sessionId] !is Entry.Pending) return@update current
            published = true
            current + (sessionId to Entry.Done(outcome, current.getValue(sessionId).waiters))
        }
        return published
    }

    fun outcome(sessionId: Int): Flow<PlatformConfirmationOutcome?> = entries
        .map { (it[sessionId] as? Entry.Done)?.outcome }
        .distinctUntilChanged()

    fun currentOutcome(sessionId: Int): PlatformConfirmationOutcome? = (entries.value[sessionId] as? Entry.Done)?.outcome

    /** Drops one waiter; a completed entry is removed once its last waiter has released it. */
    fun release(sessionId: Int) {
        entries.update { current ->
            when (val entry = current[sessionId]) {
                null -> current

                is Entry.Pending -> current + (sessionId to entry.copy(waiters = (entry.waiters - 1).coerceAtLeast(0)))

                is Entry.Done ->
                    if (entry.waiters <= 1) current - sessionId else current + (sessionId to entry.copy(waiters = entry.waiters - 1))
            }
        }
    }

    private fun prune(current: Map<Int, Entry>): Map<Int, Entry> {
        if (current.size < maxEntries) return current
        // Drop the oldest completed entries first; pending ones are still awaited by an activity.
        val removable = current.filterValues { it is Entry.Done }.keys.take(current.size - maxEntries + 1)
        return current - removable.toSet()
    }

    private companion object {
        const val MAX_ENTRIES = 32
    }
}
