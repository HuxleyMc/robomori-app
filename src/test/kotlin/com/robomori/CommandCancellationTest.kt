package com.robomori

import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.test.*

class CommandCancellationTest {
    @TempDir lateinit var root: File

    /** Cancels [name] once it has started a child process, the way adb starts its server, and returns that child. */
    private fun cancelWithChild(name: String): ProcessHandle {
        assumeTrue(HostOs.detect() != HostOs.WINDOWS, "Uses a shell script as the command")
        val childPid = File(root, "child.pid")
        val tool = File(root, name).apply {
            writeText("#!/bin/sh\nsleep 60 &\necho $! > '${childPid.path}'\nwait\n")
            setExecutable(true)
        }
        val cancelled = AtomicBoolean()
        val run = thread { runCatching { ProcessExecutor().run(Command(tool, emptyList()), cancelled) {} } }
        val deadline = System.currentTimeMillis() + 5000
        while (childPid.readTextOrNull().isNullOrBlank()) { check(System.currentTimeMillis() < deadline); Thread.sleep(20) }
        val child = ProcessHandle.of(childPid.readText().trim().toLong()).get()
        cancelled.set(true)
        run.join()
        child.onExit().runCatching { get(2, java.util.concurrent.TimeUnit.SECONDS) }
        return child
    }

    private fun File.readTextOrNull() = takeIf { it.isFile }?.readText()

    @Test fun `cancelling an adb command leaves the adb server it started running`() {
        val server = cancelWithChild("adb")
        try { assertTrue(server.isAlive) } finally { server.destroyForcibly() }
    }

    @Test fun `cancelling another tool also ends what it started`() {
        val child = cancelWithChild("sdkmanager")
        assertFalse(child.isAlive)
    }
}
