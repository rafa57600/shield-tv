package com.adblocktv.adblock_tv

import java.io.File

/** Small atomic, line-oriented snapshot store. The channel validates the
 * snapshot metadata before calling this in the production update flow. */
class FilterStore(private val directory: File) {
    init { directory.mkdirs() }

    fun writeAtomic(name: String, lines: Set<String>) {
        val temporary = File(directory, "$name.tmp")
        val target = File(directory, name)
        temporary.writeText(lines.sorted().joinToString("\n"), Charsets.UTF_8)
        if (target.exists()) File(directory, "$name.previous").delete()
        if (target.exists()) target.renameTo(File(directory, "$name.previous"))
        check(temporary.renameTo(target)) { "Could not activate filter snapshot" }
    }

    fun read(name: String): Set<String> {
        val target = File(directory, name)
        if (!target.exists()) return emptySet()
        return target.readLines(Charsets.UTF_8).filter { it.isNotBlank() }.toSet()
    }
}
