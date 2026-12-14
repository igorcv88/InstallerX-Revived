// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.data.session.manager

import com.rosan.installer.domain.session.model.PlatformConfirmationOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class PlatformConfirmationOutcomeTrackerTest {
    @Test
    fun `pending confirmation has no outcome until a decision is published`() = runTest {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(34378710)

        assertTrue(tracker.isTracked(34378710))
        assertNull(tracker.outcome(34378710).first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `waiting caller receives the published decision`() = runTest(UnconfinedTestDispatcher()) {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        val awaited = async { tracker.outcome(1).filterNotNull().first() }

        assertTrue(tracker.publish(1, PlatformConfirmationOutcome.APPROVED))
        assertEquals(PlatformConfirmationOutcome.APPROVED, awaited.await())
    }

    @Test
    fun `first decision wins over later end notifications`() = runTest {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)

        assertTrue(tracker.publish(1, PlatformConfirmationOutcome.DENIED))
        assertFalse(tracker.publish(1, PlatformConfirmationOutcome.ENDED_WITHOUT_DECISION))
        assertFalse(tracker.publish(1, PlatformConfirmationOutcome.APPROVED))
        assertEquals(PlatformConfirmationOutcome.DENIED, tracker.outcome(1).first())
    }

    @Test
    fun `untracked sessions ignore decisions`() = runTest {
        val tracker = PlatformConfirmationOutcomeTracker()

        assertFalse(tracker.publish(7, PlatformConfirmationOutcome.APPROVED))
        assertFalse(tracker.isTracked(7))
        assertNull(tracker.outcome(7).first())
    }

    @Test
    fun `concurrent confirmations keep separate outcomes`() = runTest {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        tracker.track(2)

        tracker.publish(2, PlatformConfirmationOutcome.DENIED)

        assertNull(tracker.outcome(1).first())
        assertEquals(PlatformConfirmationOutcome.DENIED, tracker.outcome(2).first())
    }

    @Test
    fun `release removes only completed entries`() {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        tracker.release(1)
        assertTrue(tracker.isTracked(1))

        tracker.publish(1, PlatformConfirmationOutcome.APPROVED)
        tracker.release(1)
        assertFalse(tracker.isTracked(1))
    }

    @Test
    fun `tracking again after release starts a fresh pending entry`() = runTest {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        tracker.publish(1, PlatformConfirmationOutcome.APPROVED)
        tracker.release(1)

        tracker.track(1)
        assertNull(tracker.outcome(1).first())
    }

    @Test
    fun `pruning drops completed entries but keeps pending ones`() {
        val tracker = PlatformConfirmationOutcomeTracker(maxEntries = 2)
        tracker.track(1)
        tracker.track(2)
        tracker.publish(2, PlatformConfirmationOutcome.APPROVED)

        tracker.track(3)

        assertTrue(tracker.isTracked(1))
        assertFalse(tracker.isTracked(2))
        assertTrue(tracker.isTracked(3))
    }

    @Test
    fun `current outcome is readable without collecting`() {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        assertNull(tracker.currentOutcome(1))

        tracker.publish(1, PlatformConfirmationOutcome.DENIED)
        assertEquals(PlatformConfirmationOutcome.DENIED, tracker.currentOutcome(1))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `every activity started for the same session receives the decision`() = runTest(UnconfinedTestDispatcher()) {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        tracker.track(1)
        val first = async { tracker.outcome(1).filterNotNull().first().also { tracker.release(1) } }
        val second = async { tracker.outcome(1).filterNotNull().first().also { tracker.release(1) } }

        assertTrue(tracker.publish(1, PlatformConfirmationOutcome.APPROVED))

        assertEquals(PlatformConfirmationOutcome.APPROVED, first.await())
        assertEquals(PlatformConfirmationOutcome.APPROVED, second.await())
        assertFalse(tracker.isTracked(1))
    }

    @Test
    fun `the outcome survives until the last waiter releases it`() {
        val tracker = PlatformConfirmationOutcomeTracker()
        tracker.track(1)
        tracker.track(1)
        tracker.publish(1, PlatformConfirmationOutcome.DENIED)

        tracker.release(1)
        assertEquals(PlatformConfirmationOutcome.DENIED, tracker.currentOutcome(1))

        tracker.release(1)
        assertFalse(tracker.isTracked(1))
    }
}
