package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.AttachmentPickerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentCommandTest {

    private val pkg = "com.xiaoxlh.holerord"

    @Test
    fun allFilesCommandsDifferBetweenAdbAndShellAcrossSdkLevels() {
        val adbR = AttachmentPickerHelper.allFilesAdbCommand(pkg, sdkInt = 30)
        val shellR = AttachmentPickerHelper.allFilesShellCommand(pkg, sdkInt = 30)
        assertEquals("adb shell appops set $pkg MANAGE_EXTERNAL_STORAGE allow", adbR)
        assertEquals("appops set $pkg MANAGE_EXTERNAL_STORAGE allow", shellR)
        assertTrue(adbR.startsWith("adb shell "))
        assertFalse(shellR.contains("adb"))

        val adbLegacy = AttachmentPickerHelper.allFilesAdbCommand(pkg, sdkInt = 29)
        val shellLegacy = AttachmentPickerHelper.allFilesShellCommand(pkg, sdkInt = 29)
        assertEquals("adb shell pm grant $pkg android.permission.READ_EXTERNAL_STORAGE", adbLegacy)
        assertEquals("pm grant $pkg android.permission.READ_EXTERNAL_STORAGE", shellLegacy)
        assertFalse(shellLegacy.contains("adb"))
    }

    @Test
    fun mediaCommandsDifferBetweenAdbAndShellAcrossSdkLevels() {
        val adb34 = AttachmentPickerHelper.mediaAdbCommand(pkg, sdkInt = 34)
        val shell34 = AttachmentPickerHelper.mediaShellCommand(pkg, sdkInt = 34)
        assertTrue(adb34.lines().all { it.startsWith("adb shell pm grant $pkg ") })
        assertEquals(2, adb34.lines().size)
        assertTrue(shell34.lines().all { it.startsWith("pm grant $pkg ") })
        assertEquals(2, shell34.lines().size)
        assertFalse(shell34.contains("adb"))

        val adb29 = AttachmentPickerHelper.mediaAdbCommand(pkg, sdkInt = 29)
        val shell29 = AttachmentPickerHelper.mediaShellCommand(pkg, sdkInt = 29)
        assertEquals("adb shell pm grant $pkg android.permission.READ_EXTERNAL_STORAGE", adb29)
        assertEquals("pm grant $pkg android.permission.READ_EXTERNAL_STORAGE", shell29)
    }
}
