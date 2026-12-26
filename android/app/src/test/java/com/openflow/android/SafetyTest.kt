package com.openflow.android

import android.text.InputType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyTest {
    @Test fun `every password box is skipped, shown or hidden`() {
        val text = InputType.TYPE_CLASS_TEXT
        for (v in listOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) assertTrue(Passwords.isSecret(false, text or v))
        assertTrue(Passwords.isSecret(false, InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertTrue(Passwords.isSecret(true, 0))
    }

    @Test fun `ordinary boxes are not passwords`() {
        assertFalse(Passwords.isSecret(false, InputType.TYPE_CLASS_TEXT))
        assertFalse(Passwords.isSecret(false, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertFalse(Passwords.isSecret(false, InputType.TYPE_CLASS_NUMBER))
    }

    @Test fun `a crash report never contains the error message`() {
        val report = CrashLog.format(IllegalStateException("call mum at five", RuntimeException("secret words")), "1", "phone")
        assertTrue(report.contains("IllegalStateException") && report.contains("Caused by: java.lang.RuntimeException"))
        assertFalse(report.contains("mum"))
        assertFalse(report.contains("secret words"))
    }
}
