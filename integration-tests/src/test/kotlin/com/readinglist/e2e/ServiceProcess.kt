package com.readinglist.e2e

import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * The service as it ships: a JAR in its own JVM, told which port to bind and which database file to
 * use through the environment, exactly as the release notes describe.
 *
 * Nothing here reaches into the service's classes, so the suite can only use what a user of the
 * released artefact can use.
 */
class ServiceProcess(private val port: Int, private val dbPath: Path) : AutoCloseable {
    private val output = StringBuilder()
    private var process: Process? = null

    val baseUrl: String get() = "http://127.0.0.1:$port"

    fun start(): ServiceProcess {
        val builder =
            ProcessBuilder(javaExecutable(), "-jar", System.getProperty("rls.serviceJar"))
                .redirectErrorStream(true)
        builder.environment()["RLS_PORT"] = port.toString()
        builder.environment()["RLS_DB_PATH"] = dbPath.toString()
        val started = builder.start()
        process = started
        Thread {
            started.inputStream.bufferedReader().forEachLine { line ->
                synchronized(output) { output.append(line).append('\n') }
            }
        }.apply { isDaemon = true }.start()
        return this
    }

    /** Blocks until the port accepts a connection, or fails with the service's own log. */
    fun awaitReady() {
        val deadline = System.currentTimeMillis() + READY_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val running = process?.isAlive ?: false
            check(running) { "the service stopped before it was ready:\n$logs" }
            if (isListening()) {
                return
            }
            Thread.sleep(POLL_INTERVAL_MS)
        }
        error("the service did not answer on $baseUrl within $READY_TIMEOUT_MS ms:\n$logs")
    }

    fun stop() {
        val running = process ?: return
        running.destroy()
        if (!running.waitFor(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            running.destroyForcibly()
        }
        process = null
    }

    val logs: String get() = synchronized(output) { output.toString() }

    override fun close() = stop()

    private fun isListening(): Boolean =
        runCatching {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", port), CONNECT_TIMEOUT_MS) }
        }.isSuccess

    companion object {
        private const val READY_TIMEOUT_MS = 60_000L
        private const val POLL_INTERVAL_MS = 200L
        private const val CONNECT_TIMEOUT_MS = 500
        private const val STOP_TIMEOUT_SECONDS = 15L

        /** A port the operating system reports as free, so the suite can run beside a running service. */
        fun freePort(): Int = ServerSocket(0).use { it.localPort }

        /** The `java` of the JVM running this test, so the suite uses the same runtime as the build. */
        fun javaExecutable(): String {
            val home = Path.of(System.getProperty("java.home"), "bin")
            val windows = home.resolve("java.exe")
            return if (Files.exists(windows)) windows.toString() else home.resolve("java").toString()
        }
    }
}
