package org.des.vesta.network

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

/**
 * Creates a Ktor client with JSON content negotiation and WebSocket serialization.
 * Each platform configures its JVM engine (OkHttp on Android/desktop) and TLS.
 */
expect fun createHttpClient(json: Json): HttpClient
