// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
package com.rosan.installer.ui.activity

import kotlin.test.Test
import kotlin.test.assertEquals

class ConfirmCallerIdentityTest {
    private val selfUid = 10_100
    private val callerUid = 10_520
    private val invalidUid = -1

    private fun resolve(platformCallerUid: Int, forwardedCallerUid: Int?) = ConfirmCallerIdentity.resolve(
        platformCallerUid = platformCallerUid,
        selfUid = selfUid,
        forwardedCallerUid = forwardedCallerUid,
        invalidUid = invalidUid,
    )

    @Test
    fun `forwarded caller is used when this app launched the confirmation`() {
        assertEquals(callerUid, resolve(selfUid, callerUid))
    }

    @Test
    fun `external caller cannot claim another identity through the extra`() {
        assertEquals(callerUid, resolve(callerUid, 1000))
    }

    @Test
    fun `missing platform identity ignores the forwarded extra`() {
        assertEquals(invalidUid, resolve(invalidUid, callerUid))
    }

    @Test
    fun `self launch without forwarded extra keeps self identity`() {
        assertEquals(selfUid, resolve(selfUid, null))
    }

    @Test
    fun `forwarded unknown identity stays unknown`() {
        assertEquals(invalidUid, resolve(selfUid, invalidUid))
    }
}
