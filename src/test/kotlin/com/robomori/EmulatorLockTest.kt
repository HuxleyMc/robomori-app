package com.robomori

import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.*

class EmulatorLockTest {
    @TempDir lateinit var root: File

    /** Writes [pid] where an emulator running [device] keeps it: the pid, then a NUL byte. */
    private fun lock(device: Device, pid: Long) {
        assumeTrue(HostOs.detect() != HostOs.WINDOWS, "Windows keeps the lock as a folder")
        File(device.directory, "hardware-qemu.ini.lock").writeText("$pid\u0000")
    }

    @Test fun `an emulator already running elsewhere is named instead of starting a second one`() {
        val fake = FakeAndroid(root)
        val device = fake.device("Pixel")
        val running = ProcessHandle.current().pid()
        lock(device, running)

        val failure = assertFailsWith<IllegalStateException> { AndroidService(fake.settings, fake).launch(device) }

        assertEquals("Pixel is already running as process $running. Close it where it was started, or end that process, then try again.", failure.message)
        assertTrue(fake.commands.none { it.detached })
    }

    @Test fun `a lock left by an emulator that crashed is removed and the emulator starts`() {
        val fake = FakeAndroid(root)
        val device = fake.device("Pixel")
        val ended = ProcessBuilder(ProcessHandle.current().info().command().get(), "-version").start().apply { waitFor() }.pid()
        lock(device, ended)

        AndroidService(fake.settings, fake).launch(device)

        assertFalse(File(device.directory, "hardware-qemu.ini.lock").exists())
        assertTrue(fake.commands.any { it.detached })
    }
}
