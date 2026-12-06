package com.readinglist.e2e

import java.io.InputStream
import java.util.concurrent.TimeUnit

/** What one run of the shipped client left behind: its exit code and its two streams. */
data class CliRun(val exitCode: Int, val stdout: String, val stderr: String) {
    val out: String get() = stdout.trim()
    val err: String get() = stderr.trim()
}

/**
 * Runs the client JAR the way a person does: a separate process, arguments on the command line, and
 * the exit code read from the process rather than inferred from the text.
 */
object Cli {
    private const val CLI_TIMEOUT_SECONDS = 60L

    /** Runs the client against [baseUrl], with the global options in front of the subcommand. */
    fun run(
        baseUrl: String,
        vararg arguments: String,
    ): CliRun = runWithEnv(baseUrl, *arguments)

    /**
     * Runs the client with the address taken from the environment instead of the command line, which
     * is the other way the documented interface accepts it.
     */
    fun runWithEnv(
        baseUrl: String?,
        vararg arguments: String,
    ): CliRun {
        val command = listOf(ServiceProcess.javaExecutable(), "-jar", System.getProperty("rls.clientJar")) + arguments
        val builder = ProcessBuilder(command)
        if (baseUrl != null) {
            builder.environment()["RLS_BASE_URL"] = baseUrl
        }
        val process = builder.start()
        val out = StringBuilder()
        val err = StringBuilder()
        val outReader = collector(process.inputStream, out)
        val errReader = collector(process.errorStream, err)
        val finished = process.waitFor(CLI_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
        }
        outReader.join()
        errReader.join()
        return CliRun(if (finished) process.exitValue() else -1, out.toString(), err.toString())
    }

    private fun collector(
        stream: InputStream,
        sink: StringBuilder,
    ): Thread =
        Thread {
            stream.bufferedReader().forEachLine { line -> synchronized(sink) { sink.append(line).append('\n') } }
        }.apply {
            isDaemon = true
            start()
        }
}
