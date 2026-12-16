package org.des.vesta.network

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.des.vesta.config.VestaConfig
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.resources.Res
import org.des.vesta.resources.invalid_id_or_password
import org.des.vesta.resources.network_error
import org.des.vesta.resources.password_rotation_failed
import org.des.vesta.resources.registration_invalid_response
import org.des.vesta.resources.server_returned_code
import org.jetbrains.compose.resources.getString

sealed interface AuthOutcome {
    data class Credentials(val id: String, val password: String, val name: String?) : AuthOutcome
    data class Password(val newPassword: String) : AuthOutcome
    data class Failure(val message: String) : AuthOutcome
}

/**
 * Ktor-based replacement for the raw java.net.HttpURLConnection calls that used
 * to live in MessengerViewModel.
 */
class AuthApi(private val host: String = VestaConfig.SERVER_HOST) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }
    private val client = createHttpClient(json)

    suspend fun createAccount(name: String): AuthOutcome {
        return post(
            path = "/api/register",
            body = buildJsonObject { put("name", name) },
            failureMessage = { code -> getString(Res.string.server_returned_code, code) }
        ) { responseJson ->
            val id = responseJson["id"]?.jsonPrimitive?.contentOrNull
            val password = responseJson["password"]?.jsonPrimitive?.contentOrNull
            if (id != null && password != null) {
                AuthOutcome.Credentials(id = id, password = password, name = name)
            } else {
                AuthOutcome.Failure(getString(Res.string.registration_invalid_response))
            }
        }
    }

    suspend fun login(id: String, password: String): AuthOutcome {
        return post(
            path = "/api/login",
            body = buildJsonObject {
                put("id", id)
                put("password", password)
            },
            failureMessage = { _ -> getString(Res.string.invalid_id_or_password) }
        ) {
            AuthOutcome.Credentials(id = id, password = password, name = null)
        }
    }

    suspend fun rotatePassword(id: String, password: String): AuthOutcome {
        return post(
            path = "/api/rotate_password",
            body = buildJsonObject {
                put("id", id)
                put("password", password)
            },
            failureMessage = { _ -> getString(Res.string.password_rotation_failed) }
        ) { responseJson ->
            val newPassword = responseJson["new_password"]?.jsonPrimitive?.contentOrNull
            if (newPassword != null) {
                AuthOutcome.Password(newPassword)
            } else {
                AuthOutcome.Failure(getString(Res.string.password_rotation_failed))
            }
        }
    }

    fun close() {
        runCatching { client.close() }
    }

    private suspend fun post(
        path: String,
        body: JsonObject,
        failureMessage: suspend (Int) -> String,
        onSuccess: suspend (JsonObject) -> AuthOutcome
    ): AuthOutcome = withContext(ioDispatcher) {
        try {
            val response = client.post("https://$host$path") {
                contentType(ContentType.Application.Json)
                header("ngrok-skip-browser-warning", "true")
                header("tuna-skip-browser-warning", "true")
                setBody(body)
            }
            val responseText = response.bodyAsText()
            if (response.status.value == 200) {
                val responseJson = json.parseToJsonElement(responseText).jsonObject
                onSuccess(responseJson)
            } else {
                AuthOutcome.Failure(failureMessage(response.status.value))
            }
        } catch (e: Exception) {
            AuthOutcome.Failure(getString(Res.string.network_error, e.message ?: ""))
        }
    }
}
