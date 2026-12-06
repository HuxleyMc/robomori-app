package com.robomori

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.Properties

/** Whether the app is light or dark. [System] follows the computer's setting, and changes when it does. */
enum class Appearance {
    System, Light, Dark;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

class AppearanceStore(private val file: File = File(HostPlatform().configDirectory, "appearance.properties")) {
    fun load(): Appearance = runCatching {
        val value = Properties().apply { if (file.isFile) file.inputStream().use(::load) }.getProperty("appearance")
        Appearance.entries.firstOrNull { it.name == value }
    }.getOrNull() ?: Appearance.System

    fun save(appearance: Appearance) {
        file.parentFile.mkdirs()
        val temp = File.createTempFile("appearance-", ".tmp", file.parentFile)
        try {
            temp.outputStream().use { Properties().apply { setProperty("appearance", appearance.name) }.store(it, null) }
            Files.move(temp.toPath(), file.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
        } finally { temp.delete() }
    }
}
