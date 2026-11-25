package com.carmultimedia.app

object RootShell {
    /** Εκτελεί εντολές ως root. Επιστρέφει την έξοδο ή null αν δεν υπάρχει root. Όχι στο main thread. */
    fun run(vararg commands: String): String? = try {
        val process = ProcessBuilder("su").redirectErrorStream(true).start()
        process.outputStream.bufferedWriter().use { w ->
            commands.forEach { w.write(it); w.newLine() }
            w.write("exit 0")
            w.newLine()
        }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        if (process.waitFor() == 0) output else null
    } catch (e: Exception) {
        null
    }

    fun runAsync(vararg commands: String) {
        Thread { run(*commands) }.start()
    }

    fun isAvailable(): Boolean = run("id")?.contains("uid=0") == true
}
