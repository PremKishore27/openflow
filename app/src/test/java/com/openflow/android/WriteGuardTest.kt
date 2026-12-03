package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WriteGuardTest {
    private val field = FieldRef(windowId = 7, pkg = "com.whatsapp", nodeKey = 42, password = false)

    @Test fun sameFieldSameDictationMayWrite() =
        assertEquals(WriteVerdict.OK, WriteGuard.check(3, 3, field, field.copy()))

    @Test fun aResultFromAnOlderOrCancelledDictationIsDropped() =
        assertEquals(WriteVerdict.STALE, WriteGuard.check(2, 3, field, field))

    @Test fun anotherFieldWindowOrAppIsRefused() {
        assertEquals(WriteVerdict.FIELD_CHANGED, WriteGuard.check(3, 3, field, field.copy(nodeKey = 43)))
        assertEquals(WriteVerdict.FIELD_CHANGED, WriteGuard.check(3, 3, field, field.copy(windowId = 8)))
        assertEquals(WriteVerdict.FIELD_CHANGED, WriteGuard.check(3, 3, field, field.copy(pkg = "com.bank")))
        assertEquals(WriteVerdict.FIELD_CHANGED, WriteGuard.check(3, 3, field, null))
        assertEquals(WriteVerdict.FIELD_CHANGED, WriteGuard.check(3, 3, null, field))
    }

    @Test fun aPasswordFieldIsNeverWritten() {
        assertEquals(WriteVerdict.PASSWORD, WriteGuard.check(3, 3, field, field.copy(password = true)))
        assertEquals(WriteVerdict.PASSWORD, WriteGuard.check(3, 3, field, field.copy(nodeKey = 9, password = true)))
    }

    @Test fun messages() {
        assertNull(WriteGuard.message(WriteVerdict.OK))
        assertNull(WriteGuard.message(WriteVerdict.STALE))   // the user moved on: say nothing
        assertNotNull(WriteGuard.message(WriteVerdict.FIELD_CHANGED))
        assertNotNull(WriteGuard.message(WriteVerdict.PASSWORD))
    }

    @Test fun pressEnterMessages() {
        assertNull(WriteGuard.enterMessage(sdk = 33, pressed = true))
        assertEquals("Press enter needs Android 11 or newer", WriteGuard.enterMessage(sdk = 29, pressed = false))
        assertEquals("Couldn't press enter in this app", WriteGuard.enterMessage(sdk = 33, pressed = false))
    }
}
