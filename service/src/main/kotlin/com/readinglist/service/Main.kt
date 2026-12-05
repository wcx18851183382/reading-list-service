package com.readinglist.service

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("com.readinglist.service")

const val DEFAULT_PORT = 8080
const val DEFAULT_DB_PATH = "./data/reading-list.db"

fun main() {
    val port = System.getenv("RLS_PORT")?.toIntOrNull() ?: DEFAULT_PORT
    val dbPath = System.getenv("RLS_DB_PATH") ?: DEFAULT_DB_PATH

    val repository = BookRepository(initializeDatabase(dbPath))

    log.info("reading list service starting on 127.0.0.1:{}, database={}", port, dbPath)

    embeddedServer(Netty, port = port, host = "127.0.0.1") {
        module(repository)
    }.start(wait = true)
}
